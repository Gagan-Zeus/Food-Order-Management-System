import React, { useContext, useState } from "react";
import { Link } from "react-router-dom";
import Header from "../../components/Header/Header";
import ExploreMenu from "../../components/ExploreMenu/ExploreMenu";
import FoodDisplay from "../../components/FoodDisplay/FoodDisplay";
import { StoreContext } from "../../context/StoreContext";
import { calculateCartTotals, getCartItemCount, groupCartByRestaurant } from "../../util/cartUtils";
import { isFoodAvailable } from "../../util/foodAvailability";
import "./Home.css";

const Home = () => {
  const [category, setCategory] = useState("All");
  const [selectedRestaurant, setSelectedRestaurant] = useState("All");
  const { foodList, restaurants, restaurantsById, quantities, increaseQty, decreaseQty } =
    useContext(StoreContext);

  const cartItems = (foodList || []).filter((food) => quantities?.[food.id] > 0);
  const itemCount = getCartItemCount(cartItems, quantities);
  const { subtotal, shipping, tax, total } = calculateCartTotals(
    cartItems,
    quantities || {},
    restaurantsById
  );
  const { groups: restaurantGroups } = groupCartByRestaurant(
    cartItems,
    quantities || {},
    restaurantsById
  );

  return (
    <main className="home-page">
      <Header />
      <div className="home-layout page-shell">
        <section className="menu-column">
          {restaurants.length > 0 && (
            <div className="restaurants-showcase">
              <div className="menu-heading-row">
                <div>
                  <p className="eyebrow">Partner kitchens</p>
                  <h2 className="section-heading">Restaurants on MasalaBox</h2>
                </div>
                <button
                  type="button"
                  className="muted-link restaurant-reset-btn"
                  onClick={() => setSelectedRestaurant("All")}
                >
                  {selectedRestaurant === "All" ? `${restaurants.length} kitchens` : "Show all kitchens"}
                </button>
              </div>
              <div className="restaurant-card-grid">
                {restaurants.map((rest) => {
                  const active = selectedRestaurant === rest.id;
                  return (
                    <article
                      key={rest.id}
                      className={`restaurant-card ${active ? "is-selected" : ""}`}
                    >
                      <div className="restaurant-card-top">
                        <span className={`restaurant-status-pill ${rest.open ? "is-open" : "is-closed"}`}>
                          {rest.open ? "Open now" : "Closed"}
                        </span>
                        <span className="restaurant-prep">
                          <i className="bi bi-clock" aria-hidden="true" /> {rest.estimatedPrepMinutes || 25} min
                        </span>
                      </div>
                      <h3>{rest.name}</h3>
                      <p className="restaurant-cuisines">
                        {(rest.cuisineTypes || []).join(" · ") || "Multi-Cuisine"}
                      </p>
                      <p className="restaurant-desc">
                        {rest.description || "Freshly prepared dishes delivered hot."}
                      </p>
                      <div className="restaurant-card-footer">
                        <span>
                          <i className="bi bi-truck" aria-hidden="true" /> ₹{Number(rest.deliveryFee || 0).toFixed(0)} delivery
                        </span>
                        <div className="restaurant-card-actions">
                          <button
                            type="button"
                            className="restaurant-filter-btn"
                            onClick={() => setSelectedRestaurant(active ? "All" : rest.id)}
                          >
                            {active ? "Filtering" : "Filter"}
                          </button>
                          <Link to={`/restaurants/${rest.id}`} className="restaurant-visit-link">
                            Menu <i className="bi bi-arrow-up-right" aria-hidden="true" />
                          </Link>
                        </div>
                      </div>
                    </article>
                  );
                })}
              </div>
            </div>
          )}

          <ExploreMenu category={category} setCategory={setCategory} />
          <div className="menu-heading-row">
            <div>
              <p className="eyebrow">
                {selectedRestaurant !== "All" && restaurantsById[selectedRestaurant]
                  ? restaurantsById[selectedRestaurant].name
                  : category === "All"
                  ? "Full menu"
                  : "Category"}
              </p>
              <h2 className="section-heading">
                {category === "All" ? "All dishes" : `${category} dishes`}
              </h2>
            </div>
            <Link to="/explore" className="muted-link">Browse menu <i className="bi bi-arrow-up-right" /></Link>
          </div>
          <FoodDisplay category={category} restaurantId={selectedRestaurant} searchText="" />
        </section>

        <aside className="home-order-panel">
          <div className="order-panel-heading">
            <div>
              <p className="eyebrow">Your selection</p>
              <h2>My order <span>{itemCount} {itemCount === 1 ? "item" : "items"}</span></h2>
            </div>
            <Link to="/cart" aria-label="Edit cart"><i className="bi bi-three-dots" /></Link>
          </div>
          {restaurantGroups.length > 1 && (
            <p className="split-cart-banner">
              <i className="bi bi-diagram-3" aria-hidden="true" /> Split across {restaurantGroups.length} kitchens
            </p>
          )}
          {cartItems.length === 0 ? (
            <div className="home-order-empty">
              <span><i className="bi bi-bag-heart" /></span>
              <h3>Your order starts here</h3>
              <p>Add a dish from any restaurant and it will show up here.</p>
            </div>
          ) : (
            <div className="home-order-items">
              {cartItems.map((food) => (
                <div className="home-order-item" key={food.id}>
                  <img src={food.imageUrl} alt="" />
                  <div className="home-order-item-info">
                    <strong>{food.name}</strong>
                    {food.restaurantName && <small className="mini-restaurant-tag">{food.restaurantName}</small>}
                    <span>₹{Number(food.price).toFixed(0)}</span>
                    <div className="mini-quantity">
                      <button type="button" onClick={() => decreaseQty(food.id)} aria-label="Decrease quantity"><i className="bi bi-dash" /></button>
                      <b>{quantities[food.id]}</b>
                      <button type="button" disabled={!isFoodAvailable(food)} onClick={() => increaseQty(food.id)} aria-label={`Increase quantity of ${food.name}`}><i className="bi bi-plus" /></button>
                    </div>
                  </div>
                </div>
              ))}
            </div>
          )}
          <div className="order-panel-summary">
            <div><span>Subtotal</span><b>₹{subtotal.toFixed(2)}</b></div>
            <div><span>Delivery</span><b>{shipping ? `₹${shipping.toFixed(2)}` : "Free"}</b></div>
            <div><span>Tax</span><b>₹{tax.toFixed(2)}</b></div>
            <div className="order-total"><span>Total</span><strong>₹{total.toFixed(2)}</strong></div>
          </div>
          <Link to="/cart" className={`primary-button order-panel-button ${cartItems.length === 0 ? "disabled" : ""}`}>
            Review order <i className="bi bi-arrow-right" />
          </Link>
          <p className="order-note"><i className="bi bi-shield-check" /> Secure checkout with Razorpay</p>
        </aside>
      </div>
    </main>
  );
};

export default Home;
