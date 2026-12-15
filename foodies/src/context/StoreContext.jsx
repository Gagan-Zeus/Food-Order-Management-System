/* eslint-disable react-refresh/only-export-components */
import { createContext } from "react";
import { useState, useEffect, useMemo } from "react";
import { fetchFoodList } from "../service/FoodService";
import { fetchRestaurants } from "../service/restaurantService";
import {
  addToCart,
  getCartData,
  removeQtyFromCart,
  deleteFromCart,
} from "../service/cartService";
import { fallbackFoods } from "../assets/assets";
import { isFoodAvailable } from "../util/foodAvailability";

export const StoreContext = createContext(null);

export const StoreContextProvider = (props) => {
  const [user, setUser] = useState(null);
  const [foodList, setFoodList] = useState(fallbackFoods);
  const [restaurants, setRestaurants] = useState([]);
  const [quantities, setQuantities] = useState({});
  const [token, setToken] = useState("");

  const restaurantsById = useMemo(() => {
    const map = {};
    for (const r of restaurants) {
      map[r.id] = r;
    }
    return map;
  }, [restaurants]);

  const increaseQty = async (foodId, amount = 1) => {
    const food = foodList.find((item) => String(item.id) === String(foodId));
    if (food && !isFoodAvailable(food)) return;
    if (food?.restaurantId && restaurantsById[food.restaurantId]?.open === false) return;
    const qty = Number(amount) || 1;
    setQuantities((prev) => ({ ...prev, [foodId]: (prev[foodId] || 0) + qty }));
    if (token) {
      try {
        await addToCart(foodId, qty);
      } catch (error) {
        setQuantities((prev) => {
          const next = { ...prev };
          const restoredQuantity = (next[foodId] || 0) - qty;
          if (restoredQuantity > 0) next[foodId] = restoredQuantity;
          else delete next[foodId];
          return next;
        });
        throw error;
      }
    }
  };

  const addItemsToCart = async (items) => {
    if (!items || items.length === 0) return;
    setQuantities((prev) => {
      const next = { ...prev };
      items.forEach(({ foodId, quantity }) => {
        next[foodId] = (next[foodId] || 0) + (Number(quantity) || 1);
      });
      return next;
    });

    if (token) {
      try {
        for (const item of items) {
          await addToCart(item.foodId, Number(item.quantity) || 1);
        }
      } catch (error) {
        setQuantities((prev) => {
          const next = { ...prev };
          items.forEach(({ foodId, quantity }) => {
            const restoredQuantity = (next[foodId] || 0) - (Number(quantity) || 1);
            if (restoredQuantity > 0) next[foodId] = restoredQuantity;
            else delete next[foodId];
          });
          return next;
        });
        throw error;
      }
    }
  };

  const decreaseQty = async (foodId) => {
    if (quantities[foodId] > 0) {
      setQuantities((prev) => ({
        ...prev,
        [foodId]: prev[foodId] - 1,
      }));
      if (token) {
        await removeQtyFromCart(foodId);
      }
    }
  };

  const removeFromCart = async (foodId) => {
    setQuantities((prevQuantities) => {
      const updatedQuantities = { ...prevQuantities };
      delete updatedQuantities[foodId];
      return updatedQuantities;
    });

    if (token) {
      await deleteFromCart(foodId);
    }
  };

  const loadCartData = async () => {
    try {
      const items = await getCartData();
      setQuantities(items || {});
    } catch (error) {
      console.error("Failed to load cart:", error);
    }
  };

  const clearCart = () => {
    setQuantities({});
  };

  const contextValue = {
    foodList,
    restaurants,
    restaurantsById,
    increaseQty,
    addItemsToCart,
    decreaseQty,
    quantities,
    removeFromCart,
    token,
    setToken,
    setQuantities,
    loadCartData,
    clearCart,
    user,
    setUser,
  };

  useEffect(() => {
    async function loadData() {
      try {
        const [foodsData, restaurantsData] = await Promise.all([
          fetchFoodList(),
          fetchRestaurants().catch(() => []),
        ]);
        setFoodList(foodsData?.length ? foodsData : fallbackFoods);
        setRestaurants(Array.isArray(restaurantsData) ? restaurantsData : []);
      } catch {
        // Keep the storefront browsable if the API is temporarily offline.
        setFoodList(fallbackFoods);
      }

      const savedToken = localStorage.getItem("token");
      const savedUser = localStorage.getItem("user");

      if (savedToken) {
        setToken(savedToken);

        try {
          const items = await getCartData();
          setQuantities(items || {});
        } catch (err) {
          console.error("Initial cart load failed", err);
          if (err.response?.status === 401 || err.response?.status === 403) {
            setToken("");
            localStorage.removeItem("token");
            localStorage.removeItem("user");
          }
        }
      }

      if (savedUser) {
        try {
          setUser(JSON.parse(savedUser));
        } catch (e) {
          console.error("Error parsing saved user", e);
        }
      }
    }
    loadData();

    const refreshCatalog = async () => {
      try {
        const [foodsData, restaurantsData] = await Promise.all([
          fetchFoodList(),
          fetchRestaurants().catch(() => []),
        ]);
        if (foodsData?.length) setFoodList(foodsData);
        if (Array.isArray(restaurantsData) && restaurantsData.length) setRestaurants(restaurantsData);
      } catch {
        // Ignore transient background refresh errors
      }
    };
    window.addEventListener("focus", refreshCatalog);
    return () => window.removeEventListener("focus", refreshCatalog);
  }, []);

  return (
    <StoreContext.Provider value={contextValue}>
      {props.children}
    </StoreContext.Provider>
  );
};
