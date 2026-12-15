import React, { useEffect, useState } from "react";
import { createPortal } from "react-dom";
import { toast } from "react-toastify";
import {
  assignRestaurantPartner,
  createRestaurantAccount,
  getAllRestaurants,
  updateRestaurantCommission,
  updateRestaurantStatus,
} from "../../services/superAdminService";

const initialForm = {
  restaurantName: "",
  ownerName: "",
  ownerEmail: "",
  ownerPassword: "",
  description: "",
  cuisineText: "North Indian, Biryani",
  address: "",
  city: "Kolkata",
  state: "West Bengal",
  zip: "700001",
  phone: "",
  deliveryFee: "25",
  estimatedPrepMinutes: "25",
  commissionPercent: "15",
};

const ManageRestaurants = () => {
  const [restaurants, setRestaurants] = useState([]);
  const [loading, setLoading] = useState(true);
  const [showCreateModal, setShowCreateModal] = useState(false);
  const [assignTarget, setAssignTarget] = useState(null);
  const [partnerForm, setPartnerForm] = useState({ name: "", email: "", password: "" });
  const [submitting, setSubmitting] = useState(false);
  const [form, setForm] = useState(initialForm);

  const loadRestaurants = async () => {
    try {
      setLoading(true);
      const list = await getAllRestaurants();
      setRestaurants(list);
    } catch {
      toast.error("Failed to fetch restaurants");
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    void loadRestaurants();
  }, []);

  const handleToggleStatus = async (rest) => {
    const nextStatus = rest.status === "ACTIVE" ? "SUSPENDED" : "ACTIVE";
    try {
      const updated = await updateRestaurantStatus(rest.id, nextStatus);
      setRestaurants((prev) => prev.map((r) => (r.id === rest.id ? updated : r)));
      toast.success(`${rest.name} is now ${nextStatus}`);
    } catch {
      toast.error("Could not update restaurant status");
    }
  };

  const handleEditCommission = async (rest) => {
    const input = window.prompt(
      `Enter platform commission % for ${rest.name}:`,
      String(rest.commissionPercent ?? 15)
    );
    if (input === null) return;
    const value = Number(input);
    if (Number.isNaN(value) || value < 0 || value > 100) {
      toast.error("Enter a valid commission between 0 and 100");
      return;
    }
    try {
      const updated = await updateRestaurantCommission(rest.id, value);
      setRestaurants((prev) => prev.map((r) => (r.id === rest.id ? updated : r)));
      toast.success("Commission updated");
    } catch {
      toast.error("Failed to update commission");
    }
  };

  const handleCreate = async (event) => {
    event.preventDefault();
    setSubmitting(true);
    try {
      const payload = {
        restaurantName: form.restaurantName,
        ownerName: form.ownerName,
        ownerEmail: form.ownerEmail,
        ownerPassword: form.ownerPassword,
        description: form.description,
        cuisineTypes: form.cuisineText
          .split(",")
          .map((c) => c.trim())
          .filter(Boolean),
        address: form.address,
        city: form.city,
        state: form.state,
        zip: form.zip,
        phone: form.phone,
        deliveryFee: Number(form.deliveryFee) || 25,
        estimatedPrepMinutes: Number(form.estimatedPrepMinutes) || 25,
        commissionPercent: Number(form.commissionPercent) || 15,
      };
      const created = await createRestaurantAccount(payload);
      setRestaurants((prev) => [created, ...prev]);
      toast.success(`Created ${created.name} and partner login`);
      setForm(initialForm);
      setShowCreateModal(false);
    } catch (error) {
      toast.error(error.response?.data?.message || "Failed to create restaurant account");
    } finally {
      setSubmitting(false);
    }
  };

  const handleAssignPartner = async (event) => {
    event.preventDefault();
    if (!assignTarget) return;
    setSubmitting(true);
    try {
      const updated = await assignRestaurantPartner(assignTarget.id, partnerForm);
      setRestaurants((prev) => prev.map((r) => (r.id === assignTarget.id ? updated : r)));
      toast.success(`Assigned ${updated.ownerEmail} to ${assignTarget.name}`);
      setAssignTarget(null);
      setPartnerForm({ name: "", email: "", password: "" });
    } catch (error) {
      toast.error(error.response?.data?.message || "Failed to assign partner login");
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <div className="page-heading">
        <div>
          <p className="eyebrow">Super Admin Control</p>
          <h1>Restaurants</h1>
          <p>Provision new restaurant partner accounts, manage commissions, and control status.</p>
        </div>
        <button type="button" className="admin-button button-red" onClick={() => setShowCreateModal(true)}>
          <i className="bi bi-plus-lg" aria-hidden="true" /> Create Restaurant Account
        </button>
      </div>

      <section className="admin-panel">
        <div className="panel-heading">
          <div>
            <h2>All Partner Kitchens</h2>
            <p>Only Super Admin can create or suspend restaurant accounts.</p>
          </div>
          <span className="panel-step">{restaurants.length}</span>
        </div>

        {loading ? (
          <div className="empty-state">
            <div className="empty-state-icon"><i className="bi bi-arrow-repeat spin" aria-hidden="true" /></div>
            <h3>Loading restaurants</h3>
          </div>
        ) : (
          <div className="table-scroll">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Restaurant</th>
                  <th>Partner Email</th>
                  <th>Delivery Fee</th>
                  <th>Prep</th>
                  <th>Commission</th>
                  <th>Status</th>
                  <th className="align-right">Actions</th>
                </tr>
              </thead>
              <tbody>
                {restaurants.map((rest) => (
                  <tr key={rest.id}>
                    <td>
                      <strong>{rest.name}</strong>
                      <div style={{ fontSize: "10px", color: "#8d8d96" }}>
                        {(rest.cuisineTypes || []).join(", ")} · {rest.menuItemCount} items
                      </div>
                    </td>
                    <td>
                      {rest.ownerEmail ? (
                        rest.ownerEmail
                      ) : (
                        <button
                          type="button"
                          className="customer-link"
                          style={{ marginTop: 0 }}
                          onClick={() => {
                            setAssignTarget(rest);
                            setPartnerForm({ name: `${rest.name} Admin`, email: "", password: "" });
                          }}
                        >
                          Assign login <i className="bi bi-person-plus" />
                        </button>
                      )}
                    </td>
                    <td>₹{Number(rest.deliveryFee || 0).toFixed(0)}</td>
                    <td>{rest.estimatedPrepMinutes || 25} min</td>
                    <td>
                      <button
                        type="button"
                        className="customer-link"
                        style={{ marginTop: 0 }}
                        onClick={() => handleEditCommission(rest)}
                      >
                        {Number(rest.commissionPercent || 0).toFixed(1)}% <i className="bi bi-pencil" />
                      </button>
                    </td>
                    <td>
                      <span className={`status-badge ${rest.status === "ACTIVE" ? "status-badge--delivered" : "status-badge--failed"}`}>
                        {rest.status}
                      </span>
                    </td>
                    <td className="align-right">
                      <button
                        type="button"
                        className="admin-button button-outline"
                        style={{ minHeight: "34px", padding: "6px 12px", fontSize: "11px" }}
                        onClick={() => handleToggleStatus(rest)}
                      >
                        {rest.status === "ACTIVE" ? "Suspend" : "Activate"}
                      </button>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>

      {showCreateModal &&
        createPortal(
          <div
            className="admin-modal-overlay"
            role="dialog"
            aria-modal="true"
            onClick={(e) => {
              if (e.target === e.currentTarget) setShowCreateModal(false);
            }}
          >
            <div className="admin-modal-dialog" style={{ width: "min(620px, calc(100vw - 32px))" }}>
              <div className="admin-modal-header">
                <div>
                  <p className="eyebrow">Super Admin Provisioning</p>
                  <h3>Create Restaurant & Partner Login</h3>
                </div>
                <button type="button" className="admin-modal-close" onClick={() => setShowCreateModal(false)}>
                  <i className="bi bi-x-lg" />
                </button>
              </div>
              <form onSubmit={handleCreate}>
                <div className="admin-modal-body">
                  <div className="field-row">
                    <div className="field-group">
                      <label>Restaurant Name <span>*</span></label>
                      <input type="text" required value={form.restaurantName} onChange={(e) => setForm({ ...form, restaurantName: e.target.value })} placeholder="e.g. Spice Route Kitchen" />
                    </div>
                    <div className="field-group">
                      <label>Owner Name <span>*</span></label>
                      <input type="text" required value={form.ownerName} onChange={(e) => setForm({ ...form, ownerName: e.target.value })} placeholder="Partner full name" />
                    </div>
                  </div>
                  <div className="field-row">
                    <div className="field-group">
                      <label>Partner Login Email <span>*</span></label>
                      <input type="email" required value={form.ownerEmail} onChange={(e) => setForm({ ...form, ownerEmail: e.target.value })} placeholder="partner@restaurant.com" />
                    </div>
                    <div className="field-group">
                      <label>Initial Password <span>*</span></label>
                      <input type="password" required value={form.ownerPassword} onChange={(e) => setForm({ ...form, ownerPassword: e.target.value })} placeholder="Temporary password" />
                    </div>
                  </div>
                  <div className="field-group">
                    <label>Cuisines (comma separated)</label>
                    <input type="text" value={form.cuisineText} onChange={(e) => setForm({ ...form, cuisineText: e.target.value })} />
                  </div>
                  <div className="field-group">
                    <label>Description</label>
                    <input type="text" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} placeholder="Short kitchen tagline" />
                  </div>
                  <div className="field-row">
                    <div className="field-group">
                      <label>Address</label>
                      <input type="text" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} placeholder="Street address" />
                    </div>
                    <div className="field-group">
                      <label>City</label>
                      <input type="text" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
                    </div>
                  </div>
                  <div className="field-row" style={{ gridTemplateColumns: "1fr 1fr 1fr" }}>
                    <div className="field-group">
                      <label>Delivery Fee (₹)</label>
                      <input type="number" min="0" step="1" value={form.deliveryFee} onChange={(e) => setForm({ ...form, deliveryFee: e.target.value })} />
                    </div>
                    <div className="field-group">
                      <label>Prep Time (min)</label>
                      <input type="number" min="5" step="1" value={form.estimatedPrepMinutes} onChange={(e) => setForm({ ...form, estimatedPrepMinutes: e.target.value })} />
                    </div>
                    <div className="field-group">
                      <label>Commission (%)</label>
                      <input type="number" min="0" max="100" step="0.5" value={form.commissionPercent} onChange={(e) => setForm({ ...form, commissionPercent: e.target.value })} />
                    </div>
                  </div>
                </div>
                <div className="admin-modal-footer" style={{ padding: "16px 28px 24px", display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                  <button type="button" className="admin-button button-outline" onClick={() => setShowCreateModal(false)}>Cancel</button>
                  <button type="submit" className="admin-button button-red" disabled={submitting}>
                    {submitting ? "Creating..." : "Create Account"}
                  </button>
                </div>
              </form>
            </div>
          </div>,
          document.body
        )}

      {assignTarget &&
        createPortal(
          <div
            className="admin-modal-overlay"
            role="dialog"
            aria-modal="true"
            onClick={(e) => {
              if (e.target === e.currentTarget) setAssignTarget(null);
            }}
          >
            <div className="admin-modal-dialog" style={{ width: "min(480px, calc(100vw - 32px))" }}>
              <div className="admin-modal-header">
                <div>
                  <p className="eyebrow">Super Admin Provisioning</p>
                  <h3>Assign Partner Login</h3>
                </div>
                <button type="button" className="admin-modal-close" onClick={() => setAssignTarget(null)}>
                  <i className="bi bi-x-lg" />
                </button>
              </div>
              <form onSubmit={handleAssignPartner}>
                <div className="admin-modal-body">
                  <p style={{ margin: 0, fontSize: "12px", color: "#686870" }}>
                    Create a <code>RESTAURANT_ADMIN</code> login for <strong>{assignTarget.name}</strong>.
                  </p>
                  <div className="field-group">
                    <label>Partner Name <span>*</span></label>
                    <input
                      type="text"
                      required
                      value={partnerForm.name}
                      onChange={(e) => setPartnerForm({ ...partnerForm, name: e.target.value })}
                    />
                  </div>
                  <div className="field-group">
                    <label>Partner Login Email <span>*</span></label>
                    <input
                      type="email"
                      required
                      value={partnerForm.email}
                      onChange={(e) => setPartnerForm({ ...partnerForm, email: e.target.value })}
                      placeholder="partner@restaurant.com"
                    />
                  </div>
                  <div className="field-group">
                    <label>Password <span>*</span></label>
                    <input
                      type="password"
                      required
                      value={partnerForm.password}
                      onChange={(e) => setPartnerForm({ ...partnerForm, password: e.target.value })}
                      placeholder="Set initial password"
                    />
                  </div>
                </div>
                <div className="admin-modal-footer" style={{ padding: "16px 28px 24px", display: "flex", justifyContent: "flex-end", gap: "10px" }}>
                  <button type="button" className="admin-button button-outline" onClick={() => setAssignTarget(null)}>Cancel</button>
                  <button type="submit" className="admin-button button-red" disabled={submitting}>
                    {submitting ? "Assigning..." : "Assign Login"}
                  </button>
                </div>
              </form>
            </div>
          </div>,
          document.body
        )}
    </div>
  );
};

export default ManageRestaurants;
