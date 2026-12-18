import { useEffect, useState } from "react";
import {
  confirmOrder,
  createOrder,
  deliverOrder,
  fetchDailyReport,
  fetchHealth,
  fetchMenuItems,
  fetchOrderDetail,
  fetchOrders,
  increaseOrderQuantity,
} from "./api/ordersApi";

const INITIAL_FORM = {
  menuItemId: "1",
  companyName: "",
  deliveryDate: "2026-12-18",
  quantity: "10",
};

const STATUS_LABELS = {
  PENDING: "Chờ xác nhận",
  CONFIRMED: "Đã xác nhận",
  DELIVERED: "Đã giao",
  CANCELLED: "Đã huỷ",
};

const money = (value) => `${Number(value || 0).toLocaleString("vi-VN")} VND`;

export default function App() {
  const [today, setToday] = useState("...");
  const [menuItems, setMenuItems] = useState([]);
  const [orders, setOrders] = useState([]);
  const [form, setForm] = useState(INITIAL_FORM);
  const [filters, setFilters] = useState({ status: "", date: "" });
  const [banner, setBanner] = useState(null);
  const [quantityTarget, setQuantityTarget] = useState(null);
  const [newQuantityInput, setNewQuantityInput] = useState("");
  const [historyPanel, setHistoryPanel] = useState(null);
  const [deliverTarget, setDeliverTarget] = useState(null);
  const [lateMinutesInput, setLateMinutesInput] = useState("0");
  const [reportDate, setReportDate] = useState("");
  const [report, setReport] = useState(null);

  async function refreshList(nextFilters = filters) {
    try {
      const [healthData, ordersData] = await Promise.all([fetchHealth(), fetchOrders(nextFilters)]);
      setToday(healthData.today);
      setOrders(ordersData.orders);
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  useEffect(() => {
    refreshList();
    fetchHealth()
      .then((healthData) => {
        setReportDate(healthData.today);
        return fetchDailyReport(healthData.today);
      })
      .then((data) => setReport(data))
      .catch(() => {});
    fetchMenuItems()
      .then((data) => {
        setMenuItems(data.menuItems);
        if (data.menuItems.length > 0) {
          setForm((prev) => {
            const exists = data.menuItems.some((item) => String(item.id) === String(prev.menuItemId));
            return exists ? prev : { ...prev, menuItemId: String(data.menuItems[0].id) };
          });
        }
      })
      .catch((err) => setBanner({ type: "err", text: err.message }));
  }, []);

  async function handleCreate(event) {
    event.preventDefault();
    try {
      const data = await createOrder({ ...form, menuItemId: Number(form.menuItemId), quantity: Number(form.quantity) });
      setBanner({ type: "ok", text: `Đã tạo đơn #${data.order.id}` });
      setForm(INITIAL_FORM);
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function changeFilter(field, value) {
    const next = { ...filters, [field]: value };
    setFilters(next);
    refreshList(next);
  }

  async function handleConfirm(orderId) {
    try {
      await confirmOrder(orderId);
      setBanner({ type: "ok", text: `Đã xác nhận đơn #${orderId}` });
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openIncreaseQuantity(order) {
    setQuantityTarget(order);
    setNewQuantityInput(String(order.quantity + 5));
  }

  async function handleIncreaseQuantity(event) {
    event.preventDefault();
    if (!quantityTarget) return;
    try {
      const parsed = newQuantityInput === "" ? null : Number(newQuantityInput);
      const data = await increaseOrderQuantity(quantityTarget.id, parsed);
      setBanner({
        type: "ok",
        text: `Đã tăng suất đơn #${quantityTarget.id} lên ${data.order.quantity} suất (phí: ${money(data.fee)})`,
      });
      setHistoryPanel({ order: data.order, history: data.history });
      setQuantityTarget(null);
      setNewQuantityInput("");
      await refreshList();
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleViewHistory(orderId) {
    try {
      const data = await fetchOrderDetail(orderId);
      setHistoryPanel({ order: data.order, history: data.history });
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  function openDeliver(order) {
    setDeliverTarget(order);
    setLateMinutesInput("0");
  }

  async function handleDeliver(event) {
    event.preventDefault();
    if (!deliverTarget) return;
    try {
      const parsedLate = lateMinutesInput === "" ? null : Number(lateMinutesInput);
      const data = await deliverOrder(deliverTarget.id, parsedLate);
      const o = data.order;
      setBanner({
        type: "ok",
        text: `Đã giao đơn #${o.id}: phí DV ${money(o.serviceFee)}, VAT ${money(o.vatAmount)}, tổng ${money(o.totalAmount)}`,
      });
      setDeliverTarget(null);
      setLateMinutesInput("0");
      await refreshList();
      if (reportDate === o.deliveryDate) {
        const updatedReport = await fetchDailyReport(reportDate);
        setReport(updatedReport);
      }
    } catch (err) {
      setBanner({ type: "err", text: err.message });
    }
  }

  async function handleLoadReport(event) {
    if (event) event.preventDefault();
    try {
      const data = await fetchDailyReport(reportDate);
      setReport(data);
    } catch (err) {
      setReport(null);
      setBanner({ type: "err", text: err.message });
    }
  }

  return (
    <div>
      <h1>CateringBox</h1>
      <div className="meta">Đặt suất ăn cho công ty · Ngày hệ thống: {today}</div>

      {banner && <div className={`banner ${banner.type}`}>{banner.text}</div>}

      <div className="card">
        <h3>Tạo đơn suất ăn</h3>
        <form className="form-grid" onSubmit={handleCreate}>
          <select value={form.menuItemId} onChange={(e) => setForm({ ...form, menuItemId: e.target.value })}>
            {menuItems.map((item) => (
              <option key={item.id} value={item.id}>
                {item.name} ({money(item.unitPrice)}/suất, {item.dailyLimit} suất/ngày)
              </option>
            ))}
          </select>
          <input
            placeholder="Tên công ty"
            value={form.companyName}
            onChange={(e) => setForm({ ...form, companyName: e.target.value })}
          />
          <span />
          <label>
            Ngày giao <input type="date" value={form.deliveryDate} onChange={(e) => setForm({ ...form, deliveryDate: e.target.value })} />
          </label>
          <label>
            Số suất <input type="number" min="5" value={form.quantity} onChange={(e) => setForm({ ...form, quantity: e.target.value })} />
          </label>
          <button type="submit">Tạo đơn</button>
        </form>
      </div>

      <div className="card">
        <div className="filter-row">
          <select value={filters.status} onChange={(e) => changeFilter("status", e.target.value)}>
            <option value="">Tất cả trạng thái</option>
            {Object.entries(STATUS_LABELS).map(([value, label]) => (
              <option key={value} value={value}>{label}</option>
            ))}
          </select>
          <input
            type="date"
            aria-label="Lọc theo ngày giao"
            value={filters.date}
            onChange={(e) => changeFilter("date", e.target.value)}
          />
          {filters.date && (
            <button type="button" className="secondary" onClick={() => changeFilter("date", "")}>
              Xoá ngày
            </button>
          )}
        </div>
        <table>
          <thead>
            <tr>
              <th>ID</th><th>Món</th><th>Công ty</th><th>Ngày giao</th><th>Số suất</th><th>Tạm tính</th><th>Thanh toán</th><th>Trạng thái</th><th>Thao tác</th>
            </tr>
          </thead>
          <tbody>
            {orders.map((order) => (
              <tr key={order.id}>
                <td>{order.id}</td>
                <td>{order.menuItem?.name}</td>
                <td>{order.companyName}</td>
                <td>{order.deliveryDate}</td>
                <td>
                  {order.quantity}
                  {order.modifyCount > 0 ? ` (tăng ${order.modifyCount}/2)` : ""}
                </td>
                <td>{money(order.baseAmount + order.addedAmount)}</td>
                <td>
                  {order.status === "DELIVERED" ? (
                    <div className="billing-cell">
                      <strong>{money(order.totalAmount)}</strong>
                      <span className="muted">
                        DV: {money(order.serviceFee)} · VAT: {money(order.vatAmount)}
                        {order.lateMinutes > 0 ? ` · Trễ ${order.lateMinutes}p` : ""}
                      </span>
                    </div>
                  ) : (
                    "-"
                  )}
                </td>
                <td>{STATUS_LABELS[order.status] || order.status}</td>
                <td className="actions-cell">
                  {order.status === "PENDING" && (
                    <button type="button" onClick={() => handleConfirm(order.id)}>
                      Xác nhận
                    </button>
                  )}
                  {(order.status === "PENDING" || order.status === "CONFIRMED") && (
                    <button type="button" className="secondary" onClick={() => openIncreaseQuantity(order)}>
                      Tăng suất
                    </button>
                  )}
                  {order.status === "CONFIRMED" && order.deliveryDate === today && (
                    <button type="button" onClick={() => openDeliver(order)}>
                      Giao đơn
                    </button>
                  )}
                  <button type="button" className="secondary" onClick={() => handleViewHistory(order.id)}>
                    Lịch sử
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>

      {deliverTarget && (
        <div className="card">
          <h3>
            Giao đơn #{deliverTarget.id} ({deliverTarget.companyName} – ngày giao: {deliverTarget.deliveryDate})
          </h3>
          <form className="inline-form" onSubmit={handleDeliver}>
            <label>
              Số phút giao trễ (không bắt buộc)
              <input
                type="number"
                min="0"
                value={lateMinutesInput}
                onChange={(e) => setLateMinutesInput(e.target.value)}
              />
            </label>
            <button type="submit">Xác nhận giao</button>
            <button type="button" className="secondary" onClick={() => setDeliverTarget(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {quantityTarget && (
        <div className="card">
          <h3>
            Tăng suất cho đơn #{quantityTarget.id} ({quantityTarget.companyName} – hiện tại: {quantityTarget.quantity} suất)
          </h3>
          <form className="inline-form" onSubmit={handleIncreaseQuantity}>
            <label>
              Số suất mới
              <input
                type="number"
                value={newQuantityInput}
                onChange={(e) => setNewQuantityInput(e.target.value)}
              />
            </label>
            <button type="submit">Lưu tăng suất</button>
            <button type="button" className="secondary" onClick={() => setQuantityTarget(null)}>
              Đóng
            </button>
          </form>
        </div>
      )}

      {historyPanel && (
        <div className="card">
          <div className="panel-header">
            <h3>
              Lịch sử tăng suất – Đơn #{historyPanel.order.id} ({historyPanel.order.companyName})
            </h3>
            <button type="button" className="secondary" onClick={() => setHistoryPanel(null)}>
              Đóng
            </button>
          </div>
          {historyPanel.history.length === 0 ? (
            <p className="muted">Chưa có bản ghi lịch sử tăng suất nào trong CSDL cho đơn này.</p>
          ) : (
            <table>
              <thead>
                <tr>
                  <th>ID</th><th>Số suất cũ</th><th>Số suất mới</th><th>Số suất thêm</th><th>Phí tăng suất</th><th>Ngày thực hiện</th>
                </tr>
              </thead>
              <tbody>
                {historyPanel.history.map((item) => (
                  <tr key={item.id}>
                    <td>{item.id}</td>
                    <td>{item.oldQuantity}</td>
                    <td>{item.newQuantity}</td>
                    <td>+{item.addedBoxes}</td>
                    <td>{money(item.fee)}</td>
                    <td>{item.changedDate}</td>
                  </tr>
                ))}
              </tbody>
            </table>
          )}
        </div>
      )}

      <div className="card">
        <h3>Báo cáo theo ngày giao</h3>
        <form className="inline-form" onSubmit={handleLoadReport}>
          <label>
            Ngày giao
            <input
              type="date"
              aria-label="Ngày báo cáo"
              value={reportDate}
              onChange={(e) => setReportDate(e.target.value)}
            />
          </label>
          <button type="submit">Xem báo cáo</button>
        </form>
        {report && (
          <div className="report-grid">
            <div className="metric-box">
              <div className="metric-label">Số đơn đã giao</div>
              <div className="metric-value">{report.deliveredOrders}</div>
            </div>
            <div className="metric-box">
              <div className="metric-label">Tổng số suất đã giao</div>
              <div className="metric-value">
                {report.deliveredBoxes} / {report.totalDailyLimit}
              </div>
            </div>
            <div className="metric-box">
              <div className="metric-label">Tỷ lệ lấp đầy</div>
              <div className="metric-value">{report.fillRatePercent}%</div>
            </div>
            <div className="metric-box">
              <div className="metric-label">Doanh thu</div>
              <div className="metric-value">{money(report.totalRevenue)}</div>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
