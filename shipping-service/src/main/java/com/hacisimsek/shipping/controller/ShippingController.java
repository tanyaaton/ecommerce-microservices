package com.hacisimsek.shipping.controller;

import com.hacisimsek.shipping.model.Shipment;
import com.hacisimsek.shipping.service.ShippingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/shipping")
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingService shippingService;

    @GetMapping("/{shipmentId}")
    public ResponseEntity<Object> getShipmentById(@PathVariable UUID shipmentId) {
        return shippingService.getShipmentById(shipmentId)
                .<ResponseEntity<Object>>map(ResponseEntity::ok)
                .orElseGet(() -> {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("status", "NOT_APPLICABLE");
                    body.put("message", "Order was not completed — no shipment was created. " +
                            "This may be due to insufficient inventory stock or payment failure.");
                    body.put("shipmentId", shipmentId.toString());
                    return ResponseEntity.ok(body);
                });
    }

    @GetMapping("/order/{orderId}")
    public ResponseEntity<Object> getShipmentByOrderId(@PathVariable UUID orderId) {
        return shippingService.getShipmentByOrderId(orderId)
                .<ResponseEntity<Object>>map(ResponseEntity::ok)
                .orElseGet(() -> {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("status", "NOT_APPLICABLE");
                    body.put("message", "Order was not completed — no shipment was created. " +
                            "This may be due to insufficient inventory stock or payment failure.");
                    body.put("orderId", orderId.toString());
                    return ResponseEntity.ok(body);
                });
    }
}