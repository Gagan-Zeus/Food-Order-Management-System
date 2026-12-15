import React, { useEffect, useState } from "react";
import { toast } from "react-toastify";
import { getMyRestaurant, updateMyRestaurant } from "../../services/restaurantService";

const RestaurantProfile = () => {
  const [loading, setLoading] = useState(true);
  const [saving, setSaving] = useState(false);
  const [form, setForm] = useState({
    name: "",
    description: "",
    cuisineText: "",
    phone: "",
    email: "",
    address: "",
    city: "",
    state: "",
    zip: "",
    latitude: "22.5726",
    longitude: "88.3639",
    openTime: "10:00",
    closeTime: "23:00",
    deliveryFee: "25",
    estimatedPrepMinutes: "25",
    open: true,
    commissionPercent: 15,
    status: "ACTIVE",
  });

  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const rest = await getMyRestaurant();
        if (!active) return;
        setForm({
          name: rest.name || "",
          description: rest.description || "",
          cuisineText: (rest.cuisineTypes || []).join(", "),
          phone: rest.phone || "",
          email: rest.email || "",
          address: rest.address || "",
          city: rest.city || "",
          state: rest.state || "",
          zip: rest.zip || "",
          latitude: String(rest.latitude ?? 22.5726),
          longitude: String(rest.longitude ?? 88.3639),
          openTime: rest.openTime || "10:00",
          closeTime: rest.closeTime || "23:00",
          deliveryFee: String(rest.deliveryFee ?? 25),
          estimatedPrepMinutes: String(rest.estimatedPrepMinutes ?? 25),
          open: rest.open !== false,
          commissionPercent: rest.commissionPercent ?? 15,
          status: rest.status || "ACTIVE",
        });
      } catch {
        if (active) toast.error("Could not load restaurant settings");
      } finally {
        if (active) setLoading(false);
      }
    };
    void load();
    return () => { active = false; };
  }, []);

  const handleSubmit = async (event) => {
    event.preventDefault();
    setSaving(true);
    try {
      const updated = await updateMyRestaurant({
        name: form.name,
        description: form.description,
        cuisineTypes: form.cuisineText.split(",").map((s) => s.trim()).filter(Boolean),
        phone: form.phone,
        email: form.email,
        address: form.address,
        city: form.city,
        state: form.state,
        zip: form.zip,
        latitude: Number(form.latitude) || 22.5726,
        longitude: Number(form.longitude) || 88.3639,
        openTime: form.openTime,
        closeTime: form.closeTime,
        deliveryFee: Number(form.deliveryFee) || 0,
        estimatedPrepMinutes: Number(form.estimatedPrepMinutes) || 25,
        open: form.open,
      });
      localStorage.setItem("adminRestaurantName", updated.name);
      toast.success("Restaurant settings saved");
    } catch {
      toast.error("Failed to save restaurant settings");
    } finally {
      setSaving(false);
    }
  };

  if (loading) {
    return (
      <div className="empty-state admin-panel">
        <div className="empty-state-icon"><i className="bi bi-arrow-repeat spin" aria-hidden="true" /></div>
        <h3>Loading restaurant profile</h3>
      </div>
    );
  }

  return (
    <div>
      <div className="page-heading">
        <div>
          <p className="eyebrow">Partner Settings</p>
          <h1>My Restaurant</h1>
          <p>Control your kitchen hours, delivery fee, prep time, and open/closed status.</p>
        </div>
        <span className={`status-badge ${form.status === "ACTIVE" ? "status-badge--delivered" : "status-badge--failed"}`}>
          Platform Status: {form.status} · {form.commissionPercent}% Commission
        </span>
      </div>

      <form className="admin-panel" onSubmit={handleSubmit}>
        <div className="panel-heading">
          <div>
            <h2>Kitchen Details & Operations</h2>
            <p>Changes reflect immediately on the customer storefront.</p>
          </div>
          <span className="panel-step">01</span>
        </div>

        <div className="food-details-fields">
          <div className="availability-field">
            <div>
              <label htmlFor="kitchen-open">Accepting Customer Orders</label>
              <p>Turn off to temporarily close your kitchen without hiding your menu.</p>
            </div>
            <label className="availability-switch">
              <input
                type="checkbox"
                id="kitchen-open"
                checked={form.open}
                onChange={(e) => setForm({ ...form, open: e.target.checked })}
              />
              <span aria-hidden="true" />
              <strong>{form.open ? "Open" : "Closed"}</strong>
            </label>
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>Restaurant Name <span>*</span></label>
              <input type="text" required value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
            </div>
            <div className="field-group">
              <label>Cuisines (comma separated)</label>
              <input type="text" value={form.cuisineText} onChange={(e) => setForm({ ...form, cuisineText: e.target.value })} />
            </div>
          </div>

          <div className="field-group">
            <label>Description</label>
            <textarea rows="3" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>Delivery Fee (₹)</label>
              <input type="number" min="0" step="1" value={form.deliveryFee} onChange={(e) => setForm({ ...form, deliveryFee: e.target.value })} />
            </div>
            <div className="field-group">
              <label>Estimated Prep Time (minutes)</label>
              <input type="number" min="5" step="1" value={form.estimatedPrepMinutes} onChange={(e) => setForm({ ...form, estimatedPrepMinutes: e.target.value })} />
            </div>
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>Opening Time</label>
              <input type="text" value={form.openTime} onChange={(e) => setForm({ ...form, openTime: e.target.value })} placeholder="10:00" />
            </div>
            <div className="field-group">
              <label>Closing Time</label>
              <input type="text" value={form.closeTime} onChange={(e) => setForm({ ...form, closeTime: e.target.value })} placeholder="23:00" />
            </div>
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>Contact Phone</label>
              <input type="tel" value={form.phone} onChange={(e) => setForm({ ...form, phone: e.target.value })} placeholder="9876543210" />
            </div>
            <div className="field-group">
              <label>Contact Email</label>
              <input type="email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} placeholder="kitchen@masalabox.in" />
            </div>
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>Address</label>
              <input type="text" value={form.address} onChange={(e) => setForm({ ...form, address: e.target.value })} />
            </div>
            <div className="field-group">
              <label>City</label>
              <input type="text" value={form.city} onChange={(e) => setForm({ ...form, city: e.target.value })} />
            </div>
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>State</label>
              <input type="text" value={form.state} onChange={(e) => setForm({ ...form, state: e.target.value })} />
            </div>
            <div className="field-group">
              <label>ZIP / PIN Code</label>
              <input type="text" value={form.zip} onChange={(e) => setForm({ ...form, zip: e.target.value })} />
            </div>
          </div>

          <div className="field-row">
            <div className="field-group">
              <label>Origin Latitude</label>
              <input type="number" step="0.0001" value={form.latitude} onChange={(e) => setForm({ ...form, latitude: e.target.value })} />
            </div>
            <div className="field-group">
              <label>Origin Longitude</label>
              <input type="number" step="0.0001" value={form.longitude} onChange={(e) => setForm({ ...form, longitude: e.target.value })} />
            </div>
          </div>
        </div>

        <div className="form-actions">
          <p><i className="bi bi-shield-check me-1" aria-hidden="true" /> Delivery route simulation starts from your kitchen coordinates.</p>
          <button type="submit" className="admin-button button-red" disabled={saving}>
            {saving ? "Saving..." : "Save Restaurant Settings"}
          </button>
        </div>
      </form>
    </div>
  );
};

export default RestaurantProfile;
