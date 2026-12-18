async function parseResponse(res) {
  const data = await res.json().catch(() => ({}));
  if (!res.ok) {
    throw new Error(data.error || `Request failed (${res.status})`);
  }
  return data;
}

export async function fetchHealth() {
  return parseResponse(await fetch("/api/health"));
}

export async function fetchMenuItems() {
  return parseResponse(await fetch("/api/menu-items"));
}

export async function fetchOrders({ status = "", date = "" } = {}) {
  const params = new URLSearchParams();
  if (status) params.set("status", status);
  if (date) params.set("date", date);
  const query = params.toString();
  return parseResponse(await fetch(`/api/orders${query ? `?${query}` : ""}`));
}

export async function createOrder(payload) {
  return parseResponse(
    await fetch("/api/orders", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export async function confirmOrder(orderId) {
  return parseResponse(
    await fetch(`/api/orders/${orderId}/confirm`, {
      method: "POST",
    })
  );
}

export async function fetchOrderDetail(orderId) {
  return parseResponse(await fetch(`/api/orders/${orderId}`));
}

export async function increaseOrderQuantity(orderId, newQuantity) {
  return parseResponse(
    await fetch(`/api/orders/${orderId}/quantity`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ newQuantity }),
    })
  );
}

export async function deliverOrder(orderId, lateMinutes) {
  const payload = lateMinutes === "" || lateMinutes === null || lateMinutes === undefined ? {} : { lateMinutes };
  return parseResponse(
    await fetch(`/api/orders/${orderId}/deliver`, {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(payload),
    })
  );
}

export async function fetchDailyReport(date) {
  const params = new URLSearchParams();
  if (date) params.set("date", date);
  return parseResponse(await fetch(`/api/reports/daily?${params.toString()}`));
}
