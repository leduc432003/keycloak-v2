package com.microservices.walletservice.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class TransferRequest {
    private String toUserId;
    private BigDecimal amount;
}
