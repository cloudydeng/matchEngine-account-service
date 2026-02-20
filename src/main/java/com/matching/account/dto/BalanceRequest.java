package com.matching.account.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 余额查询请求
 */
@Data
@Builder
@AllArgsConstructor
public class BalanceRequest {
    private Long userId;      // 用户ID
    private String currency;    // 币种
}
