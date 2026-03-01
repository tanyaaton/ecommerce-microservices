# Out-of-Stock Graceful Response — Implementation Guide

## Problem

When a product is out of stock and an order is placed, the saga fails at the inventory reservation step. No payment or shipment record is ever created. However, the frontend's **"3) Track Saga Flow"** section queries `/api/payments/order/{orderId}` and `/api/shipping/order/{orderId}` — both of which throw an unhandled `RuntimeException` → **HTTP 500**, showing red error cards in the UI.

## Goal

- Payment and Shipping endpoints should **never return HTTP 500** for a missing record.
- Both endpoints return **HTTP 200** with a friendly JSON object when no record exists.
- The frontend renders a clean **"Not Applicable"** card with a descriptive message instead of an error card.
- The saga lane nodes show **"Skipped — order not completed"** consistently for both Payment and Shipping.

---

## Changes Required

### 1. `payment-service` — New file: `ResourceNotFoundException.java`

**Create** `payment-service/src/main/java/com/hacisimsek/payment/exception/ResourceNotFoundException.java`:

```java
package com.hacisimsek.payment.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

---

### 2. `payment-service` — New file: `GlobalExceptionHandler.java`

**Create** `payment-service/src/main/java/com/hacisimsek/payment/exception/GlobalExceptionHandler.java`:

```java
package com.hacisimsek.payment.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "Not Found");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }
}
```

---

### 3. `payment-service` — Modify: `PaymentService.java`

**File:** `payment-service/src/main/java/com/hacisimsek/payment/service/PaymentService.java`

Change the return type of `getPaymentByOrderId` from `Payment` to `Optional<Payment>`:

```java
package com.hacisimsek.payment.service;

import com.hacisimsek.common.event.inventory.InventoryReservedEvent;
import com.hacisimsek.payment.model.Payment;

import java.util.Optional;
import java.util.UUID;

public interface PaymentService {
    void processPayment(InventoryReservedEvent event);
    Optional<Payment> getPaymentByOrderId(UUID orderId);
}
```

---

### 4. `payment-service` — Modify: `PaymentServiceImpl.java`

**File:** `payment-service/src/main/java/com/hacisimsek/payment/service/impl/PaymentServiceImpl.java`

1. Add `import java.util.Optional;`
2. Change `getPaymentByOrderId` to return `Optional<Payment>` (remove the `orElseThrow`):

```java
@Override
public Optional<Payment> getPaymentByOrderId(UUID orderId) {
    return paymentRepository.findByOrderId(orderId);
}
```

---

### 5. `payment-service` — Modify: `PaymentController.java`

**File:** `payment-service/src/main/java/com/hacisimsek/payment/controller/PaymentController.java`

Replace the entire file content:

```java
package com.hacisimsek.payment.controller;

import com.hacisimsek.payment.model.Payment;
import com.hacisimsek.payment.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/payments")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping("/order/{orderId}")
    public ResponseEntity<Object> getPaymentByOrderId(@PathVariable UUID orderId) {
        return paymentService.getPaymentByOrderId(orderId)
                .<ResponseEntity<Object>>map(ResponseEntity::ok)
                .orElseGet(() -> {
                    Map<String, Object> body = new LinkedHashMap<>();
                    body.put("status", "NOT_APPLICABLE");
                    body.put("message", "Order was not completed — no payment was processed. " +
                            "This may be due to insufficient inventory stock.");
                    body.put("orderId", orderId.toString());
                    return ResponseEntity.ok(body);
                });
    }
}
```

---

### 6. `shipping-service` — New file: `ResourceNotFoundException.java`

**Create** `shipping-service/src/main/java/com/hacisimsek/shipping/exception/ResourceNotFoundException.java`:

```java
package com.hacisimsek.shipping.exception;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String message) {
        super(message);
    }
}
```

---

### 7. `shipping-service` — New file: `GlobalExceptionHandler.java`

**Create** `shipping-service/src/main/java/com/hacisimsek/shipping/exception/GlobalExceptionHandler.java`:

```java
package com.hacisimsek.shipping.exception;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<Map<String, Object>> handleResourceNotFound(ResourceNotFoundException ex) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("timestamp", LocalDateTime.now().toString());
        body.put("status", HttpStatus.NOT_FOUND.value());
        body.put("error", "Not Found");
        body.put("message", ex.getMessage());
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
    }
}
```

---

### 8. `shipping-service` — Modify: `ShippingService.java`

**File:** `shipping-service/src/main/java/com/hacisimsek/shipping/service/ShippingService.java`

Change both `getShipmentByOrderId` and `getShipmentById` to return `Optional<Shipment>`:

```java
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
```

---

### 9. `shipping-service` — Modify: `ShippingServiceImpl.java`

**File:** `shipping-service/src/main/java/com/hacisimsek/shipping/service/impl/ShippingServiceImpl.java`

1. Add `import java.util.Optional;`
2. Change both lookup methods to return `Optional<Shipment>` (remove `orElseThrow`):

```java
@Override
public Optional<Shipment> getShipmentByOrderId(UUID orderId) {
    return shipmentRepository.findByOrderId(orderId);
}

