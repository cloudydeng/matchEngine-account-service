package com.matching.account.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 余额查询响应
 */
@Data
@Builder
@AllArgsConstructor
public class BalanceResponse {
    private Long userId;
    private String currency;
    private BigDecimal balance;    // 总余额
    private BigDecimal available;  // 可用余额
    private BigDecimal frozen;    // 冻结余额
    private BigDecimal filled;    // 已成交余额
}
