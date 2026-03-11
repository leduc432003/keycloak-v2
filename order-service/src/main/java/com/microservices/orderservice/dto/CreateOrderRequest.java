package com.microservices.orderservice.dto;

import lombok.Data;
import java.math.BigDecimal;
import java.util.List;

@Data
public class CreateOrderRequest {
    private List<Item> items;

    @Data
    public static class Item {
        private String productName;
        private int quantity;
        private BigDecimal price;
    }
}
