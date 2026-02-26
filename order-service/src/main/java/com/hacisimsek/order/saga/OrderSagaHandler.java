package com.hacisimsek.order.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hacisimsek.common.event.inventory.InventoryReservationFailedEvent;
import com.hacisimsek.common.event.inventory.InventoryReservedEvent;
import com.hacisimsek.common.event.payment.PaymentFailedEvent;
import com.hacisimsek.common.event.payment.PaymentProcessedEvent;
import com.hacisimsek.common.event.shipping.ShipmentFailedEvent;
import com.hacisimsek.common.event.shipping.ShipmentProcessedEvent;
import com.hacisimsek.order.model.Order;
import com.hacisimsek.order.service.OrderService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class OrderSagaHandler {

    private final OrderService orderService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "inventory-events", groupId = "order-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void handleInventoryEvents(Object event) {
        InventoryReservedEvent reservedEvent = toEvent(event, InventoryReservedEvent.class);
        if (reservedEvent != null) {
            orderService.updateOrderStatus(reservedEvent.getOrderId(), Order.OrderStatus.INVENTORY_RESERVED);
            log.info("Inventory reserved for order: {}", reservedEvent.getOrderId());
            return;
        }

        InventoryReservationFailedEvent failedEvent = toEvent(event, InventoryReservationFailedEvent.class);
        if (failedEvent != null) {
            orderService.updateOrderStatus(failedEvent.getOrderId(), Order.OrderStatus.CANCELLED);
            log.error("Inventory reservation failed for order: {}, reason: {}",
                    failedEvent.getOrderId(), failedEvent.getReason());
        }
    }

    @KafkaListener(topics = "payment-events", groupId = "order-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void handlePaymentEvents(Object event) {
        PaymentProcessedEvent processedEvent = toEvent(event, PaymentProcessedEvent.class);
        if (processedEvent != null) {
            orderService.updateOrderStatus(processedEvent.getOrderId(), Order.OrderStatus.PAYMENT_COMPLETED);
            log.info("Payment processed for order: {}", processedEvent.getOrderId());
            return;
        }

        PaymentFailedEvent failedEvent = toEvent(event, PaymentFailedEvent.class);
        if (failedEvent != null) {
            orderService.updateOrderStatus(failedEvent.getOrderId(), Order.OrderStatus.FAILED);
            log.error("Payment failed for order: {}, reason: {}",
                    failedEvent.getOrderId(), failedEvent.getReason());
        }
    }

    @KafkaListener(topics = "shipping-events", groupId = "order-service-group",
            containerFactory = "kafkaListenerContainerFactory")
    public void handleShippingEvents(Object event) {
        ShipmentProcessedEvent processedEvent = toEvent(event, ShipmentProcessedEvent.class);
        if (processedEvent != null) {
            orderService.updateOrderStatus(processedEvent.getOrderId(), Order.OrderStatus.SHIPPED);
            log.info("Order shipped: {}, tracking number: {}",
                    processedEvent.getOrderId(), processedEvent.getTrackingNumber());
            return;
        }

        ShipmentFailedEvent failedEvent = toEvent(event, ShipmentFailedEvent.class);
        if (failedEvent != null) {
            orderService.updateOrderStatus(failedEvent.getOrderId(), Order.OrderStatus.FAILED);
            log.error("Shipping failed for order: {}, reason: {}",
                    failedEvent.getOrderId(), failedEvent.getReason());
        }
    }

    private <T> T toEvent(Object event, Class<T> targetType) {
        if (targetType.isInstance(event)) {
            return targetType.cast(event);
        }
        try {
            return objectMapper.convertValue(event, targetType);
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }
}
