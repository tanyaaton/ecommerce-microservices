# Task: Graceful Out-of-Stock Handling in Saga Tracking UI

## Context

This is a Spring Boot microservices e-commerce project using an event-driven Saga pattern with Kafka. The services involved are:

- **order-service** — creates orders and tracks saga state
- **inventory-service** — reserves stock; publishes failure event when out of stock
- **payment-service** — processes payment after inventory is reserved
- **shipping-service** — creates shipment after payment succeeds
- **mvp-frontend** — a vanilla JS frontend with a "Track Saga Flow" section (section 3) that queries all services by order ID and displays the results

## The Problem

When a user tries to order a product that has **run out of stock**, the saga fails at the inventory step — no payment or shipment record is ever created. However, the frontend's **"3) Track Saga Flow"** section still calls:

- `GET /api/payments/order/{orderId}`
- `GET /api/shipping/order/{orderId}`

Both of these endpoints currently throw a `RuntimeException` when no record is found, which results in an **HTTP 500 Internal Server Error**. The frontend then displays a red **"HTTP 500"** error card for both the Payment Service and Shipping Service panels, which is confusing and misleading to the user.

## What We Want

Adjust the system so that when an order fails due to out-of-stock inventory:

1. **The Payment Service and Shipping Service endpoints should NOT return HTTP 500.** Instead, they should return a user-friendly response that clearly communicates the order was not completed.

2. **The response should include a descriptive message**, for example:
   - Payment: *"Order was not completed — no payment was processed. This may be due to insufficient inventory stock."*
   - Shipping: *"Order was not completed — no shipment was created. This may be due to insufficient inventory stock or payment failure."*

3. **The frontend "3) Track Saga Flow" section should display this message clearly** in the Payment Service and Shipping Service cards — specifically as a labelled row (e.g. `Message: Order was not completed...`) rather than a generic error card.

4. **Both the Payment and Shipping cards should look visually consistent** when the order was not completed — same badge style, same layout.

5. **The saga lane diagram** (the row of nodes at the top of section 3) should reflect the skipped state:
   - The Inventory node should indicate the reservation failed (out of stock)
   - The Payment and Shipping nodes should show they were skipped, not errored

6. **No HTTP error codes** (4xx or 5xx) should be returned for this scenario. The response should always be HTTP 200 with a structured JSON body.

## Desired End Result

When a user places an order for an out-of-stock product and then tracks it in section 3:

- **Payment Service card** displays a `NOT APPLICABLE` badge and a `Message` row reading: *"Order was not completed — no payment was processed. This may be due to insufficient inventory stock."*
- **Shipping Service card** displays a `NOT APPLICABLE` badge and a `Message` row reading: *"Order was not completed — no shipment was created. This may be due to insufficient inventory stock or payment failure."*
- **Saga lane — Inventory node**: shows a red/error state indicating inventory reservation failed
- **Saga lane — Payment node**: shows a neutral/grey state with text "Skipped — order not completed"
- **Saga lane — Shipping node**: shows a neutral/grey state with text "Skipped — order not completed"
- **No red HTTP error cards** appear anywhere in the saga tracking section for this scenario

## Scope

- Modify `payment-service` and `shipping-service` backend code only as needed to return friendly responses
- Modify `mvp-frontend/app.js` to render the friendly responses correctly
- Do not change the saga event flow, Kafka topics, or order processing logic
- Create new files (e.g. exception classes, handlers) if necessary