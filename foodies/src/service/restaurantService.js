import api from "../api/axiosConfig";

const RESTAURANTS_URL = "/restaurants";

export const fetchRestaurants = async () => {
  const response = await api.get(RESTAURANTS_URL);
  return response.data;
};

export const fetchRestaurantById = async (id) => {
  const response = await api.get(`${RESTAURANTS_URL}/${id}`);
  return response.data;
};

export const fetchRestaurantFoods = async (id) => {
  const response = await api.get(`${RESTAURANTS_URL}/${id}/foods`);
  return response.data;
};
