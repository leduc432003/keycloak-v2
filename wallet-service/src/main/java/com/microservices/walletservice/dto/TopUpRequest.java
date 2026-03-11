package com.microservices.walletservice.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class TopUpRequest {
    private BigDecimal amount;
}
