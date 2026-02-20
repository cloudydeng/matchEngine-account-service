package com.matching.account.service;

import com.matching.account.model.Account;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * 余额服务
 */
@Service
public class BalanceService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    private static final String ACCOUNT_PREFIX = "account:";

    /**
     * 获取账户余额
     */
    public Account getBalance(Long userId, String currency) {
        String key = getAccountKey(userId, currency);

        Map<Object, Object> data = redisTemplate.opsForHash().entries(key);

        if (data == null || data.isEmpty()) {
            // Redis 没有，返回空账户（实际应该从数据库加载）
            return createEmptyAccount(userId, currency);
        }

        Account account = new Account();
        account.setUserId(userId);
        account.setCurrency(currency);
        account.setBalance(new BigDecimal(data.getOrDefault("balance", "0").toString()));
        account.setAvailable(new BigDecimal(data.getOrDefault("available", "0").toString()));
        account.setFrozen(new BigDecimal(data.getOrDefault("frozen", "0").toString()));
        account.setFilled(new BigDecimal(data.getOrDefault("filled", "0").toString()));

        return account;
    }

    /**
     * 初始化账户
     */
    public void initializeAccount(Long userId, String currency) {
        String key = getAccountKey(userId, currency);

        redisTemplate.opsForHash().put(key, "balance", "0");
        redisTemplate.opsForHash().put(key, "available", "1000000");  // 初始余额
        redisTemplate.opsForHash().put(key, "frozen", "0");
        redisTemplate.opsForHash().put(key, "filled", "0");
        redisTemplate.expire(key, 30, TimeUnit.DAYS);  // 30天过期
    }

    /**
     * 更新可用余额（用于测试或管理）
     */
    public void updateAvailable(Long userId, String currency, BigDecimal delta) {
        String key = getAccountKey(userId, currency);
        redisTemplate.opsForHash().increment(key, "available", delta.doubleValue());
        redisTemplate.opsForHash().increment(key, "balance", delta.doubleValue());
    }

    /**
     * 更新冻结余额
     */
    public void updateFrozen(Long userId, String currency, BigDecimal delta) {
        String key = getAccountKey(userId, currency);
        redisTemplate.opsForHash().increment(key, "frozen", delta.doubleValue());
    }

    /**
     * 创建空账户
     */
    private Account createEmptyAccount(Long userId, String currency) {
        Account account = new Account();
        account.setUserId(userId);
        account.setCurrency(currency);
        account.setBalance(BigDecimal.ZERO);
        account.setAvailable(BigDecimal.ZERO);
        account.setFrozen(BigDecimal.ZERO);
        account.setFilled(BigDecimal.ZERO);
        return account;
    }

    private String getAccountKey(Long userId, String currency) {
        return ACCOUNT_PREFIX + userId + ":" + currency;
    }
}
