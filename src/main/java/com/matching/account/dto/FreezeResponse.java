package com.matching.account.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;

/**
 * 冻结操作响应
 */
@Data
@Builder
@AllArgsConstructor
public class FreezeResponse {
    private Boolean success;
    private String orderId;
    private String message;
}
