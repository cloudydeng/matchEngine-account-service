package com.matching.account.controller;

import com.matching.account.dto.BalanceQueryRequest;
import com.matching.account.dto.BalanceResponse;
import com.matching.account.dto.FreezeRequest;
import com.matching.account.dto.FreezeResponse;
import com.matching.account.dto.CommonResponse;
import com.matching.account.model.Account;
import com.matching.account.service.BalanceService;
import com.matching.account.service.FreezeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

/**
 * 账户控制器
 * 提供余额查询、冻结、扣款等 API
 */
@Slf4j
@RestController
@RequestMapping("/api/account")
public class AccountController {

    @Autowired
    private BalanceService balanceService;

    @Autowired
    private FreezeService freezeService;

    /**
     * 查询账户余额
     */
    @GetMapping("/balance")
    public CommonResponse<BalanceResponse> getBalance(@RequestParam Long userId,
                                                   @RequestParam String currency) {
        try {
            Account account = balanceService.getBalance(userId, currency);

            BalanceResponse response = BalanceResponse.builder()
                    .userId(userId)
                    .currency(currency)
                    .balance(account.getBalance())
                    .available(account.getAvailable())
                    .frozen(account.getFrozen())
                    .filled(account.getFilled())
                    .build();

            return CommonResponse.success(response);

        } catch (Exception e) {
            log.error("Get balance failed: userId={}, currency={}", userId, currency, e);
            return CommonResponse.error("查询余额失败");
        }
    }

    /**
     * 冻结操作（预冻结、扣款、释放冻结）
     */
    @PostMapping("/freeze")
    public CommonResponse<String> freeze(@RequestBody FreezeRequest request) {
        try {
            boolean success;

            switch (request.getAction()) {
                case "freeze":
                    // 预冻结（下单时）
                    success = freezeService.preFreeze(
                            request.getUserId(),
                            request.getCurrency(),
                            request.getOrderId(),
                            request.getAmount()
                    );
                    log.info("Pre-freeze: userId={}, orderId={}, amount={}, success={}",
                            request.getUserId(), request.getOrderId(), request.getAmount(), success);
                    break;

                case "deduct":
                    // 扣款（成交后）
                    success = freezeService.deduct(request.getOrderId(), request.getAmount());
                    log.info("Deduct: orderId={}, amount={}, success={}",
                            request.getOrderId(), request.getAmount(), success);
                    break;

                case "unfreeze":
                    // 释放冻结（撤单时）
                    success = freezeService.unfreeze(request.getOrderId());
                    log.info("Unfreeze: orderId={}, success={}",
                            request.getOrderId(), success);
                    break;

                default:
                    return CommonResponse.error("不支持的操作类型: " + request.getAction());
            }

            if (success) {
                return CommonResponse.success("操作成功");
            } else {
                return CommonResponse.error("操作失败");
            }

        } catch (Exception e) {
            log.error("Freeze operation failed: request={}", request, e);
            return CommonResponse.error("操作失败: " + e.getMessage());
        }
    }

    /**
     * 健康检查
     */
    @GetMapping("/health")
    public CommonResponse<String> health() {
        return CommonResponse.success("OK");
    }
}
