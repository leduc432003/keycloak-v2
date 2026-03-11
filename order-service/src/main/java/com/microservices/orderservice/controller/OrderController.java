package com.microservices.orderservice.controller;

import com.microservices.orderservice.common.BaseResponse;
import com.microservices.orderservice.dto.CreateOrderRequest;
import com.microservices.orderservice.entity.Order;
import com.microservices.orderservice.service.OrderService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {
    private final OrderService orderService;

    @PostMapping
    public ResponseEntity<BaseResponse<Order>> createOrder(@RequestBody CreateOrderRequest request) {
        return ResponseEntity.status(201).body(BaseResponse.created(orderService.createOrder(request)));
    }

    @GetMapping("/me")
    public ResponseEntity<BaseResponse<Page<Order>>> getMyOrders(@RequestParam(defaultValue = "0") int page,
                                                                 @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(BaseResponse.success(orderService.getMyOrders(page, size)));
    }

    @GetMapping
    public ResponseEntity<BaseResponse<Page<Order>>> getAllOrders(@RequestParam(defaultValue = "0") int page,
                                                                  @RequestParam(defaultValue = "10") int size) {
        return ResponseEntity.ok(BaseResponse.success(orderService.getAllOrders(page, size)));
    }

    @DeleteMapping("/{id}/cancel")
    public ResponseEntity<BaseResponse<Order>> cancelOrder(@PathVariable String id) {
        return ResponseEntity.ok(BaseResponse.success("Order cancelled", orderService.cancelOrder(id)));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<BaseResponse<Order>> updateStatus(@PathVariable String id,
                                                            @RequestParam Order.OrderStatus status) {
        return ResponseEntity.ok(BaseResponse.success("Status updated", orderService.updateStatus(id, status)));
    }
}
