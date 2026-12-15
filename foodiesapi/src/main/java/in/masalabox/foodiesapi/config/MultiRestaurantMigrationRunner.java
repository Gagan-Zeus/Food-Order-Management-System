package in.masalabox.foodiesapi.config;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import in.masalabox.foodiesapi.entity.AdminUser;
import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.entity.OrderEntity;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.repository.AdminUserRepository;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.repository.OrderRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;

/**
 * Idempotent migration runner that preserves all existing FoodEntity records
 * and S3 image URLs without deleting anything, distributing unassigned foods
 * across 3 default restaurants and bootstrapping a Super Admin if configured.
 */
@Component
@RequiredArgsConstructor
public class MultiRestaurantMigrationRunner implements ApplicationRunner {

    private final RestaurantRepository restaurantRepository;
    private final FoodRepository foodRepository;
    private final OrderRepository orderRepository;
    private final AdminUserRepository adminUserRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${app.super-admin.email:}")
    private String superAdminEmail;

    @Value("${app.super-admin.password:}")
    private String superAdminPassword;

    @Override
    public void run(ApplicationArguments args) {
        bootstrapSuperAdminIfConfigured();

        List<RestaurantEntity> restaurants = ensureDefaultThreeRestaurants();
        RestaurantEntity r1 = restaurants.get(0);
        RestaurantEntity r2 = restaurants.get(1);
        RestaurantEntity r3 = restaurants.get(2);

        assignUnassignedFoods(r1, r2, r3);
        migrateLegacyAdmins(r1);
        migrateLegacyOrders(r1);
    }

    private void bootstrapSuperAdminIfConfigured() {
        if (superAdminEmail == null || superAdminEmail.isBlank()
                || superAdminPassword == null || superAdminPassword.isBlank()) {
            return;
        }
        String normalized = superAdminEmail.trim().toLowerCase(Locale.ROOT);
        adminUserRepository.findFirstByEmailIgnoreCase(normalized).ifPresentOrElse(existing -> {
            if (!"SUPER_ADMIN".equalsIgnoreCase(existing.getRole())) {
                existing.setRole("SUPER_ADMIN");
                existing.setRestaurantId(null);
                existing.setActive(true);
                adminUserRepository.save(existing);
            }
        }, () -> {
            AdminUser superAdmin = new AdminUser(
                    "Platform Super Admin",
                    normalized,
                    passwordEncoder.encode(superAdminPassword),
                    "SUPER_ADMIN",
                    null);
            adminUserRepository.save(superAdmin);
        });
    }

    public List<RestaurantEntity> ensureDefaultThreeRestaurants() {
        Instant now = Instant.now();
        RestaurantEntity r1 = restaurantRepository.findBySlug("masalabox-royal-kitchen")
                .orElseGet(() -> restaurantRepository.save(RestaurantEntity.builder()
                        .name("MasalaBox Royal Kitchen")
                        .slug("masalabox-royal-kitchen")
                        .description("Slow-cooked biryanis, royal North Indian gravies, and homestyle thalis.")
                        .cuisineTypes(List.of("Biryani", "North Indian", "Thali & Meals"))
                        .address("24 Park Street, Central Kolkata")
                        .city("Kolkata")
                        .state("West Bengal")
                        .zip("700016")
                        .latitude(22.5535)
                        .longitude(88.3526)
                        .phone("9876543210")
                        .email("royal@masalabox.in")
                        .openTime("10:00")
                        .closeTime("23:00")
                        .open(true)
                        .status("ACTIVE")
                        .commissionPercent(15.0)
                        .deliveryFee(30.0)
                        .estimatedPrepMinutes(30)
                        .createdAt(now)
                        .updatedAt(now)
                        .build()));

        RestaurantEntity r2 = restaurantRepository.findBySlug("dakshini-spice-chaat")
                .orElseGet(() -> restaurantRepository.save(RestaurantEntity.builder()
                        .name("Dakshini Spice & Chaat")
                        .slug("dakshini-spice-chaat")
                        .description("Crisp dosas, filter kaapi, vibrant street chaat, and refreshing coolers.")
                        .cuisineTypes(List.of("South Indian", "Street Food", "Beverages"))
                        .address("18 Lake Road, Ballygunge")
                        .city("Kolkata")
                        .state("West Bengal")
                        .zip("700029")
                        .latitude(22.5179)
                        .longitude(88.3605)
                        .phone("9876543211")
                        .email("dakshini@masalabox.in")
                        .openTime("08:00")
                        .closeTime("22:30")
                        .open(true)
                        .status("ACTIVE")
                        .commissionPercent(15.0)
                        .deliveryFee(25.0)
                        .estimatedPrepMinutes(20)
                        .createdAt(now)
                        .updatedAt(now)
                        .build()));

        RestaurantEntity r3 = restaurantRepository.findBySlug("wok-mithai-studio")
                .orElseGet(() -> restaurantRepository.save(RestaurantEntity.builder()
                        .name("Wok & Mithai Studio")
                        .slug("wok-mithai-studio")
                        .description("Fiery Indo-Chinese wok classics paired with artisanal Indian desserts.")
                        .cuisineTypes(List.of("Indo-Chinese", "Desserts"))
                        .address("Sector V, Salt Lake")
                        .city("Kolkata")
                        .state("West Bengal")
                        .zip("700091")
                        .latitude(22.5754)
                        .longitude(88.4316)
                        .phone("9876543212")
                        .email("wokmithai@masalabox.in")
                        .openTime("11:00")
                        .closeTime("23:30")
                        .open(true)
                        .status("ACTIVE")
                        .commissionPercent(15.0)
                        .deliveryFee(20.0)
                        .estimatedPrepMinutes(25)
                        .createdAt(now)
                        .updatedAt(now)
                        .build()));

        return List.of(r1, r2, r3);
    }

