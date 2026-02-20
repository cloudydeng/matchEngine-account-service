package com.matching.account.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 账户模型
 */
@Data
@Builder
@AllArgsConstructor
public class Account {
    private Long userId;
    private String currency;      // 币种，如 BTC, USDT
    private BigDecimal balance;    // 总余额
    private BigDecimal available;  // 可用余额
    private BigDecimal frozen;    // 冻结余额
    private BigDecimal filled;    // 已成交余额
}
