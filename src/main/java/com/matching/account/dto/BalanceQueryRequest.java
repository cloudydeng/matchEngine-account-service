package com.matching.account.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * 余额查询请求
 */
@Data
@Builder
@AllArgsConstructor
public class BalanceQueryRequest {
    private Long userId;      // 用户ID
    private String currency;    // 币种
}