    public void assignUnassignedFoods(RestaurantEntity r1, RestaurantEntity r2, RestaurantEntity r3) {
        List<FoodEntity> unassigned = foodRepository.findAll().stream()
                .filter(food -> food.getRestaurantId() == null || food.getRestaurantId().isBlank())
                .toList();
        if (unassigned.isEmpty()) {
            return;
        }

        List<RestaurantEntity> pool = List.of(r1, r2, r3);
        AtomicInteger fallbackCounter = new AtomicInteger(0);

        for (FoodEntity food : unassigned) {
            String category = food.getCategory() == null ? "" : food.getCategory().trim().toLowerCase(Locale.ROOT);
            RestaurantEntity target;
            if (category.contains("biryani") || category.contains("north indian") || category.contains("thali")) {
                target = r1;
            } else if (category.contains("south indian") || category.contains("street") || category.contains("beverage") || category.contains("drink")) {
                target = r2;
            } else if (category.contains("indo-chinese") || category.contains("chinese") || category.contains("dessert") || category.contains("sweet")) {
                target = r3;
            } else {
                target = pool.get(fallbackCounter.getAndIncrement() % pool.size());
            }

            // Preserve imageUrl and all existing fields; only attach restaurant ownership
            food.setRestaurantId(target.getId());
            food.setRestaurantName(target.getName());
        }
        foodRepository.saveAll(unassigned);
    }

    private void migrateLegacyAdmins(RestaurantEntity defaultRestaurant) {
        List<AdminUser> admins = adminUserRepository.findAll();
        List<AdminUser> dirtyAdmins = new ArrayList<>();
        for (AdminUser admin : admins) {
            boolean dirty = false;
            if (admin.getRole() == null || admin.getRole().isBlank() || "ADMIN".equalsIgnoreCase(admin.getRole())) {
                admin.setRole("RESTAURANT_ADMIN");
                dirty = true;
            }
            if ("RESTAURANT_ADMIN".equalsIgnoreCase(admin.getRole())
                    && (admin.getRestaurantId() == null || admin.getRestaurantId().isBlank())) {
                admin.setRestaurantId(defaultRestaurant.getId());
                dirty = true;
            }
            if (dirty) {
                dirtyAdmins.add(admin);
            }
        }
        if (!dirtyAdmins.isEmpty()) {
            adminUserRepository.saveAll(dirtyAdmins);
        }
    }

    private void migrateLegacyOrders(RestaurantEntity defaultRestaurant) {
        List<OrderEntity> unassignedOrders = orderRepository.findAll().stream()
                .filter(order -> order.getRestaurantId() == null || order.getRestaurantId().isBlank())
                .toList();
        if (unassignedOrders.isEmpty()) {
            return;
        }

        Map<String, RestaurantEntity> restaurantsById = restaurantRepository.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(RestaurantEntity::getId, r -> r, (a, b) -> a));
        Map<String, FoodEntity> foodsById = foodRepository.findAll().stream()
                .collect(java.util.stream.Collectors.toMap(FoodEntity::getId, f -> f, (a, b) -> a));

        for (OrderEntity order : unassignedOrders) {
            RestaurantEntity target = defaultRestaurant;
            if (order.getOrderedItems() != null && !order.getOrderedItems().isEmpty()) {
                String firstFoodId = order.getOrderedItems().get(0).getFoodId();
                if (firstFoodId != null) {
                    FoodEntity food = foodsById.get(firstFoodId);
                    if (food != null && food.getRestaurantId() != null) {
                        target = restaurantsById.getOrDefault(food.getRestaurantId(), defaultRestaurant);
                    }
                }
            }
            order.setRestaurantId(target.getId());
            order.setRestaurantName(target.getName());
            if (order.getCheckoutGroupId() == null || order.getCheckoutGroupId().isBlank()) {
                order.setCheckoutGroupId(order.getId());
            }
        }
        orderRepository.saveAll(unassignedOrders);
    }
}
