import api from "../api/axiosConfig";

export const adminLogin = async (data) => {
  try {
    const response = await api.post("/admin/auth/login", data);
    const token = response.data?.token;

    if (!token || typeof token !== "string") {
      throw new Error("Admin login response did not include a token");
    }

    localStorage.removeItem("adminToken");
    localStorage.removeItem("adminEmail");
    localStorage.removeItem("adminUserEmail");
    localStorage.removeItem("adminRole");
    localStorage.removeItem("adminRestaurantId");
    localStorage.removeItem("adminRestaurantName");

    localStorage.setItem("adminToken", token);
    localStorage.setItem("adminEmail", response.data.email || data.email);
    localStorage.setItem("adminRole", response.data.role || "RESTAURANT_ADMIN");
    if (response.data.restaurantId) {
      localStorage.setItem("adminRestaurantId", response.data.restaurantId);
    }
    if (response.data.restaurantName) {
      localStorage.setItem("adminRestaurantName", response.data.restaurantName);
    }

    return response;
  } catch (error) {
    console.error("Error logging in admin:", error);
    throw error;
  }
};

export const logoutAdmin = () => {
  localStorage.removeItem("adminToken");
  localStorage.removeItem("adminEmail");
  localStorage.removeItem("adminUserEmail");
  localStorage.removeItem("adminRole");
  localStorage.removeItem("adminRestaurantId");
  localStorage.removeItem("adminRestaurantName");

  window.location.href = "/admin/login";
};
