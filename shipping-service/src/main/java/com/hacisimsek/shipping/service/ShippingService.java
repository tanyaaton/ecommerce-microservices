package com.hacisimsek.shipping.service;

import com.hacisimsek.common.event.payment.PaymentProcessedEvent;
import com.hacisimsek.shipping.model.Shipment;

import java.util.Optional;
import java.util.UUID;

public interface ShippingService {
    void processShipping(PaymentProcessedEvent paymentEvent);
    Optional<Shipment> getShipmentByOrderId(UUID orderId);
    Optional<Shipment> getShipmentById(UUID shipmentId);
}