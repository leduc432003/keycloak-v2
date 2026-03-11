package com.microservices.orderservice.service;

import com.microservices.orderservice.context.RequestContext;
import com.microservices.orderservice.context.RequestContextHolder;
import com.microservices.orderservice.dto.CreateOrderRequest;
import com.microservices.orderservice.entity.Order;
import com.microservices.orderservice.entity.OrderItem;
import com.microservices.orderservice.repository.OrderRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;

    @Transactional
    public Order createOrder(CreateOrderRequest request) {
        RequestContext ctx = RequestContextHolder.get();

        Order order = new Order();
        order.setUserId(ctx.getUserId());
        order.setStatus(Order.OrderStatus.PENDING);

        BigDecimal total = BigDecimal.ZERO;

        for (CreateOrderRequest.Item itemDto : request.getItems()) {
            OrderItem item = new OrderItem();
            item.setProductName(itemDto.getProductName());
            item.setPrice(itemDto.getPrice());
            item.setQuantity(itemDto.getQuantity());

            order.getItems().add(item);
            total = total.add(itemDto.getPrice().multiply(BigDecimal.valueOf(itemDto.getQuantity())));
        }

        order.setTotalAmount(total);
        return orderRepository.save(order);
    }

    public Page<Order> getMyOrders(int page, int size) {
        RequestContext ctx = RequestContextHolder.get();
        return orderRepository.findByUserId(ctx.getUserId(), PageRequest.of(page, size));
    }

    public Page<Order> getAllOrders(int page, int size) {
        RequestContext ctx = RequestContextHolder.get();
        if (!ctx.isAdminOrModerator()) {
            throw new RuntimeException("Access denied. Only ADMIN or MODERATOR.");
        }
        return orderRepository.findAll(PageRequest.of(page, size));
    }

    @Transactional
    public Order cancelOrder(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));

        RequestContext ctx = RequestContextHolder.get();
        
        // Chỉ admin hoặc chủ order mới đc hủy
        if (!ctx.isAdmin() && !order.getUserId().equals(ctx.getUserId())) {
            throw new RuntimeException("Access denied");
        }

        if (order.getStatus() != Order.OrderStatus.PENDING) {
            throw new RuntimeException("Cannot cancel order in status: " + order.getStatus());
        }

        order.setStatus(Order.OrderStatus.CANCELLED);
        return orderRepository.save(order);
    }

    @Transactional
    public Order updateStatus(String orderId, Order.OrderStatus status) {
        RequestContext ctx = RequestContextHolder.get();
        if (!ctx.isAdmin()) {
            throw new RuntimeException("Access denied. Only ADMIN.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found"));
        order.setStatus(status);
        return orderRepository.save(order);
    }
}
