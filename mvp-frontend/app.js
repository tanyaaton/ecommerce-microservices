const API_PREFIX = "/gateway";

const gatewayStatus = document.getElementById("gateway-status");
const inventoryFeedback = document.getElementById("inventory-feedback");
const orderFeedback = document.getElementById("order-feedback");
const flowFeedback = document.getElementById("flow-feedback");
const availabilityFeedback = document.getElementById("availability-feedback");

const inventoryList = document.getElementById("inventory-list");
const createdOrderView = document.getElementById("created-order");

const flowOrderView = document.getElementById("flow-order");
const flowPaymentView = document.getElementById("flow-payment");
const flowShippingView = document.getElementById("flow-shipping");
const flowNotifyOrderView = document.getElementById("flow-notify-order");
const flowNotifyCustomerView = document.getElementById("flow-notify-customer");
const orderCustomerIdInput = document.getElementById("order-customer-id");
const flowCustomerIdInput = document.getElementById("flow-customer-id");

function setStatus(element, kind, text) {
  element.className = `status status-${kind}`;
  element.textContent = text;
}

function toJson(value) {
  return JSON.stringify(value, null, 2);
}

function displayJson(element, value) {
  element.textContent = typeof value === "string" ? value : toJson(value);
}

function parseError(error) {
  if (error && typeof error === "object" && "message" in error) {
    return error.message;
  }
  return String(error);
}

function generateUuid() {
  if (window.crypto && typeof window.crypto.randomUUID === "function") {
    return window.crypto.randomUUID();
  }

  return "xxxxxxxx-xxxx-4xxx-yxxx-xxxxxxxxxxxx".replace(/[xy]/g, (ch) => {
    const rand = Math.floor(Math.random() * 16);
    const value = ch === "x" ? rand : (rand & 0x3) | 0x8;
    return value.toString(16);
  });
}

async function request(path, options = {}) {
  const response = await fetch(`${API_PREFIX}${path}`, {
    method: options.method || "GET",
    headers: {
      "Content-Type": "application/json",
      ...(options.headers || {}),
    },
    body: options.body ? JSON.stringify(options.body) : undefined,
  });

  const contentType = response.headers.get("content-type") || "";
  const payload = contentType.includes("application/json")
    ? await response.json()
    : await response.text();

  if (!response.ok) {
    throw new Error(`HTTP ${response.status}: ${typeof payload === "string" ? payload : toJson(payload)}`);
  }

  return payload;
}

function renderInventory(items) {
  if (!Array.isArray(items) || items.length === 0) {
    inventoryList.textContent = "Inventory is empty.";
    return;
  }

  const rows = items
    .map(
      (item) => `
        <tr>
          <td><code>${item.id}</code></td>
          <td>${item.name}</td>
          <td>${item.availableQuantity}</td>
          <td><button class="btn btn-small use-item" type="button" data-id="${item.id}" data-name="${item.name}">Use</button></td>
        </tr>
      `,
    )
    .join("");

  inventoryList.innerHTML = `
    <table class="inventory-table">
      <thead>
        <tr>
          <th>ID</th>
          <th>Name</th>
          <th>Available</th>
          <th>Action</th>
        </tr>
      </thead>
      <tbody>${rows}</tbody>
    </table>
  `;
}

async function loadInventory() {
  try {
    const items = await request("/api/inventory");
    renderInventory(items);
    setStatus(inventoryFeedback, "ok", `Loaded ${items.length} inventory item(s).`);
  } catch (error) {
    setStatus(inventoryFeedback, "error", `Failed to load inventory: ${parseError(error)}`);
  }
}

async function checkGatewayHealth() {
  try {
    const data = await request("/actuator/health", { headers: {} });
    setStatus(gatewayStatus, "ok", `Gateway: ${data.status || "UP"}`);
  } catch (error) {
    setStatus(gatewayStatus, "error", `Gateway unreachable: ${parseError(error)}`);
  }
}

document.getElementById("check-gateway").addEventListener("click", checkGatewayHealth);
document.getElementById("generate-order-customer-id").addEventListener("click", () => {
  const uuid = generateUuid();
  orderCustomerIdInput.value = uuid;
  flowCustomerIdInput.value = uuid;
  setStatus(orderFeedback, "ok", `Generated customer UUID: ${uuid}`);
});
document.getElementById("generate-flow-customer-id").addEventListener("click", () => {
  const uuid = generateUuid();
  flowCustomerIdInput.value = uuid;
  setStatus(flowFeedback, "ok", `Generated customer UUID: ${uuid}`);
});

document.getElementById("refresh-inventory").addEventListener("click", loadInventory);

