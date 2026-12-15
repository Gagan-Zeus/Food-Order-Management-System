import React, { useEffect, useState } from "react";
import { Routes, Route, Navigate, useLocation } from "react-router-dom";
import Orders from "./pages/Orders/Orders";
import AddFood from "./pages/AddFood/AddFood";
import ListFood from "./pages/ListFood/ListFood";
import RestaurantProfile from "./pages/RestaurantProfile/RestaurantProfile";
import SuperAdminDashboard from "./pages/SuperAdmin/SuperAdminDashboard";
import ManageRestaurants from "./pages/SuperAdmin/ManageRestaurants";
import Sidebar from "./components/Sidebar/Sidebar";
import Menubar from "./components/Menubar/Menubar";
import { ToastContainer } from "react-toastify";

import AdminLogin from "./components/Login/AdminLogin";
import "./App.css";

const PrivateRoute = ({ allowedRoles, children }) => {
  const token = localStorage.getItem("adminToken");
  if (!token) {
    return <Navigate to="/admin/login" replace />;
  }
  const role = localStorage.getItem("adminRole") || "RESTAURANT_ADMIN";
  if (allowedRoles && !allowedRoles.includes(role)) {
    const fallback = role === "SUPER_ADMIN" ? "/super-admin/dashboard" : "/list";
    return <Navigate to={fallback} replace />;
  }
  return children;
};

const App = () => {
  const location = useLocation();
  const [sidebarVisible, setSidebarVisible] = useState(() =>
    window.matchMedia("(min-width: 992px)").matches
  );

  const toggleSidebar = () => {
    setSidebarVisible((visible) => !visible);
  };

  const closeMobileSidebar = () => {
    if (window.matchMedia("(max-width: 991px)").matches) {
      setSidebarVisible(false);
    }
  };

  useEffect(() => {
    const onKeyDown = (event) => {
      if (event.key === "Escape") setSidebarVisible(false);
    };
    window.addEventListener("keydown", onKeyDown);
    return () => window.removeEventListener("keydown", onKeyDown);
  }, []);

  const isAuthenticated = !!localStorage.getItem("adminToken");
  const role = localStorage.getItem("adminRole") || "RESTAURANT_ADMIN";
  const defaultHome = role === "SUPER_ADMIN" ? "/super-admin/dashboard" : "/list";

  return (
    <div className={`admin-app ${isAuthenticated ? "" : "admin-app--public"}`} id="wrapper">
      <a className="skip-link" href="#main-content">Skip to content</a>
      {isAuthenticated && <Sidebar sidebarVisible={sidebarVisible} onNavigate={closeMobileSidebar} onClose={() => setSidebarVisible(false)} />}
      {isAuthenticated && sidebarVisible && <button className="sidebar-backdrop" aria-label="Close navigation" onClick={() => setSidebarVisible(false)} />}
      <div id="page-content-wrapper">
        {isAuthenticated && <Menubar toggleSidebar={toggleSidebar} sidebarVisible={sidebarVisible} />}
        <ToastContainer position="top-right" theme="light" ariaLabel="Notifications" />
        <main id="main-content" className={isAuthenticated ? "admin-content" : "admin-public-content"} tabIndex={-1}>
          <div className="route-transition" key={`${location.pathname}${location.search}`}>
            <Routes location={location}>
              {/* -------------------- PUBLIC ADMIN ROUTE (Login only, no self-signup) -------------------- */}
              <Route
                path="/admin/login"
                element={
                  isAuthenticated ? <Navigate to={defaultHome} replace /> : <AdminLogin />
                }
              />
              <Route
                path="/admin/register"
                element={<Navigate to="/admin/login" replace />}
              />

              {/* -------------------- ROLE-BASED ROOT -------------------- */}
              <Route
                path="/"
                element={
                  <PrivateRoute>
                    <Navigate to={defaultHome} replace />
                  </PrivateRoute>
                }
              />

              {/* -------------------- SUPER ADMIN ROUTES -------------------- */}
              <Route
                path="/super-admin/dashboard"
                element={
                  <PrivateRoute allowedRoles={["SUPER_ADMIN"]}>
                    <SuperAdminDashboard />
                  </PrivateRoute>
                }
              />
              <Route
                path="/super-admin/restaurants"
                element={
                  <PrivateRoute allowedRoles={["SUPER_ADMIN"]}>
                    <ManageRestaurants />
                  </PrivateRoute>
                }
              />
              <Route
                path="/super-admin/orders"
                element={
                  <PrivateRoute allowedRoles={["SUPER_ADMIN"]}>
                    <Orders />
                  </PrivateRoute>
                }
              />

              {/* -------------------- RESTAURANT PARTNER ROUTES -------------------- */}
              <Route
                path="/restaurant"
                element={
                  <PrivateRoute allowedRoles={["RESTAURANT_ADMIN", "ADMIN"]}>
                    <RestaurantProfile />
                  </PrivateRoute>
                }
              />
              <Route
                path="/add"
                element={
                  <PrivateRoute allowedRoles={["RESTAURANT_ADMIN", "ADMIN"]}>
                    <AddFood />
                  </PrivateRoute>
                }
              />
              <Route
                path="/edit/:id"
                element={
                  <PrivateRoute allowedRoles={["RESTAURANT_ADMIN", "ADMIN"]}>
                    <AddFood />
                  </PrivateRoute>
                }
              />
              <Route
                path="/list"
                element={
                  <PrivateRoute allowedRoles={["RESTAURANT_ADMIN", "ADMIN"]}>
                    <ListFood />
                  </PrivateRoute>
                }
              />
              <Route
                path="/orders"
                element={
                  <PrivateRoute allowedRoles={["RESTAURANT_ADMIN", "ADMIN"]}>
                    <Orders />
                  </PrivateRoute>
                }
              />

              <Route
                path="*"
                element={
                  <Navigate to={isAuthenticated ? defaultHome : "/admin/login"} replace />
                }
              />
            </Routes>
          </div>
        </main>
      </div>
    </div>
  );
};

export default App;
