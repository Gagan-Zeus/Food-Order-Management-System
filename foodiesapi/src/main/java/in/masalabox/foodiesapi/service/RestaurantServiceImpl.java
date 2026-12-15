package in.masalabox.foodiesapi.service;

import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import in.masalabox.foodiesapi.entity.AdminUser;
import in.masalabox.foodiesapi.entity.OrderEntity;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.io.AssignPartnerRequest;
import in.masalabox.foodiesapi.io.CreateRestaurantAdminRequest;
import in.masalabox.foodiesapi.io.RestaurantRequest;
import in.masalabox.foodiesapi.io.RestaurantResponse;
import in.masalabox.foodiesapi.io.SuperAdminOverviewResponse;
import in.masalabox.foodiesapi.repository.AdminUserRepository;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.repository.OrderRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class RestaurantServiceImpl implements RestaurantService {

    private final RestaurantRepository restaurantRepository;
    private final AdminUserRepository adminUserRepository;
    private final FoodRepository foodRepository;
    private final OrderRepository orderRepository;
    private final AdminAuthService adminAuthService;
    private final AuthenticationFacade authenticationFacade;

    @Override
    public List<RestaurantResponse> getActiveRestaurants() {
        return restaurantRepository.findByStatus("ACTIVE").stream()
                .map(r -> toResponse(r, false))
                .collect(Collectors.toList());
    }

    @Override
    public RestaurantResponse getPublicRestaurantById(String id) {
        RestaurantEntity restaurant = getRestaurantEntity(id);
        if (!"ACTIVE".equalsIgnoreCase(restaurant.getStatus())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found");
        }
        return toResponse(restaurant, false);
    }

    @Override
    public RestaurantEntity getRestaurantEntity(String id) {
        return restaurantRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found: " + id));
    }

    @Override
    public RestaurantResponse getMyRestaurant() {
        AdminUser admin = getCurrentAdminUser();
        if (admin.getRestaurantId() == null || admin.getRestaurantId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No restaurant assigned to this account");
        }
        return toResponse(getRestaurantEntity(admin.getRestaurantId()), true);
    }

    @Override
    public RestaurantResponse updateMyRestaurant(RestaurantRequest request) {
        AdminUser admin = getCurrentAdminUser();
        if (admin.getRestaurantId() == null || admin.getRestaurantId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No restaurant assigned to this account");
        }
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Restaurant update details are required");
        }

        RestaurantEntity restaurant = getRestaurantEntity(admin.getRestaurantId());
        if (request.getName() != null && !request.getName().isBlank()) {
            restaurant.setName(request.getName().trim());
        }
        if (request.getDescription() != null) {
            restaurant.setDescription(request.getDescription().trim());
        }
        if (request.getCuisineTypes() != null) {
            restaurant.setCuisineTypes(request.getCuisineTypes());
        }
        if (request.getLogoUrl() != null) {
            restaurant.setLogoUrl(request.getLogoUrl().trim());
        }
        if (request.getAddress() != null) {
            restaurant.setAddress(request.getAddress().trim());
        }
        if (request.getCity() != null) {
            restaurant.setCity(request.getCity().trim());
        }
        if (request.getState() != null) {
            restaurant.setState(request.getState().trim());
        }
        if (request.getZip() != null) {
            restaurant.setZip(request.getZip().trim());
        }
        if (request.getLatitude() != null) {
            restaurant.setLatitude(request.getLatitude());
        }
        if (request.getLongitude() != null) {
            restaurant.setLongitude(request.getLongitude());
        }
        if (request.getPhone() != null) {
            restaurant.setPhone(request.getPhone().trim());
        }
        if (request.getEmail() != null) {
            restaurant.setEmail(request.getEmail().trim());
        }
        if (request.getOpenTime() != null) {
            restaurant.setOpenTime(request.getOpenTime().trim());
        }
        if (request.getCloseTime() != null) {
            restaurant.setCloseTime(request.getCloseTime().trim());
        }
        if (request.getOpen() != null) {
            restaurant.setOpen(request.getOpen());
        }
        if (request.getDeliveryFee() != null) {
            if (request.getDeliveryFee() < 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery fee cannot be negative");
            }
            restaurant.setDeliveryFee(request.getDeliveryFee());
        }
        if (request.getEstimatedPrepMinutes() != null) {
            if (request.getEstimatedPrepMinutes() <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Prep time must be positive");
            }
            restaurant.setEstimatedPrepMinutes(request.getEstimatedPrepMinutes());
        }

        restaurant.setUpdatedAt(Instant.now());
        RestaurantEntity saved = restaurantRepository.save(restaurant);

        // Keep cached restaurantName on menu items in sync when restaurant name changes
        List<in.masalabox.foodiesapi.entity.FoodEntity> foods = foodRepository.findByRestaurantId(saved.getId());
        for (in.masalabox.foodiesapi.entity.FoodEntity food : foods) {
            if (!saved.getName().equals(food.getRestaurantName())) {
                food.setRestaurantName(saved.getName());
                foodRepository.save(food);
            }
        }
        return toResponse(saved, true);
    }

    @Override
    public List<RestaurantResponse> getAllRestaurantsForSuperAdmin() {
        return restaurantRepository.findAll().stream()
                .map(r -> toResponse(r, true))
                .collect(Collectors.toList());
    }

    @Override
    public RestaurantResponse createRestaurantWithAdmin(CreateRestaurantAdminRequest request) {
        if (request == null || isBlank(request.getRestaurantName())
                || isBlank(request.getOwnerEmail())
                || isBlank(request.getOwnerPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Restaurant name, owner email, and owner password are required");
        }

        String normalizedEmail = request.getOwnerEmail().trim().toLowerCase(Locale.ROOT);
        if (adminUserRepository.findFirstByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An admin account with this email already exists");
        }

        double deliveryFee = request.getDeliveryFee() != null ? request.getDeliveryFee() : 25.0;
        if (deliveryFee < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Delivery fee cannot be negative");
        }
        double commission = request.getCommissionPercent() != null ? request.getCommissionPercent() : 15.0;
        if (commission < 0 || commission > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Commission must be between 0 and 100");
        }

        Instant now = Instant.now();
        RestaurantEntity restaurant = RestaurantEntity.builder()
                .name(request.getRestaurantName().trim())
                .slug(generateUniqueSlug(request.getRestaurantName()))
                .description(request.getDescription() != null ? request.getDescription().trim() : "")
                .cuisineTypes(request.getCuisineTypes() != null ? request.getCuisineTypes() : List.of("Multi-Cuisine"))
                .address(request.getAddress() != null ? request.getAddress().trim() : "")
                .city(request.getCity() != null ? request.getCity().trim() : "")
                .state(request.getState() != null ? request.getState().trim() : "")
                .zip(request.getZip() != null ? request.getZip().trim() : "")
                .latitude(request.getLatitude() != null ? request.getLatitude() : 22.5726)
                .longitude(request.getLongitude() != null ? request.getLongitude() : 88.3639)
                .phone(request.getPhone() != null ? request.getPhone().trim() : "")
                .email(!isBlank(request.getRestaurantEmail()) ? request.getRestaurantEmail().trim() : normalizedEmail)
                .openTime(!isBlank(request.getOpenTime()) ? request.getOpenTime().trim() : "10:00")
                .closeTime(!isBlank(request.getCloseTime()) ? request.getCloseTime().trim() : "23:00")
                .open(true)
                .status("ACTIVE")
                .commissionPercent(commission)
                .deliveryFee(deliveryFee)
                .estimatedPrepMinutes(request.getEstimatedPrepMinutes() != null ? request.getEstimatedPrepMinutes() : 25)
                .createdAt(now)
                .updatedAt(now)
                .build();

        RestaurantEntity savedRestaurant = restaurantRepository.save(restaurant);
        try {
            AdminUser owner = adminAuthService.createRestaurantAdmin(
                    !isBlank(request.getOwnerName()) ? request.getOwnerName().trim() : savedRestaurant.getName() + " Admin",
                    normalizedEmail,
                    request.getOwnerPassword(),
                    savedRestaurant.getId());
            savedRestaurant.setOwnerAdminId(owner.getId());
            savedRestaurant = restaurantRepository.save(savedRestaurant);
            return toResponse(savedRestaurant, true);
        } catch (RuntimeException ex) {
            restaurantRepository.deleteById(savedRestaurant.getId());
            throw ex;
        }
    }

    @Override
    public RestaurantResponse assignPartnerToRestaurant(String id, AssignPartnerRequest request) {
        if (request == null || isBlank(request.getEmail()) || isBlank(request.getPassword())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Partner email and password are required");
        }
        RestaurantEntity restaurant = getRestaurantEntity(id);
        String name = !isBlank(request.getName()) ? request.getName().trim() : restaurant.getName() + " Admin";
        AdminUser owner = adminAuthService.createRestaurantAdmin(
                name,
                request.getEmail(),
                request.getPassword(),
                restaurant.getId());
        restaurant.setOwnerAdminId(owner.getId());
        restaurant.setUpdatedAt(Instant.now());
        return toResponse(restaurantRepository.save(restaurant), true);
    }

    @Override
    public RestaurantResponse updateRestaurantStatus(String id, String status) {
        if (isBlank(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status is required");
        }
        String normalized = status.trim().toUpperCase(Locale.ROOT);
        if (!"ACTIVE".equals(normalized) && !"SUSPENDED".equals(normalized)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Status must be ACTIVE or SUSPENDED");
        }
        RestaurantEntity restaurant = getRestaurantEntity(id);
        restaurant.setStatus(normalized);
        restaurant.setUpdatedAt(Instant.now());
        RestaurantEntity saved = restaurantRepository.save(restaurant);

        boolean active = "ACTIVE".equals(normalized);
        List<AdminUser> owners = adminUserRepository.findByRestaurantId(id);
        for (AdminUser owner : owners) {
            owner.setActive(active);
            adminUserRepository.save(owner);
        }
        return toResponse(saved, true);
    }

    @Override
    public RestaurantResponse updateRestaurantCommission(String id, double commissionPercent) {
        if (commissionPercent < 0 || commissionPercent > 100) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Commission must be between 0 and 100");
        }
        RestaurantEntity restaurant = getRestaurantEntity(id);
        restaurant.setCommissionPercent(commissionPercent);
        restaurant.setUpdatedAt(Instant.now());
        return toResponse(restaurantRepository.save(restaurant), true);
    }

    @Override
    public SuperAdminOverviewResponse getSuperAdminOverview() {
        List<RestaurantEntity> restaurants = restaurantRepository.findAll();
        long activeCount = restaurants.stream().filter(r -> "ACTIVE".equalsIgnoreCase(r.getStatus())).count();
        long suspendedCount = restaurants.size() - activeCount;

        List<OrderEntity> paidOrders = orderRepository.findAll().stream()
                .filter(o -> "succeeded".equalsIgnoreCase(o.getPaymentStatus()))
                .toList();

        double totalGmv = paidOrders.stream().mapToDouble(OrderEntity::getAmount).sum();
        double totalCommission = paidOrders.stream().mapToDouble(OrderEntity::getPlatformCommission).sum();

        return SuperAdminOverviewResponse.builder()
                .totalRestaurants(restaurants.size())
                .activeRestaurants(activeCount)
                .suspendedRestaurants(suspendedCount)
                .totalMenuItems(foodRepository.count())
                .totalOrders(paidOrders.size())
                .totalGmv(totalGmv)
                .totalPlatformCommission(totalCommission)
                .build();
    }

    private AdminUser getCurrentAdminUser() {
        Authentication auth = authenticationFacade.getAuthentication();
        if (auth == null || !auth.isAuthenticated()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        if (auth.getPrincipal() instanceof AdminUser adminUser) {
            return adminUser;
        }
        return adminUserRepository.findFirstByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin account not found"));
    }

    private RestaurantResponse toResponse(RestaurantEntity restaurant, boolean includeAdminMetrics) {
        long menuCount = foodRepository.countByRestaurantId(restaurant.getId());
        String ownerEmail = null;
        long orderCount = 0;
        double revenue = 0.0;

        if (includeAdminMetrics) {
            if (restaurant.getOwnerAdminId() != null) {
                ownerEmail = adminUserRepository.findById(restaurant.getOwnerAdminId())
                        .map(AdminUser::getEmail)
                        .orElse(null);
            }
            if (ownerEmail == null) {
                ownerEmail = adminUserRepository.findByRestaurantId(restaurant.getId()).stream()
                        .findFirst()
                        .map(AdminUser::getEmail)
                        .orElse(null);
            }
            List<OrderEntity> paidOrders = orderRepository.findByRestaurantId(restaurant.getId()).stream()
                    .filter(o -> "succeeded".equalsIgnoreCase(o.getPaymentStatus()))
                    .toList();
            orderCount = paidOrders.size();
            revenue = paidOrders.stream().mapToDouble(OrderEntity::getAmount).sum();
        }

        return RestaurantResponse.builder()
                .id(restaurant.getId())
                .name(restaurant.getName())
                .slug(restaurant.getSlug())
                .description(restaurant.getDescription())
                .cuisineTypes(restaurant.getCuisineTypes())
                .logoUrl(restaurant.getLogoUrl())
                .address(restaurant.getAddress())
                .city(restaurant.getCity())
                .state(restaurant.getState())
                .zip(restaurant.getZip())
                .latitude(restaurant.getLatitude())
                .longitude(restaurant.getLongitude())
                .phone(restaurant.getPhone())
                .email(restaurant.getEmail())
                .openTime(restaurant.getOpenTime())
                .closeTime(restaurant.getCloseTime())
                .open(restaurant.isOpen())
                .status(restaurant.getStatus())
                .commissionPercent(restaurant.getCommissionPercent())
                .deliveryFee(restaurant.getDeliveryFee())
                .estimatedPrepMinutes(restaurant.getEstimatedPrepMinutes())
                .ownerEmail(ownerEmail)
                .menuItemCount(menuCount)
                .orderCount(orderCount)
                .totalRevenue(revenue)
                .createdAt(restaurant.getCreatedAt())
                .build();
    }

    private String generateUniqueSlug(String name) {
        String base = name.toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("(^-|-$)", "");
        if (base.isEmpty()) {
            base = "restaurant";
        }
        String candidate = base;
        if (restaurantRepository.findBySlug(candidate).isPresent()) {
            candidate = base + "-" + UUID.randomUUID().toString().substring(0, 6);
        }
        return candidate;
    }

    private boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