@Override
public Optional<Shipment> getShipmentById(UUID shipmentId) {
    return shipmentRepository.findById(shipmentId);
}
```

---

### 10. `shipping-service` — Modify: `ShippingController.java`

**File:** `shipping-service/src/main/java/com/hacisimsek/shipping/controller/ShippingController.java`

Replace the entire file content:

```java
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
```

---

### 11. `mvp-frontend` — Modify: `app.js`

**File:** `mvp-frontend/app.js`

Make the following changes:

#### A. Add `isNotApplicable` helper (after `parseHttpErrorText` function)

```js
function isNotApplicable(data) {
  return data && typeof data === "object" && String(data.status || "").toUpperCase() === "NOT_APPLICABLE";
}
```

#### B. Add `renderNotApplicableCard` function (after `isNotApplicable`)

```js
function renderNotApplicableCard(element, label, data) {
  const message = data.message || "Order was not completed — this step was skipped.";
  element.className = "entity-card";
  element.innerHTML = `
    <div class="entity-head">
      <strong>${escapeHtml(label)}</strong>
      <span class="badge badge-neutral">NOT APPLICABLE</span>
    </div>
    <ul class="data-list">
      ${row("Status", "Not Applicable")}
      ${row("Message", message)}
    </ul>
  `;
}
```

#### C. Update `renderPaymentCard` — add a `Message` row after `Transaction`

```js
function renderPaymentCard(element, payment) {
  if (!payment || typeof payment !== "object") {
    setEmptyCard(element, "No payment data yet.");
    return;
  }

  element.className = "entity-card";
  element.innerHTML = `
    <div class="entity-head">
      ${makeBadge(payment.status)}
      <span class="mono">${escapeHtml(payment.id || "-")}</span>
    </div>
    <ul class="data-list">
      ${row("Order", payment.orderId, true)}
      ${row("Amount", toMoney(payment.amount))}
      ${row("Method", payment.paymentMethod || "-")}
      ${row("Transaction", payment.transactionId || "-")}
      ${payment.message ? row("Message", payment.message) : ""}
    </ul>
  `;
}
```

#### D. Update `renderShippingCard` — add a `Message` row after `Est. delivery`

```js
function renderShippingCard(element, shipment) {
  if (!shipment || typeof shipment !== "object") {
    setEmptyCard(element, "No shipment data yet.");
    return;
  }

  element.className = "entity-card";
  element.innerHTML = `
    <div class="entity-head">
      ${makeBadge(shipment.status)}
      <span class="mono">${escapeHtml(shipment.id || "-")}</span>
    </div>
    <ul class="data-list">
      ${row("Order", shipment.orderId, true)}
      ${row("Carrier", shipment.carrierName || "-")}
      ${row("Tracking", shipment.trackingNumber || "-")}
      ${row("Est. delivery", shipment.estimatedDeliveryDate || "-")}
      ${shipment.message ? row("Message", shipment.message) : ""}
    </ul>
  `;
}
```

#### E. Update `updateSagaLane` function

Replace the entire `updateSagaLane` function with:

```js
function updateSagaLane(orderResult, paymentResult, shippingResult, notifyOrderResult) {
  const order = orderResult.status === "fulfilled" ? orderResult.value : null;
  const paymentRaw = paymentResult.status === "fulfilled" ? paymentResult.value : null;
  const shippingRaw = shippingResult.status === "fulfilled" ? shippingResult.value : null;

  // Treat NOT_APPLICABLE responses as "no record" for saga logic purposes
  const payment = isNotApplicable(paymentRaw) ? null : paymentRaw;
  const shipping = isNotApplicable(shippingRaw) ? null : shippingRaw;
  const paymentNotApplicable = isNotApplicable(paymentRaw);
  const shippingNotApplicable = isNotApplicable(shippingRaw);

  const orderStatus = String(order?.status || "").toUpperCase();

  if (order) {
    const kind = toLabelKind(order.status);
    setSagaNode(sagaOrderNode, kind === "neutral" ? "ok" : kind, order.status || "Loaded");
  } else {
    setSagaNode(sagaOrderNode, "error", "Order lookup failed");
  }

  if (!orderStatus) {
    setSagaNode(sagaInventoryNode, "wait", "Pending order read");
  } else if (["PENDING", "INVENTORY_CHECKING"].includes(orderStatus)) {
    setSagaNode(sagaInventoryNode, "warn", "Checking stock");
  } else if (orderStatus === "CANCELLED") {
    setSagaNode(sagaInventoryNode, "error", "Reservation cancelled");
  } else if (orderStatus === "FAILED") {
    setSagaNode(sagaInventoryNode, "error", "Inventory reservation failed — out of stock");
  } else {
    setSagaNode(sagaInventoryNode, "ok", "Inventory reserved");
  }

  if (paymentNotApplicable) {
    setSagaNode(sagaPaymentNode, "wait", "Skipped — order not completed");
  } else if (payment) {
    const paymentStatus = String(payment.status || "").toUpperCase();
    if (paymentStatus === "COMPLETED") {
      setSagaNode(sagaPaymentNode, "ok", "Payment completed");
    } else if (paymentStatus === "FAILED") {
      setSagaNode(sagaPaymentNode, "error", "Payment failed");
    } else {
      setSagaNode(sagaPaymentNode, "warn", payment.status || "Payment pending");
    }
  } else if (["INVENTORY_CHECKING", "INVENTORY_RESERVED", "PAYMENT_PROCESSING"].includes(orderStatus)) {
    setSagaNode(sagaPaymentNode, "warn", "Awaiting payment event");
  } else if (["FAILED", "CANCELLED"].includes(orderStatus)) {
    setSagaNode(sagaPaymentNode, "warn", "No payment record");
  } else {
    setSagaNode(sagaPaymentNode, "wait", "Pending payment event");
  }

  if (shippingNotApplicable) {
    setSagaNode(sagaShippingNode, "wait", "Skipped — order not completed");
  } else if (shipping) {
    setSagaNode(sagaShippingNode, "ok", shipping.status || "Shipment created");
  } else if (payment && String(payment.status || "").toUpperCase() === "COMPLETED") {
    setSagaNode(sagaShippingNode, "warn", "Waiting for shipping event");
  } else if (payment && String(payment.status || "").toUpperCase() === "FAILED") {
    setSagaNode(sagaShippingNode, "warn", "Skipped after payment failure");
  } else if (["SHIPPED", "COMPLETED"].includes(orderStatus)) {
    setSagaNode(sagaShippingNode, "error", "Shipment record missing");
  } else {
    setSagaNode(sagaShippingNode, "wait", "Pending shipment event");
  }

  if (notifyOrderResult.status === "fulfilled") {
    const notifications = Array.isArray(notifyOrderResult.value) ? notifyOrderResult.value : [];
    if (notifications.length > 0) {
      setSagaNode(sagaNotificationNode, "ok", `${notifications.length} message(s)`);
    } else {
      setSagaNode(sagaNotificationNode, "warn", "No notifications yet");
    }
  } else {
    setSagaNode(sagaNotificationNode, "warn", "Notification service unavailable");
  }
}
```

#### F. Update the flow-form submit handler — replace the payment and shipping render blocks

Find this block in the `flow-form` submit handler:

```js
if (paymentResult.status === "fulfilled") {
    renderPaymentCard(flowPaymentView, paymentResult.value);
} else {
    renderUnavailableCard(flowPaymentView, "Payment service", paymentResult.reason);
}

