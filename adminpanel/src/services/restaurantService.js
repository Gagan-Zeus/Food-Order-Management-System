import api from "../api/axiosConfig";

export const getMyRestaurant = async () => {
  const response = await api.get("/restaurant/me");
  return response.data;
};

export const updateMyRestaurant = async (payload) => {
  const response = await api.put("/restaurant/me", payload);
  return response.data;
};
