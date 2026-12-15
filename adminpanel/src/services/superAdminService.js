import api from "../api/axiosConfig";

export const getSuperAdminOverview = async () => {
  const response = await api.get("/super-admin/overview");
  return response.data;
};

export const getAllRestaurants = async () => {
  const response = await api.get("/super-admin/restaurants");
  return response.data;
};

export const createRestaurantAccount = async (payload) => {
  const response = await api.post("/super-admin/restaurants", payload);
  return response.data;
};

export const assignRestaurantPartner = async (id, payload) => {
  const response = await api.post(`/super-admin/restaurants/${id}/partner`, payload);
  return response.data;
};

export const updateRestaurantStatus = async (id, status) => {
  const response = await api.patch(`/super-admin/restaurants/${id}/status`, { status });
  return response.data;
};

export const updateRestaurantCommission = async (id, commissionPercent) => {
  const response = await api.patch(`/super-admin/restaurants/${id}/commission`, { commissionPercent });
  return response.data;
};
