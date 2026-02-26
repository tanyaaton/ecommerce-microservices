package com.hacisimsek.inventory.saga;

import com.hacisimsek.common.event.order.OrderCreatedEvent;
import com.hacisimsek.common.event.payment.PaymentFailedEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.hacisimsek.inventory.service.InventoryService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InventorySagaHandler {

    private final InventoryService inventoryService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "inventory-service-group")
    public void handleOrderEvents(Object event) {
        OrderCreatedEvent orderCreatedEvent = toEvent(event, OrderCreatedEvent.class);
        if (orderCreatedEvent == null) return;

        log.info("Received OrderCreatedEvent for order: {}", orderCreatedEvent.getOrderId());
        inventoryService.reserveInventory(orderCreatedEvent);
    }

    @KafkaListener(topics = "payment-events", groupId = "inventory-service-group")
    public void handlePaymentEvents(Object event) {
        PaymentFailedEvent paymentFailedEvent = toEvent(event, PaymentFailedEvent.class);
        if (paymentFailedEvent == null) return;

        log.info("Received PaymentFailedEvent for order: {}, cancelling inventory reservation",
                paymentFailedEvent.getOrderId());
        inventoryService.cancelReservation(paymentFailedEvent.getOrderId());
    }

    private <T> T toEvent(Object event, Class<T> targetType) {
        if (targetType.isInstance(event)) {
            return targetType.cast(event);
        }
        try {
            return objectMapper.convertValue(event, targetType);
        } catch (IllegalArgumentException ex) {
            log.warn("Unable to convert event type {} to {}", event.getClass().getName(), targetType.getSimpleName());
            return null;
        }
    }
}
