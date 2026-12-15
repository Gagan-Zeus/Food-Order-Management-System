import React, { useContext, useEffect, useState } from "react";
import { Link, useParams } from "react-router-dom";
import { fetchRestaurantById } from "../../service/restaurantService";
import { StoreContext } from "../../context/StoreContext";
import FoodDisplay from "../../components/FoodDisplay/FoodDisplay";
import ExploreMenu from "../../components/ExploreMenu/ExploreMenu";
import "./RestaurantMenu.css";

const RestaurantMenu = () => {
  const { id } = useParams();
  const { restaurantsById } = useContext(StoreContext);
  const [restaurant, setRestaurant] = useState(restaurantsById?.[id] || null);
  const [category, setCategory] = useState("All");
  const [searchText, setSearchText] = useState("");
  const [loading, setLoading] = useState(!restaurantsById?.[id]);

  useEffect(() => {
    let active = true;
    const load = async () => {
      try {
        const data = await fetchRestaurantById(id);
        if (active) setRestaurant(data);
      } catch {
        // Keep cached restaurant if available
      } finally {
        if (active) setLoading(false);
      }
    };
    void load();
    return () => { active = false; };
  }, [id]);

  if (loading) {
    return (
      <main className="page-shell page-section">
        <p>Loading restaurant menu...</p>
      </main>
    );
  }

  if (!restaurant) {
    return (
      <main className="page-shell page-section">
        <div className="empty-state">
          <h3>Restaurant not found</h3>
          <Link to="/" className="primary-button">Back home</Link>
        </div>
      </main>
    );
  }

  return (
    <main className="restaurant-menu-page page-shell page-section">
      <Link to="/" className="back-link"><i className="bi bi-arrow-left" /> All restaurants</Link>
      <header className="restaurant-hero-card">
        <div>
          <p className="eyebrow">{(restaurant.cuisineTypes || []).join(" · ") || "Partner kitchen"}</p>
          <h1>{restaurant.name}</h1>
          <p className="restaurant-hero-desc">{restaurant.description}</p>
          <div className="restaurant-hero-meta">
            <span className={`restaurant-status-pill ${restaurant.open ? "is-open" : "is-closed"}`}>
              {restaurant.open ? "Open now" : "Currently closed"}
            </span>
            <span><i className="bi bi-clock" /> {restaurant.openTime || "10:00"} – {restaurant.closeTime || "23:00"}</span>
            <span><i className="bi bi-stopwatch" /> ~{restaurant.estimatedPrepMinutes || 25} min prep</span>
            <span><i className="bi bi-truck" /> ₹{Number(restaurant.deliveryFee || 0).toFixed(0)} delivery</span>
            {restaurant.address && <span><i className="bi bi-geo-alt" /> {restaurant.address}, {restaurant.city}</span>}
          </div>
        </div>
      </header>

      <div className="explore-search-wrap" style={{ marginTop: "24px" }}>
        <i className="bi bi-search" />
        <input
          type="search"
          value={searchText}
          onChange={(event) => setSearchText(event.target.value)}
          placeholder={`Search dishes at ${restaurant.name}...`}
          aria-label="Search restaurant menu"
        />
        {searchText && <button type="button" onClick={() => setSearchText("")} aria-label="Clear search"><i className="bi bi-x" /></button>}
      </div>

      <ExploreMenu category={category} setCategory={setCategory} />
      <FoodDisplay category={category} restaurantId={id} searchText={searchText} />
    </main>
  );
};

export default RestaurantMenu;