document.getElementById("inventory-form").addEventListener("submit", async (event) => {
  event.preventDefault();

  const payload = {
    name: document.getElementById("inventory-name").value.trim(),
    description: document.getElementById("inventory-description").value.trim(),
    quantity: Number(document.getElementById("inventory-quantity").value),
  };

  try {
    const created = await request("/api/inventory", { method: "POST", body: payload });
    setStatus(inventoryFeedback, "ok", `Inventory item created: ${created.id}`);
    document.getElementById("order-product-id").value = created.id;
    document.getElementById("check-product-id").value = created.id;
    document.getElementById("order-product-name").value = created.name;
    await loadInventory();
  } catch (error) {
    setStatus(inventoryFeedback, "error", `Create failed: ${parseError(error)}`);
  }
});

inventoryList.addEventListener("click", (event) => {
  const target = event.target;
  if (!(target instanceof HTMLElement) || !target.classList.contains("use-item")) {
    return;
  }

  const id = target.getAttribute("data-id") || "";
  const name = target.getAttribute("data-name") || "";
  document.getElementById("order-product-id").value = id;
  document.getElementById("order-product-name").value = name;
  document.getElementById("check-product-id").value = id;
  setStatus(orderFeedback, "ok", `Prefilled product ${name} (${id})`);
});

document.getElementById("order-form").addEventListener("submit", async (event) => {
  event.preventDefault();

  const payload = {
    customerId: orderCustomerIdInput.value.trim(),
    items: [
      {
        productId: document.getElementById("order-product-id").value.trim(),
        productName: document.getElementById("order-product-name").value.trim(),
        quantity: Number(document.getElementById("order-quantity").value),
        price: Number(document.getElementById("order-price").value),
      },
    ],
  };

  try {
    const order = await request("/api/orders", { method: "POST", body: payload });
    displayJson(createdOrderView, order);
    setStatus(orderFeedback, "ok", `Order created: ${order.orderId}`);

    document.getElementById("flow-order-id").value = order.orderId;
    flowCustomerIdInput.value = order.customerId;
  } catch (error) {
    setStatus(orderFeedback, "error", `Order creation failed: ${parseError(error)}`);
    displayJson(createdOrderView, parseError(error));
  }
});

document.getElementById("flow-form").addEventListener("submit", async (event) => {
  event.preventDefault();

  const orderId = document.getElementById("flow-order-id").value.trim();
  const customerId = flowCustomerIdInput.value.trim();

  const calls = [
    request(`/api/orders/${orderId}`),
    request(`/api/payments/order/${orderId}`),
    request(`/api/shipping/order/${orderId}`),
    request(`/api/notifications/order/${orderId}`),
  ];

  if (customerId) {
    calls.push(request(`/api/notifications/customer/${customerId}`));
  }

  const results = await Promise.allSettled(calls);

  const [orderResult, paymentResult, shippingResult, notifyOrderResult, notifyCustomerResult] = results;

  displayJson(
    flowOrderView,
    orderResult.status === "fulfilled" ? orderResult.value : `Unavailable: ${parseError(orderResult.reason)}`,
  );
  displayJson(
    flowPaymentView,
    paymentResult.status === "fulfilled" ? paymentResult.value : `Unavailable: ${parseError(paymentResult.reason)}`,
  );
  displayJson(
    flowShippingView,
    shippingResult.status === "fulfilled" ? shippingResult.value : `Unavailable: ${parseError(shippingResult.reason)}`,
  );
  displayJson(
    flowNotifyOrderView,
    notifyOrderResult.status === "fulfilled" ? notifyOrderResult.value : `Unavailable: ${parseError(notifyOrderResult.reason)}`,
  );

  if (customerId) {
    displayJson(
      flowNotifyCustomerView,
      notifyCustomerResult && notifyCustomerResult.status === "fulfilled"
        ? notifyCustomerResult.value
        : `Unavailable: ${parseError(notifyCustomerResult ? notifyCustomerResult.reason : "No result")}`,
    );
  } else {
    displayJson(flowNotifyCustomerView, "Provide customerId to query customer notifications.");
  }

  const successCount = results.filter((item) => item.status === "fulfilled").length;
  if (successCount === results.length) {
    setStatus(flowFeedback, "ok", `Loaded ${successCount}/${results.length} related records.`);
  } else if (successCount > 0) {
    setStatus(flowFeedback, "warn", `Loaded ${successCount}/${results.length}. Some services may still be processing.`);
  } else {
    setStatus(flowFeedback, "error", "No records loaded. Verify ids and service health.");
  }
});

document.getElementById("availability-form").addEventListener("submit", async (event) => {
  event.preventDefault();

  const productId = document.getElementById("check-product-id").value.trim();
  const quantity = Number(document.getElementById("check-quantity").value);

  try {
    const available = await request(`/api/inventory/check?productId=${encodeURIComponent(productId)}&quantity=${encodeURIComponent(quantity)}`);
    if (available === true) {
      setStatus(availabilityFeedback, "ok", `Inventory is available for quantity ${quantity}.`);
    } else {
      setStatus(availabilityFeedback, "warn", `Inventory is NOT available for quantity ${quantity}.`);
    }
  } catch (error) {
    setStatus(availabilityFeedback, "error", `Availability check failed: ${parseError(error)}`);
  }
});

loadInventory();
checkGatewayHealth();
