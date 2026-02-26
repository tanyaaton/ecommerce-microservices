package com.hacisimsek.notification.saga;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hacisimsek.common.event.order.OrderCreatedEvent;
import com.hacisimsek.common.event.payment.PaymentFailedEvent;
import com.hacisimsek.common.event.payment.PaymentProcessedEvent;
import com.hacisimsek.common.event.shipping.ShipmentProcessedEvent;
import com.hacisimsek.notification.service.NotificationService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
@RequiredArgsConstructor
@Slf4j
public class NotificationSagaHandler {

    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;

    @KafkaListener(topics = "order-events", groupId = "notification-service-group")
    public void handleOrderEvents(Object event) {
        OrderCreatedEvent orderCreatedEvent = toEvent(event, OrderCreatedEvent.class);
        if (orderCreatedEvent == null) return;

        log.info("Received OrderCreatedEvent for order: {}", orderCreatedEvent.getOrderId());
        notificationService.sendOrderCreatedNotification(
                orderCreatedEvent.getOrderId(),
                orderCreatedEvent.getCustomerId()
        );
    }

    @KafkaListener(topics = "payment-events", groupId = "notification-service-group")
    public void handlePaymentEvents(Object event) {
        PaymentProcessedEvent paymentProcessedEvent = toEvent(event, PaymentProcessedEvent.class);
        if (paymentProcessedEvent != null) {
            log.info("Received PaymentProcessedEvent for order: {}", paymentProcessedEvent.getOrderId());
            notificationService.sendPaymentSuccessNotification(
                    paymentProcessedEvent.getOrderId(),
                    UUID.randomUUID()
            );
            return;
        }

        PaymentFailedEvent paymentFailedEvent = toEvent(event, PaymentFailedEvent.class);
        if (paymentFailedEvent != null) {
            log.info("Received PaymentFailedEvent for order: {}", paymentFailedEvent.getOrderId());
            notificationService.sendPaymentFailedNotification(
                    paymentFailedEvent.getOrderId(),
                    UUID.randomUUID()
            );
        }
    }

    @KafkaListener(topics = "shipping-events", groupId = "notification-service-group")
    public void handleShippingEvents(Object event) {
        ShipmentProcessedEvent shipmentProcessedEvent = toEvent(event, ShipmentProcessedEvent.class);
        if (shipmentProcessedEvent == null) return;

        log.info("Received ShipmentProcessedEvent for order: {}", shipmentProcessedEvent.getOrderId());
        notificationService.sendOrderShippedNotification(
                shipmentProcessedEvent.getOrderId(),
                UUID.randomUUID(),
                shipmentProcessedEvent.getTrackingNumber()
        );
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
