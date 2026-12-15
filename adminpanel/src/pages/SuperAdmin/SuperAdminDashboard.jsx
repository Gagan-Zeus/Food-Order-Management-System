import React, { useEffect, useState } from "react";
import { Link } from "react-router-dom";
import { toast } from "react-toastify";
import { getAllRestaurants, getSuperAdminOverview } from "../../services/superAdminService";

const SuperAdminDashboard = () => {
  const [overview, setOverview] = useState(null);
  const [restaurants, setRestaurants] = useState([]);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const [ov, rests] = await Promise.all([
          getSuperAdminOverview(),
          getAllRestaurants(),
        ]);
        if (active) {
          setOverview(ov);
          setRestaurants(rests);
        }
      } catch {
        if (active) toast.error("Failed to load Super Admin dashboard");
      } finally {
        if (active) setLoading(false);
      }
    };
    void load();
    return () => { active = false; };
  }, []);

  return (
    <div>
      <div className="page-heading">
        <div>
          <p className="eyebrow">Platform Super Admin</p>
          <h1>Marketplace Overview</h1>
          <p>Monitor partner kitchens, platform GMV, and commission earnings.</p>
        </div>
        <Link to="/super-admin/restaurants" className="admin-button button-red">
          <i className="bi bi-plus-lg" aria-hidden="true" /> Create Restaurant
        </Link>
      </div>

      <div className="stat-grid">
        <div className="stat-card">
          <span className="stat-icon"><i className="bi bi-shop" aria-hidden="true" /></span>
          <div>
            <p>Partner restaurants</p>
            <strong>{loading ? "—" : overview?.totalRestaurants ?? 0}</strong>
            <small>{loading ? "" : `${overview?.activeRestaurants ?? 0} active`}</small>
          </div>
        </div>
        <div className="stat-card">
          <span className="stat-icon stat-icon--green"><i className="bi bi-currency-rupee" aria-hidden="true" /></span>
          <div>
            <p>Total GMV (Paid)</p>
            <strong>{loading ? "—" : `₹${Number(overview?.totalGmv || 0).toFixed(2)}`}</strong>
            <small>{loading ? "" : `${overview?.totalOrders ?? 0} orders`}</small>
          </div>
        </div>
        <div className="stat-card">
          <span className="stat-icon stat-icon--yellow"><i className="bi bi-percent" aria-hidden="true" /></span>
          <div>
            <p>Platform commission</p>
            <strong>{loading ? "—" : `₹${Number(overview?.totalPlatformCommission || 0).toFixed(2)}`}</strong>
            <small>{loading ? "" : `${overview?.totalMenuItems ?? 0} dishes`}</small>
          </div>
        </div>
      </div>

      <section className="admin-panel">
        <div className="panel-heading">
          <div>
            <h2>Restaurant performance</h2>
            <p>Live snapshot across all partner kitchens on MasalaBox.</p>
          </div>
          <Link to="/super-admin/restaurants" className="admin-button button-outline">Manage all</Link>
        </div>
        {loading ? (
          <div className="empty-state">
            <div className="empty-state-icon"><i className="bi bi-arrow-repeat spin" aria-hidden="true" /></div>
            <h3>Loading marketplace data</h3>
          </div>
        ) : restaurants.length === 0 ? (
          <div className="empty-state">
            <h3>No restaurants yet</h3>
            <p>Create your first restaurant partner account to start accepting orders.</p>
          </div>
        ) : (
          <div className="table-scroll">
            <table className="admin-table">
              <thead>
                <tr>
                  <th>Restaurant</th>
                  <th>Owner</th>
                  <th>Menu Items</th>
                  <th>Paid Orders</th>
                  <th>Revenue</th>
                  <th>Commission</th>
                  <th>Status</th>
                </tr>
              </thead>
              <tbody>
                {restaurants.map((rest) => (
                  <tr key={rest.id}>
                    <td>
                      <strong>{rest.name}</strong>
                      <div style={{ fontSize: "10px", color: "#8d8d96" }}>{rest.city || rest.address}</div>
                    </td>
                    <td>{rest.ownerEmail || "—"}</td>
                    <td>{rest.menuItemCount}</td>
                    <td>{rest.orderCount}</td>
                    <td className="price-cell">₹{Number(rest.totalRevenue || 0).toFixed(2)}</td>
                    <td>{Number(rest.commissionPercent || 0).toFixed(1)}%</td>
                    <td>
                      <span className={`status-badge ${rest.status === "ACTIVE" ? "status-badge--delivered" : "status-badge--failed"}`}>
                        {rest.status}
                      </span>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}
      </section>
    </div>
  );
};

export default SuperAdminDashboard;
