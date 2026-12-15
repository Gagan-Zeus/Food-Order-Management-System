import api from "../api/axiosConfig";

const FOODS_ENDPOINT = "/foods";

export const addFood = async (foodData, image) => {
  const formData = new FormData();
  formData.append("food", JSON.stringify(foodData));
  formData.append("file", image);

  try {
    // Let Axios set the multipart boundary automatically.
    const response = await api.post(FOODS_ENDPOINT, formData);
    return response.data;
  } catch (error) {
    console.error("Error adding food:", error);
    throw error;
  }
};

export const getFood = async (foodId) => {
  const response = await api.get(`${FOODS_ENDPOINT}/${foodId}`);
  return response.data;
};

export const updateFood = async (foodId, foodData, image) => {
  const formData = new FormData();
  formData.append("food", JSON.stringify(foodData));
  if (image) formData.append("file", image);

  const response = await api.put(`${FOODS_ENDPOINT}/${foodId}`, formData);
  return response.data;
};

export const updateFoodAvailability = async (foodId, available) => {
  const response = await api.patch(`${FOODS_ENDPOINT}/${foodId}/availability`, { available });
  return response.data;
};

export const getFoodList = async (restaurantId) => {
  try {
    const role = localStorage.getItem("adminRole");
    if (role !== "SUPER_ADMIN") {
      const response = await api.get("/restaurant/me/foods");
      return response.data;
    }
    const url = restaurantId ? `${FOODS_ENDPOINT}?restaurantId=${encodeURIComponent(restaurantId)}` : FOODS_ENDPOINT;
    const response = await api.get(url);
    return response.data;
  } catch (error) {
    console.error("Error fetching food list:", error);
    throw error;
  }
};

export const deleteFood = async (foodId) => {
  try {
    const response = await api.delete(`${FOODS_ENDPOINT}/${foodId}`);
    return response.status === 204 || response.status === 200;
  } catch (error) {
    console.error("Error deleting food item:", error);
    throw error;
  }
};
