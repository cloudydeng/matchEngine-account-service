package com.matching.account.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 冻结服务
 * 负责：预冻结、扣款、释放冻结
 */
@Slf4j
@Service
public class FreezeService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String ACCOUNT_PREFIX = "account:";
    private static final String ORDER_PREFIX = "order:";
    private static final String USER_ORDERS_PREFIX = "user_orders:";

    /**
     * 预冻结余额（下单时调用）
     */
    public boolean preFreeze(Long userId, String currency, String orderId, BigDecimal amount) {
        String accountKey = getAccountKey(userId, currency);
        String orderKey = getOrderKey(orderId);

        // 检查可用余额
        Object availableObj = redisTemplate.opsForHash().get(accountKey, "available");
        if (availableObj == null) {
            log.warn("Account not found: userId={}, currency={}", userId, currency);
            return false;
        }

        BigDecimal available = new BigDecimal(availableObj.toString());
        if (available.compareTo(amount) < 0) {
            log.warn("Insufficient available balance: userId={}, available={}, required={}",
                    userId, available, amount);
            return false;
        }

        try {
            // 执行冻结
            redisTemplate.opsForHash().increment(accountKey, "frozen", amount.doubleValue());
            redisTemplate.opsForHash().increment(accountKey, "available", -amount.doubleValue());

            // 记录订单信息
            redisTemplate.opsForHash().put(orderKey, "userId", userId.toString());
            redisTemplate.opsForHash().put(orderKey, "currency", currency);
            redisTemplate.opsForHash().put(orderKey, "amount", amount.toString());
            redisTemplate.expire(orderKey, 24, TimeUnit.HOURS);  // 24小时过期

            // 添加到用户订单集合
            String userOrdersKey = getUserOrdersKey(userId);
            redisTemplate.opsForSet().add(userOrdersKey, orderId);

            log.info("Pre-freeze success: userId={}, currency={}, orderId={}, amount={}",
                    userId, currency, orderId, amount);
            return true;

        } catch (Exception e) {
            log.error("Pre-freeze failed: userId={}, orderId={}, amount={}",
                    userId, orderId, amount, e);
            return false;
        }
    }

    /**
     * 扣款（成交后调用）
     */
    public boolean deduct(String orderId, BigDecimal fillAmount) {
        // 从订单缓存获取信息
        String orderKey = getOrderKey(orderId);
        Map<Object, Object> orderInfo = redisTemplate.opsForHash().entries(orderKey);

        if (orderInfo == null || orderInfo.isEmpty()) {
            log.warn("Order not found for deduct: orderId={}", orderId);
            return false;
        }

        String userIdStr = (String) orderInfo.get("userId");
        String currency = (String) orderInfo.get("currency");

        if (userIdStr == null || currency == null) {
            log.warn("Order info incomplete: orderId={}", orderId);
            return false;
        }

        Long userId = Long.parseLong(userIdStr);
        String accountKey = getAccountKey(userId, currency);

        try {
            // 检查冻结余额是否足够
            Object frozenObj = redisTemplate.opsForHash().get(accountKey, "frozen");
            BigDecimal frozen = frozenObj != null ? new BigDecimal(frozenObj.toString()) : BigDecimal.ZERO;

            if (frozen.compareTo(fillAmount) < 0) {
                log.warn("Insufficient frozen balance: userId={}, frozen={}, required={}",
                        userId, frozen, fillAmount);
                return false;
            }

            // 执行扣款
            redisTemplate.opsForHash().increment(accountKey, "frozen", -fillAmount.doubleValue());
            redisTemplate.opsForHash().increment(accountKey, "filled", fillAmount.doubleValue());

            log.info("Deduct success: userId={}, currency={}, orderId={}, amount={}",
                    userId, currency, orderId, fillAmount);
            return true;

        } catch (Exception e) {
            log.error("Deduct failed: userId={}, orderId={}, amount={}",
                    userId, orderId, fillAmount, e);
            return false;
        }
    }

    /**
     * 释放冻结（撤单时调用）
     */
    public boolean unfreeze(String orderId) {
        // 从订单缓存获取信息
        String orderKey = getOrderKey(orderId);
        Map<Object, Object> orderInfo = redisTemplate.opsForHash().entries(orderKey);

        if (orderInfo == null || orderInfo.isEmpty()) {
            log.warn("Order info not found for unfreeze: orderId={}", orderId);
            return false;
        }

        String userIdStr = (String) orderInfo.get("userId");
        String currency = (String) orderInfo.get("currency");
        String amountStr = (String) orderInfo.get("amount");

        if (userIdStr == null || currency == null || amountStr == null) {
            log.warn("Order info incomplete for unfreeze: orderId={}", orderId);
            return false;
        }

        Long userId = Long.parseLong(userIdStr);
        BigDecimal amount = new BigDecimal(amountStr);
        String accountKey = getAccountKey(userId, currency);

        try {
            // 执行释放冻结
            redisTemplate.opsForHash().increment(accountKey, "frozen", -amount.doubleValue());
            redisTemplate.opsForHash().increment(accountKey, "available", amount.doubleValue());

            // 移除订单记录
            redisTemplate.delete(orderKey);

            // 从用户订单集合中移除
            String userOrdersKey = getUserOrdersKey(userId);
            redisTemplate.opsForSet().remove(userOrdersKey, orderId);

            log.info("Unfreeze success: userId={}, currency={}, orderId={}, amount={}",
                    userId, currency, orderId, amount);
            return true;

        } catch (Exception e) {
            log.error("Unfreeze failed: userId={}, orderId={}, amount={}",
                    userId, orderId, amount, e);
            return false;
        }
    }

    private String getAccountKey(Long userId, String currency) {
        return ACCOUNT_PREFIX + userId + ":" + currency;
    }

    private String getOrderKey(String orderId) {
        return ORDER_PREFIX + orderId;
    }

    private String getUserOrdersKey(Long userId) {
        return USER_ORDERS_PREFIX + userId;
    }
}
