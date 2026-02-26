package com.hacisimsek.shipping.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hacisimsek.common.event.payment.PaymentProcessedEvent;
import com.hacisimsek.shipping.service.ShippingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class ShippingSagaHandler {

    private final ShippingService shippingService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "payment-events", groupId = "shipping-service-group")
    public void handlePaymentEvents(Object event) {
        PaymentProcessedEvent paymentProcessedEvent = toEvent(event, PaymentProcessedEvent.class);
        if (paymentProcessedEvent == null) return;

        log.info("Received PaymentProcessedEvent for order: {}, processing shipment",
                paymentProcessedEvent.getOrderId());
        shippingService.processShipping(paymentProcessedEvent);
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
