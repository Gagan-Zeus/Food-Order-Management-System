import React, { useContext, useState } from "react";
import { Link } from "react-router-dom";
import FoodDisplay from "../../components/FoodDisplay/FoodDisplay";
import ExploreMenu from "../../components/ExploreMenu/ExploreMenu";
import { StoreContext } from "../../context/StoreContext";
import "./ExploreFood.css";

const ExploreFood = () => {
  const { restaurants } = useContext(StoreContext);
  const [category, setCategory] = useState("All");
  const [restaurantId, setRestaurantId] = useState("All");
  const [searchText, setSearchText] = useState("");

  return (
    <main className="explore-page page-shell page-section">
      <div className="explore-heading">
        <div>
          <p className="eyebrow">The full menu</p>
          <h1 className="section-heading">Something for every craving.</h1>
          <p className="section-copy">Browse across partner restaurants, mix dishes in one cart, and let us handle the rest.</p>
        </div>
        <Link to="/" className="secondary-button"><i className="bi bi-arrow-left" /> Back home</Link>
      </div>
      <div className="explore-controls">
        <div className="explore-search-wrap">
          <i className="bi bi-search" />
          <input
            type="search"
            value={searchText}
            onChange={(event) => setSearchText(event.target.value)}
            placeholder="Search by dish, restaurant or flavour..."
            aria-label="Search dishes"
          />
          {searchText && <button type="button" onClick={() => setSearchText("")} aria-label="Clear search"><i className="bi bi-x" /></button>}
        </div>
        {restaurants.length > 0 && (
          <div className="explore-restaurant-filter">
            <i className="bi bi-shop" aria-hidden="true" />
            <select
              value={restaurantId}
              onChange={(event) => setRestaurantId(event.target.value)}
              aria-label="Filter by restaurant"
            >
              <option value="All">All restaurants</option>
              {restaurants.map((rest) => (
                <option key={rest.id} value={rest.id}>{rest.name}</option>
              ))}
            </select>
          </div>
        )}
      </div>
      <ExploreMenu category={category} setCategory={setCategory} />
      <div className="explore-results-heading">
        <h2>{searchText ? `Results for “${searchText}”` : category === "All" ? "All dishes" : category}</h2>
        <span>Freshly prepared today</span>
      </div>
      <FoodDisplay category={category} restaurantId={restaurantId} searchText={searchText} />
    </main>
  );
};

export default ExploreFood;