if (shippingResult.status === "fulfilled") {
    renderShippingCard(flowShippingView, shippingResult.value);
} else {
    renderUnavailableCard(flowShippingView, "Shipping service", shippingResult.reason);
}
```

Replace with:

```js
if (paymentResult.status === "fulfilled") {
    if (isNotApplicable(paymentResult.value)) {
        renderNotApplicableCard(flowPaymentView, "Payment Service", paymentResult.value);
    } else {
        renderPaymentCard(flowPaymentView, paymentResult.value);
    }
} else {
    renderUnavailableCard(flowPaymentView, "Payment service", paymentResult.reason);
}

if (shippingResult.status === "fulfilled") {
    if (isNotApplicable(shippingResult.value)) {
        renderNotApplicableCard(flowShippingView, "Shipping Service", shippingResult.value);
    } else {
        renderShippingCard(flowShippingView, shippingResult.value);
    }
} else {
    renderUnavailableCard(flowShippingView, "Shipping service", shippingResult.reason);
}
```

---

## Summary of New Files

| File | Action |
|------|--------|
| `payment-service/src/main/java/com/hacisimsek/payment/exception/ResourceNotFoundException.java` | **Create** |
| `payment-service/src/main/java/com/hacisimsek/payment/exception/GlobalExceptionHandler.java` | **Create** |
| `shipping-service/src/main/java/com/hacisimsek/shipping/exception/ResourceNotFoundException.java` | **Create** |
| `shipping-service/src/main/java/com/hacisimsek/shipping/exception/GlobalExceptionHandler.java` | **Create** |

## Summary of Modified Files

| File | Change |
|------|--------|
| `payment-service/src/main/java/com/hacisimsek/payment/service/PaymentService.java` | Return type `Optional<Payment>` |
| `payment-service/src/main/java/com/hacisimsek/payment/service/impl/PaymentServiceImpl.java` | Return `Optional`, remove `orElseThrow` |
| `payment-service/src/main/java/com/hacisimsek/payment/controller/PaymentController.java` | Return HTTP 200 with friendly body when empty |
| `shipping-service/src/main/java/com/hacisimsek/shipping/service/ShippingService.java` | Return type `Optional<Shipment>` for both methods |
| `shipping-service/src/main/java/com/hacisimsek/shipping/service/impl/ShippingServiceImpl.java` | Return `Optional`, remove `orElseThrow` |
| `shipping-service/src/main/java/com/hacisimsek/shipping/controller/ShippingController.java` | Return HTTP 200 with friendly body when empty |
| `mvp-frontend/app.js` | Add helpers, update render functions and saga lane logic |

## Expected Behaviour After Changes

When an out-of-stock order is tracked in **"3) Track Saga Flow"**:

- **Payment Service card** shows: `NOT APPLICABLE` badge + `Message: Order was not completed — no payment was processed. This may be due to insufficient inventory stock.`
- **Shipping Service card** shows: `NOT APPLICABLE` badge + `Message: Order was not completed — no shipment was created. This may be due to insufficient inventory stock or payment failure.`
- **Saga lane — Inventory node**: red `Inventory reservation failed — out of stock`
- **Saga lane — Payment node**: grey `Skipped — order not completed`
- **Saga lane — Shipping node**: grey `Skipped — order not completed`
- **No HTTP 500 errors anywhere**