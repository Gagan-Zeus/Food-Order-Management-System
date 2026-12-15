import React, { useContext } from "react";
import { Link } from "react-router-dom";
import { StoreContext } from "../../context/StoreContext";
import { isFoodAvailable } from "../../util/foodAvailability";
import "./FoodItem.css";

const FoodItem = ({ name, description, id, imageUrl, price, category, available, restaurantId, restaurantName }) => {
  const { increaseQty, decreaseQty, quantities, restaurantsById } = useContext(StoreContext);
  const quantity = quantities?.[id] ?? 0;
  const restaurant = restaurantId ? restaurantsById?.[restaurantId] : null;
  const resolvedRestaurantName = restaurant?.name || restaurantName;
  const prepMinutes = restaurant?.estimatedPrepMinutes;
  const isRestaurantOpen = restaurant ? restaurant.open !== false : true;
  const isAvailable = isFoodAvailable({ available }) && isRestaurantOpen;

  return (
    <article className="food-card">
      <Link to={`/food/${id}`} className="food-image-link">
        <div className="food-image-wrap">
          <img src={imageUrl} alt={name} className="food-card-image" />
          {!isRestaurantOpen ? (
            <span className="food-unavailable-badge">Kitchen closed</span>
          ) : isAvailable ? (
            <span className="food-favourite" aria-hidden="true"><i className="bi bi-heart" /></span>
          ) : (
            <span className="food-unavailable-badge">Currently unavailable</span>
          )}
        </div>
      </Link>
      <div className="food-card-body">
        <div className="food-card-meta">
          <span>{category || "Chef's special"}</span>
          <span>
            <i className={prepMinutes ? "bi bi-clock" : "bi bi-star-fill"} />{" "}
            {prepMinutes ? `~${prepMinutes} min` : "4.8"}
          </span>
        </div>
        {resolvedRestaurantName && (
          <Link
            to={restaurantId ? `/restaurants/${restaurantId}` : "/explore"}
            className="food-card-restaurant"
          >
            <i className="bi bi-shop" aria-hidden="true" /> {resolvedRestaurantName}
          </Link>
        )}
        <Link to={`/food/${id}`} className="food-card-title">{name}</Link>
        <p className="food-card-description">{description || "A delicious favourite from our kitchen."}</p>
        <div className="food-card-footer">
          <strong>₹{Number(price || 0).toFixed(0)}</strong>
          {!isAvailable ? (
            <button className="add-food-button unavailable-food-button" type="button" disabled>Unavailable</button>
          ) : quantity > 0 ? (
            <div className="quantity-control" aria-label={`Quantity of ${name}`}>
              <button type="button" onClick={() => decreaseQty(id)} aria-label={`Remove one ${name}`}>
                <i className="bi bi-dash" />
              </button>
              <span>{quantity}</span>
              <button type="button" onClick={() => increaseQty(id)} aria-label={`Add one ${name}`}>
                <i className="bi bi-plus" />
              </button>
            </div>
          ) : (
            <button className="add-food-button" type="button" onClick={() => increaseQty(id)}>
              <i className="bi bi-plus" /> Add
            </button>
          )}
        </div>
      </div>
    </article>
  );
};

export default FoodItem;
