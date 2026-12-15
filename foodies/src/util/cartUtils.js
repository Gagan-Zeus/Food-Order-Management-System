export const getCartItemCount = (cartItems = [], quantities = {}) =>
  cartItems.reduce((count, food) => {
    const quantity = Number(quantities[food.id]) || 0;
    return count + (quantity > 0 ? quantity : 0);
  }, 0);

const round2 = (value) => Math.round(value * 100) / 100;

export const groupCartByRestaurant = (cartItems = [], quantities = {}, restaurantsById = {}) => {
  const groupsMap = new Map();

  for (const food of cartItems) {
    const qty = Number(quantities[food.id]) || 0;
    if (qty <= 0) continue;

    const restId = food.restaurantId || "default";
    const restaurant = restaurantsById[restId];
    const restName = restaurant?.name || food.restaurantName || "MasalaBox Kitchen";
    const deliveryFee = restaurant?.deliveryFee != null ? Number(restaurant.deliveryFee) : 10;

    if (!groupsMap.has(restId)) {
      groupsMap.set(restId, {
        restaurantId: restId,
        restaurantName: restName,
        deliveryFee,
        isOpen: restaurant ? restaurant.open !== false : true,
        items: [],
        subtotal: 0,
      });
    }

    const group = groupsMap.get(restId);
    group.items.push(food);
    group.subtotal = round2(group.subtotal + Number(food.price || 0) * qty);
  }

  const groups = Array.from(groupsMap.values()).map((group) => {
    const tax = round2(group.subtotal * 0.1);
    const shipping = group.subtotal > 0 ? round2(group.deliveryFee) : 0;
    const total = round2(group.subtotal + tax + shipping);
    return { ...group, tax, shipping, total };
  });

  const subtotal = round2(groups.reduce((acc, g) => acc + g.subtotal, 0));
  const shipping = round2(groups.reduce((acc, g) => acc + g.shipping, 0));
  const tax = round2(groups.reduce((acc, g) => acc + g.tax, 0));
  const total = round2(groups.reduce((acc, g) => acc + g.total, 0));

  return { groups, subtotal, shipping, tax, total };
};

export const calculateCartTotals = (cartItems = [], quantities = {}, restaurantsById = null) => {
  if (restaurantsById) {
    const { subtotal, shipping, tax, total } = groupCartByRestaurant(cartItems, quantities, restaurantsById);
    return { subtotal, shipping, tax, total };
  }
  const subtotal = cartItems.reduce(
    (acc, food) => acc + food.price * (quantities[food.id] || 0),
    0
  );
  const shipping = subtotal === 0 ? 0.0 : 10;
  const tax = subtotal * 0.1;
  const total = subtotal + shipping + tax;

  return { subtotal, shipping, tax, total };
};

export const resolveFoodItem = (item, foodList = []) => {
  if (!item || !foodList || foodList.length === 0) return null;
  const targetId = item.foodId || item.id;
  if (targetId) {
    const byId = foodList.find((f) => f.id === targetId);
    if (byId) return byId;
  }

  const rawName = (item.name || "").trim().toLowerCase();
  if (!rawName) return null;

  const byExactName = foodList.find((f) => f.name.trim().toLowerCase() === rawName);
  if (byExactName) return byExactName;

  const bySubstring = foodList.find((f) => {
    const fn = f.name.trim().toLowerCase();
    return fn.includes(rawName) || rawName.includes(fn);
  });
  if (bySubstring) return bySubstring;

  const tokens = rawName.split(/\s+/).filter((t) => t.length > 2);
  if (tokens.length > 0) {
    const byTokens = foodList.find((f) => {
      const fn = f.name.trim().toLowerCase();
      return tokens.every((t) => fn.includes(t));
    });
    if (byTokens) return byTokens;
  }

  return null;
};
