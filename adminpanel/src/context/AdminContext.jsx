import React, { createContext, useState } from "react";

const AdminContext = createContext(null);

const AdminContextProvider = (props) => {
  const [token, setToken] = useState(() => localStorage.getItem("adminToken"));
  const [role, setRole] = useState(() => localStorage.getItem("adminRole") || "RESTAURANT_ADMIN");
  const [restaurantId, setRestaurantId] = useState(() => localStorage.getItem("adminRestaurantId") || "");
  const [restaurantName, setRestaurantName] = useState(() => localStorage.getItem("adminRestaurantName") || "");

  const contextValue = {
    token,
    setToken,
    role,
    setRole,
    restaurantId,
    setRestaurantId,
    restaurantName,
    setRestaurantName,
  };

  return (
    <AdminContext.Provider value={contextValue}>
      {props.children}
    </AdminContext.Provider>
  );
};

export default AdminContextProvider;
