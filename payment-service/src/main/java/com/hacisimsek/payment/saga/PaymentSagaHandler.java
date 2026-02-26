package com.hacisimsek.payment.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hacisimsek.common.event.inventory.InventoryReservedEvent;
import com.hacisimsek.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class PaymentSagaHandler {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "inventory-events", groupId = "payment-service-group")
    public void handleInventoryEvents(Object event) {
        InventoryReservedEvent inventoryReservedEvent = toEvent(event, InventoryReservedEvent.class);
        if (inventoryReservedEvent == null) return;

        log.info("Received InventoryReservedEvent for order: {}", inventoryReservedEvent.getOrderId());
        paymentService.processPayment(inventoryReservedEvent);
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
