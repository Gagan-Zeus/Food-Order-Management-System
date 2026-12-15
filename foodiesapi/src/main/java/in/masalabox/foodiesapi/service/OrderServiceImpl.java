package in.masalabox.foodiesapi.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import in.masalabox.foodiesapi.entity.AdminUser;
import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.entity.UserEntity;
import in.masalabox.foodiesapi.repository.AdminUserRepository;
import in.masalabox.foodiesapi.repository.CartRepository;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import in.masalabox.foodiesapi.repository.UserRepository;
import in.masalabox.foodiesapi.io.OrderItem;
import in.masalabox.foodiesapi.entity.OrderEntity;
import in.masalabox.foodiesapi.io.OrderRequest;
import in.masalabox.foodiesapi.io.OrderResponse;
import in.masalabox.foodiesapi.io.PaymentOrderResponse;
import in.masalabox.foodiesapi.io.PaymentVerificationRequest;
import in.masalabox.foodiesapi.io.PaymentStatusRequest;
import in.masalabox.foodiesapi.repository.OrderRepository;
import lombok.RequiredArgsConstructor;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.util.HexFormat;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService {

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final userService userService;
    private final FoodRepository foodRepository;
    private final DriverSimulatorService deliverySimulationService;
    private final ObjectMapper objectMapper;

    @Autowired(required = false)
    private RestaurantRepository restaurantRepository;

    @Autowired(required = false)
    private AdminUserRepository adminUserRepository;

    @Autowired(required = false)
    private AuthenticationFacade authenticationFacade;

    @Autowired(required = false)
    private UserRepository userRepository;

    private static final String RAZORPAY_ORDERS_URL = "https://api.razorpay.com/v1/orders";
    private static final HttpClient RAZORPAY_HTTP_CLIENT = HttpClient.newHttpClient();

    @Value("${razorpay.key.id}")
    private String razorpayKeyId;

    @Value("${razorpay.key.secret}")
    private String razorpayKeySecret;

    private double round2(double value) {
        return Math.round(value * 100.0) / 100.0;
    }

    private double recalculateGroupSubtotal(List<OrderItem> orderedItems) {
        double totalAmount = 0.0;
        for (OrderItem item : orderedItems) {
            FoodEntity foodItem = foodRepository.findById(item.getFoodId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.BAD_REQUEST, "Food item not found: " + item.getFoodId()));
            if (!foodItem.isAvailable()) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT, foodItem.getName() + " is currently unavailable");
            }

            item.setPrice(foodItem.getPrice());
            item.setRestaurantId(foodItem.getRestaurantId());
            item.setRestaurantName(foodItem.getRestaurantName());
            if (item.getName() == null || item.getName().isBlank()) {
                item.setName(foodItem.getName());
            }
            if (item.getCategory() == null || item.getCategory().isBlank()) {
                item.setCategory(foodItem.getCategory());
            }
            if (item.getImageUrl() == null || item.getImageUrl().isBlank()) {
                item.setImageUrl(foodItem.getImageUrl());
            }
            totalAmount += foodItem.getPrice() * item.getQuantity();
        }
        return round2(totalAmount);
    }

    private OrderResponse convertOrderEntityToResponse(OrderEntity order) {
        String accountEmail = order.getAccountEmail();
        if ((accountEmail == null || accountEmail.isBlank())
                && order.getUserId() != null && userRepository != null) {
            accountEmail = userRepository.findById(order.getUserId())
                    .map(UserEntity::getEmail)
                    .orElse(null);
        }
        return OrderResponse.builder()
                .id(order.getId())
                .userId(order.getUserId())
                .checkoutGroupId(order.getCheckoutGroupId())
                .restaurantId(order.getRestaurantId())
                .restaurantName(order.getRestaurantName())
                .userAddress(order.getUserAddress())
                .subtotal(order.getSubtotal())
                .taxAmount(order.getTaxAmount())
                .deliveryFee(order.getDeliveryFee())
                .amount(order.getAmount())
                .platformCommission(order.getPlatformCommission())
                .restaurantPayout(order.getRestaurantPayout())
                .paymentStatus(order.getPaymentStatus())
                .orderStatus(order.getOrderStatus())
                .email(order.getEmail())
                .accountEmail(accountEmail != null ? accountEmail : order.getEmail())
                .phoneNumber(order.getPhoneNumber())
                .orderedItems(order.getOrderedItems())
                .createdAt(order.getCreatedAt())
                .build();
    }

    @Override
    public List<OrderResponse> getUserOrders() {
        String loggedInUserId = userService.findByUserId();
        List<OrderEntity> list = orderRepository.findByUserId(loggedInUserId);
        return list.stream()
                .filter(order -> !"pending".equalsIgnoreCase(order.getPaymentStatus())
                        && !"Pending Payment".equalsIgnoreCase(order.getOrderStatus()))
                .map(this::convertOrderEntityToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public OrderResponse getOrderById(String orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        AdminUser admin = resolveCurrentAdmin();
        if (admin != null) {
            if (!"SUPER_ADMIN".equalsIgnoreCase(admin.getRole())
                    && admin.getRestaurantId() != null
                    && !admin.getRestaurantId().equals(order.getRestaurantId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot view another restaurant's order");
            }
            return convertOrderEntityToResponse(order);
        }
        String loggedInUserId = userService.findByUserId();
        if (!loggedInUserId.equals(order.getUserId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot access this order");
        }
        return convertOrderEntityToResponse(order);
    }

    @Override
    public void removeOrder(String orderId) {
        OrderEntity order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        AdminUser admin = resolveCurrentAdmin();
        if (admin != null) {
            if (!"SUPER_ADMIN".equalsIgnoreCase(admin.getRole())
                    && !admin.getRestaurantId().equals(order.getRestaurantId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete another restaurant's order");
            }
        } else {
            String loggedInUserId = userService.findByUserId();
            if (!loggedInUserId.equals(order.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot delete this order");
            }
        }
        orderRepository.deleteById(orderId);
    }

    @Override
    public List<OrderResponse> getOrdersOfAllUsers() {
        return getOrdersOfAllUsers(null);
    }

    @Override
    public List<OrderResponse> getOrdersOfAllUsers(String restaurantIdFilter) {
        AdminUser admin = resolveCurrentAdmin();
        List<OrderEntity> list;
        if (admin != null && !"SUPER_ADMIN".equalsIgnoreCase(admin.getRole())) {
            if (admin.getRestaurantId() == null || admin.getRestaurantId().isBlank()) {
                return List.of();
            }
            list = orderRepository.findByRestaurantId(admin.getRestaurantId());
        } else if (restaurantIdFilter != null && !restaurantIdFilter.isBlank()) {
            list = orderRepository.findByRestaurantId(restaurantIdFilter);
        } else {
            list = orderRepository.findAll();
        }
        return list.stream()
                .sorted(Comparator
                        .comparing(OrderEntity::getCreatedAt, Comparator.nullsLast(Comparator.reverseOrder()))
                        .thenComparing(OrderEntity::getId, Comparator.nullsLast(Comparator.reverseOrder())))
                .map(this::convertOrderEntityToResponse)
                .collect(Collectors.toList());
    }

    @Override
    public void updateOrderStatus(String orderId, String status) {
        if (status == null || status.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order status is required");
        }
        OrderEntity entity = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));

        AdminUser admin = resolveCurrentAdmin();
        if (admin != null && !"SUPER_ADMIN".equalsIgnoreCase(admin.getRole())
                && !admin.getRestaurantId().equals(entity.getRestaurantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update another restaurant's order");
        }

        entity.setOrderStatus(status);
        orderRepository.save(entity);

        if ("Out for Delivery".equalsIgnoreCase(status)) {
            deliverySimulationService.startDeliverySimulation(orderId);
        }
    }

    @Override
    public PaymentOrderResponse createPaymentOrder(OrderRequest request) {
        String loggedInUserId = userService.findByUserId();

        if (request == null || request.getOrderedItems() == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart items are required");
        }

        List<OrderItem> validOrderItems = request.getOrderedItems().stream()
                .filter(item -> item.getQuantity() > 0)
                .collect(Collectors.toList());

        if (validOrderItems.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Cart cannot be empty");
        }

        // Validate every item against DB and populate server-authoritative restaurantId & price
        recalculateGroupSubtotal(validOrderItems);

        String accountEmail = null;
        if (userRepository != null) {
            accountEmail = userRepository.findById(loggedInUserId)
                    .map(UserEntity::getEmail)
                    .orElse(null);
        }
        String authoritativeEmail = !isBlank(accountEmail) ? accountEmail : request.getEmail();

        // Group items by restaurantId for split checkout
        Map<String, List<OrderItem>> itemsByRestaurant = new LinkedHashMap<>();
        for (OrderItem item : validOrderItems) {
            String key = !isBlank(item.getRestaurantId()) ? item.getRestaurantId() : "__default__";
            itemsByRestaurant.computeIfAbsent(key, ignored -> new ArrayList<>()).add(item);
        }

        String checkoutGroupId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        List<OrderEntity> childOrders = new ArrayList<>();

        for (Map.Entry<String, List<OrderItem>> entry : itemsByRestaurant.entrySet()) {
            String restaurantKey = entry.getKey();
            List<OrderItem> groupItems = entry.getValue();

            RestaurantEntity restaurant = null;
            if (!"__default__".equals(restaurantKey) && restaurantRepository != null) {
                restaurant = restaurantRepository.findById(restaurantKey)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND, "Restaurant not found: " + restaurantKey));
                if (!"ACTIVE".equalsIgnoreCase(restaurant.getStatus())) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, restaurant.getName() + " is currently unavailable");
                }
                if (!restaurant.isOpen()) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT, restaurant.getName() + " is currently closed");
                }
            }

            double subtotal = groupItems.stream()
                    .mapToDouble(i -> i.getPrice() * i.getQuantity())
                    .sum();
            subtotal = round2(subtotal);
            double taxAmount = round2(subtotal * 0.10);
            double deliveryFee = restaurant != null ? round2(restaurant.getDeliveryFee()) : (subtotal > 0 ? 10.00 : 0.00);
            double totalAmount = round2(subtotal + taxAmount + deliveryFee);
            double commissionPercent = restaurant != null ? restaurant.getCommissionPercent() : 0.0;
            double commission = round2(totalAmount * (commissionPercent / 100.0));
            double payout = round2(totalAmount - commission);

            String restaurantId = restaurant != null ? restaurant.getId()
                    : ("__default__".equals(restaurantKey) ? null : restaurantKey);
            String restaurantName = restaurant != null ? restaurant.getName()
                    : groupItems.get(0).getRestaurantName();

            OrderEntity child = OrderEntity.builder()
                    .userId(loggedInUserId)
                    .checkoutGroupId(checkoutGroupId)
                    .restaurantId(restaurantId)
                    .restaurantName(restaurantName)
                    .userAddress(request.getUserAddress())
                    .phoneNumber(request.getPhoneNumber())
                    .email(authoritativeEmail)
                    .accountEmail(authoritativeEmail)
                    .orderedItems(groupItems)
                    .subtotal(subtotal)
                    .taxAmount(taxAmount)
                    .deliveryFee(deliveryFee)
                    .amount(totalAmount)
                    .platformCommission(commission)
                    .restaurantPayout(payout)
                    .orderStatus("Pending Payment")
                    .paymentStatus("pending")
                    .createdAt(now)
                    .build();
            childOrders.add(orderRepository.save(child));
        }

        double grandTotal = childOrders.stream().mapToDouble(OrderEntity::getAmount).sum();
        long amountInPaise = Math.round(grandTotal * 100);

        try {
            String razorpayOrderId = createRazorpayOrder(checkoutGroupId, amountInPaise);
            List<String> orderIds = new ArrayList<>();
            for (OrderEntity child : childOrders) {
                child.setRazorpayOrderId(razorpayOrderId);
                orderRepository.save(child);
                orderIds.add(child.getId());
            }

            return new PaymentOrderResponse(
                    razorpayKeyId,
                    razorpayOrderId,
                    amountInPaise,
                    "INR",
                    checkoutGroupId,
                    checkoutGroupId,
                    orderIds
            );
        } catch (RuntimeException exception) {
            for (OrderEntity child : childOrders) {
                child.setPaymentStatus("failed");
                child.setOrderStatus("Payment Failed");
                orderRepository.save(child);
            }
            throw exception;
        }
    }

    @Override
    public void confirmOrderPayment(PaymentVerificationRequest request) {
        if (request == null || isBlank(request.getOrderId())
                || isBlank(request.getRazorpayOrderId())
                || isBlank(request.getRazorpayPaymentId())
                || isBlank(request.getRazorpaySignature())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment verification details are required");
        }

        String loggedInUserId = userService.findByUserId();
        List<OrderEntity> orders = resolveOrdersForPayment(request.getOrderId(), request.getRazorpayOrderId());

        for (OrderEntity order : orders) {
            if (!loggedInUserId.equals(order.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot confirm this order");
            }
            if (!request.getRazorpayOrderId().equals(order.getRazorpayOrderId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment order does not match");
            }
        }

        if (!isValidRazorpaySignature(
                request.getRazorpayOrderId(),
                request.getRazorpayPaymentId(),
                request.getRazorpaySignature())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid payment signature");
        }

        for (OrderEntity order : orders) {
            if (!"succeeded".equals(order.getPaymentStatus())) {
                order.setRazorpayPaymentId(request.getRazorpayPaymentId());
                order.setPaymentStatus("succeeded");
                order.setOrderStatus("Paid");
                orderRepository.save(order);
            }
        }

        cartRepository.deleteByUserId(loggedInUserId);
    }

    @Override
    public void updatePaymentStatus(PaymentStatusRequest request) {
        if (request == null || isBlank(request.getOrderId()) || isBlank(request.getRazorpayOrderId())
                || isBlank(request.getStatus())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment status details are required");
        }

        String requestedStatus = request.getStatus().trim().toLowerCase();
        if (!"cancelled".equals(requestedStatus) && !"failed".equals(requestedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported payment status");
        }

        String loggedInUserId = userService.findByUserId();
        List<OrderEntity> orders = resolveOrdersForPayment(request.getOrderId(), request.getRazorpayOrderId());

        for (OrderEntity order : orders) {
            if (!loggedInUserId.equals(order.getUserId())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot update this order");
            }
            if (!request.getRazorpayOrderId().equals(order.getRazorpayOrderId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Payment order does not match");
            }
        }

        for (OrderEntity order : orders) {
            String currentStatus = order.getPaymentStatus() == null
                    ? ""
                    : order.getPaymentStatus().trim().toLowerCase();
            if ("succeeded".equals(currentStatus) || "failed".equals(currentStatus)
                    || "cancelled".equals(currentStatus)) {
                continue;
            }
            order.setPaymentStatus(requestedStatus);
            order.setOrderStatus("failed".equals(requestedStatus) ? "Payment Failed" : "Payment Cancelled");
            orderRepository.save(order);
        }
    }

    private List<OrderEntity> resolveOrdersForPayment(String orderIdOrGroupId, String razorpayOrderId) {
        List<OrderEntity> byRazorpay = orderRepository.findByRazorpayOrderId(razorpayOrderId);
        if (byRazorpay != null && !byRazorpay.isEmpty()) {
            return byRazorpay;
        }
        List<OrderEntity> byGroup = orderRepository.findByCheckoutGroupId(orderIdOrGroupId);
        if (byGroup != null && !byGroup.isEmpty()) {
            return byGroup;
        }
        OrderEntity single = orderRepository.findById(orderIdOrGroupId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        return List.of(single);
    }

    private AdminUser resolveCurrentAdmin() {
        if (authenticationFacade == null) {
            return null;
        }
        Authentication auth = authenticationFacade.getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        if (auth.getPrincipal() instanceof AdminUser adminUser) {
            return adminUser;
        }
        if (adminUserRepository != null) {
            return adminUserRepository.findFirstByEmailIgnoreCase(auth.getName()).orElse(null);
        }
        return null;
    }

    protected String createRazorpayOrder(String receipt, long amountInPaise) {
        try {
            String credentials = Base64.getEncoder().encodeToString(
                    (razorpayKeyId + ":" + razorpayKeySecret).getBytes(StandardCharsets.UTF_8));
            String requestBody = objectMapper.createObjectNode()
                    .put("amount", amountInPaise)
                    .put("currency", "INR")
                    .put("receipt", receipt)
                    .toString();

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(RAZORPAY_ORDERS_URL))
                    .header("Authorization", "Basic " + credentials)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(requestBody))
                    .build();

            HttpResponse<String> response = RAZORPAY_HTTP_CLIENT.send(
                    request,
                    HttpResponse.BodyHandlers.ofString()
            );

            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Razorpay could not create a payment order"
                );
            }

            JsonNode responseBody = objectMapper.readTree(response.body());
            String orderId = responseBody.path("id").asText(null);
            if (isBlank(orderId)) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Razorpay returned an invalid payment order"
                );
            }
            return orderId;
        } catch (IOException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Unable to connect to Razorpay",
                    exception
            );
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Razorpay request was interrupted",
                    exception
            );
        }
    }

    private boolean isValidRazorpaySignature(String orderId, String paymentId, String signature) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(
                    razorpayKeySecret.getBytes(StandardCharsets.UTF_8),
                    "HmacSHA256"
            ));
            byte[] digest = mac.doFinal((orderId + "|" + paymentId).getBytes(StandardCharsets.UTF_8));
            String expectedSignature = HexFormat.of().formatHex(digest);
            return MessageDigest.isEqual(
                    expectedSignature.getBytes(StandardCharsets.UTF_8),
                    signature.getBytes(StandardCharsets.UTF_8)
            );
        } catch (GeneralSecurityException exception) {
            throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Unable to verify payment signature",
                    exception
            );
        }
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
