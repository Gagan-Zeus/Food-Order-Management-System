import React from "react";
import { Link, NavLink, useLocation } from "react-router-dom";
import { assets } from "../../assets/assests";

const Sidebar = ({ sidebarVisible, onNavigate, onClose }) => {
  const { pathname } = useLocation();
  const role = localStorage.getItem("adminRole") || "RESTAURANT_ADMIN";
  const restaurantName = localStorage.getItem("adminRestaurantName") || "Restaurant workspace";
  const isSuperAdmin = role === "SUPER_ADMIN";

  return (
    <aside
      className={`admin-sidebar ${sidebarVisible ? "is-open" : ""}`}
      id="sidebar-wrapper"
    >
      <div className="sidebar-brand-row">
        <Link to="/" className="admin-brand" onClick={onNavigate} aria-label="Masalabox menu">
          <span className="brand-mark"><img src={assets.brandMark} alt="" /></span>
          <span>masalabox<span className="brand-dot">.</span></span>
        </Link>
        <button className="icon-button sidebar-close" onClick={onClose} aria-label="Close navigation"><i className="bi bi-x-lg" aria-hidden="true" /></button>
      </div>
      <div className="workspace-label">
        <span /> {isSuperAdmin ? "Platform Super Admin" : restaurantName}
      </div>
      <nav className="sidebar-navigation" aria-label="Main navigation">
        {isSuperAdmin ? (
          <>
            <p className="nav-section-label">PLATFORM CONTROL</p>
            <NavLink to="/super-admin/dashboard" className={({ isActive }) => `sidebar-link ${isActive ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-speedometer2" aria-hidden="true" /><span>Overview</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
            <NavLink to="/super-admin/restaurants" className={({ isActive }) => `sidebar-link ${isActive ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-shop" aria-hidden="true" /><span>Restaurants</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
            <NavLink to="/super-admin/orders" className={({ isActive }) => `sidebar-link ${isActive ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-bag-check" aria-hidden="true" /><span>All Orders</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
          </>
        ) : (
          <>
            <p className="nav-section-label">MANAGE RESTAURANT</p>
            <NavLink to="/restaurant" className={({ isActive }) => `sidebar-link ${isActive ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-shop-window" aria-hidden="true" /><span>My Restaurant</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
            <NavLink to="/list" className={({ isActive }) => `sidebar-link ${isActive || pathname === "/" ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-grid" aria-hidden="true" /><span>List Food</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
            <NavLink to="/add" className={({ isActive }) => `sidebar-link ${isActive ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-plus-circle" aria-hidden="true" /><span>Add Food</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
            <NavLink to="/orders" className={({ isActive }) => `sidebar-link ${isActive ? "active" : ""}`} onClick={onNavigate}>
              <i className="bi bi-bag" aria-hidden="true" /><span>Orders</span><i className="bi bi-chevron-right nav-chevron" aria-hidden="true" />
            </NavLink>
          </>
        )}
      </nav>
      <div className="sidebar-bottom">
        <div className="sidebar-note">
          <span className="sidebar-note-icon"><i className="bi bi-heart" aria-hidden="true" /></span>
          <h3>A little care.<br />A lot of flavour.</h3>
          <p>{isSuperAdmin ? "Onboard and empower great kitchens." : "Make every meal a reason to come back."}</p>
          <Link to={isSuperAdmin ? "/super-admin/restaurants" : "/add"} onClick={onNavigate}>
            {isSuperAdmin ? "Create a restaurant" : "Create something delicious"} <i className="bi bi-arrow-up-right" aria-hidden="true" />
          </Link>
        </div>
        <div className="sidebar-footer"><span className="mini-brand">m.</span><span>Made for good food.<small>Masalabox Admin</small></span></div>
      </div>
    </aside>
  );
};

export default Sidebar;
