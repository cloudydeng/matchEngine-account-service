package com.matching.account.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 冻结操作请求
 */
@Data
@Builder
@AllArgsConstructor
public class FreezeRequest {
    private Long userId;      // 用户ID
    private String currency;    // 币种
    private String orderId;     // 订单ID
    private BigDecimal amount; // 金额
    private String action;     // 操作类型: freeze/deduct/unfreeze
}
