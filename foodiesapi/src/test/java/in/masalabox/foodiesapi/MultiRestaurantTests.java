package in.masalabox.foodiesapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.databind.ObjectMapper;

import in.masalabox.foodiesapi.config.MultiRestaurantMigrationRunner;
import in.masalabox.foodiesapi.controller.AdminAuthController;
import in.masalabox.foodiesapi.entity.AdminUser;
import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.entity.OrderEntity;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.entity.UserEntity;
import in.masalabox.foodiesapi.io.AssignPartnerRequest;
import in.masalabox.foodiesapi.io.CartRequest;
import in.masalabox.foodiesapi.io.OrderItem;
import in.masalabox.foodiesapi.io.OrderRequest;
import in.masalabox.foodiesapi.io.OrderResponse;
import in.masalabox.foodiesapi.io.PaymentOrderResponse;
import in.masalabox.foodiesapi.io.PaymentVerificationRequest;
import in.masalabox.foodiesapi.io.RestaurantRequest;
import in.masalabox.foodiesapi.io.RestaurantResponse;
import in.masalabox.foodiesapi.repository.AdminUserRepository;
import in.masalabox.foodiesapi.repository.CartRepository;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.repository.OrderRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import in.masalabox.foodiesapi.repository.UserRepository;
import in.masalabox.foodiesapi.service.AdminAuthService;
import in.masalabox.foodiesapi.service.AuthenticationFacade;
import in.masalabox.foodiesapi.service.CartServiceImpl;
import in.masalabox.foodiesapi.service.DriverSimulatorService;
import in.masalabox.foodiesapi.service.FoodServiceImpl;
import in.masalabox.foodiesapi.service.OrderServiceImpl;
import in.masalabox.foodiesapi.service.RestaurantServiceImpl;
import in.masalabox.foodiesapi.service.userService;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

@ExtendWith(MockitoExtension.class)
class MultiRestaurantTests {

    @Mock private OrderRepository orderRepository;
    @Mock private CartRepository cartRepository;
    @Mock private userService userService;
    @Mock private FoodRepository foodRepository;
    @Mock private RestaurantRepository restaurantRepository;
    @Mock private AdminUserRepository adminUserRepository;
    @Mock private AuthenticationFacade authenticationFacade;
    @Mock private DriverSimulatorService driverSimulatorService;
    @Mock private AdminAuthService adminAuthService;
    @Mock private UserRepository userRepository;
    @Mock private S3Client s3Client;
    @Mock private PasswordEncoder passwordEncoder;

    @Test
    void publicAdminSelfSignupIsForbidden() throws Exception {
        MockMvc mockMvc = MockMvcBuilders.standaloneSetup(new AdminAuthController()).build();
        mockMvc.perform(post("/api/admin/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Rogue\",\"email\":\"rogue@test.com\",\"password\":\"pass\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void splitCheckoutCreatesChildOrdersPerRestaurantAndCombinesPaymentTotal() {
        OrderServiceImpl orderService = new OrderServiceImpl(
                orderRepository, cartRepository, userService, foodRepository, driverSimulatorService, new ObjectMapper()) {
            @Override
            protected String createRazorpayOrder(String receipt, long amountInPaise) {
                return "rzp_order_split_123";
            }
        };
        ReflectionTestUtils.setField(orderService, "restaurantRepository", restaurantRepository);
        ReflectionTestUtils.setField(orderService, "razorpayKeyId", "rzp_test_key");
        ReflectionTestUtils.setField(orderService, "razorpayKeySecret", "secret123");

        RestaurantEntity rest1 = RestaurantEntity.builder()
                .id("rest-1").name("Royal Kitchen").status("ACTIVE").open(true)
                .deliveryFee(30.0).commissionPercent(15.0).build();
        RestaurantEntity rest2 = RestaurantEntity.builder()
                .id("rest-2").name("Dakshini Spice").status("ACTIVE").open(true)
                .deliveryFee(20.0).commissionPercent(10.0).build();

        FoodEntity food1 = FoodEntity.builder()
                .id("f1").name("Biryani").price(200.0).available(true)
                .restaurantId("rest-1").restaurantName("Royal Kitchen").build();
        FoodEntity food2 = FoodEntity.builder()
                .id("f2").name("Dosa").price(100.0).available(true)
                .restaurantId("rest-2").restaurantName("Dakshini Spice").build();

        when(userService.findByUserId()).thenReturn("user-1");
        when(foodRepository.findById("f1")).thenReturn(Optional.of(food1));
        when(foodRepository.findById("f2")).thenReturn(Optional.of(food2));
        when(restaurantRepository.findById("rest-1")).thenReturn(Optional.of(rest1));
        when(restaurantRepository.findById("rest-2")).thenReturn(Optional.of(rest2));

        List<OrderEntity> savedOrders = new ArrayList<>();
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(inv -> {
            OrderEntity o = inv.getArgument(0);
            if (o.getId() == null) {
                o.setId("order-" + (savedOrders.size() + 1));
                savedOrders.add(o);
            }
            return o;
        });

        OrderRequest req = OrderRequest.builder()
                .userAddress("12 Park Street")
                .email("user@test.com")
                .phoneNumber("9999999999")
                .orderedItems(List.of(
                        OrderItem.builder().foodId("f1").quantity(1).build(),
                        OrderItem.builder().foodId("f2").quantity(2).build()))
                .build();

        PaymentOrderResponse resp = orderService.createPaymentOrder(req);

        assertEquals(2, savedOrders.size());
        assertEquals(2, resp.getOrderIds().size());
        assertEquals("rzp_order_split_123", resp.getRazorpayOrderId());

        // Rest 1: 200 + 20 tax + 30 delivery = 250.00 (15% comm = 37.50)
        // Rest 2: 200 + 20 tax + 20 delivery = 240.00 (10% comm = 24.00)
        // Grand total = 490.00 -> 49000 paise
        assertEquals(49000L, resp.getAmount());
        assertEquals(250.0, savedOrders.get(0).getAmount());
        assertEquals(37.5, savedOrders.get(0).getPlatformCommission());
        assertEquals(240.0, savedOrders.get(1).getAmount());
        assertEquals(24.0, savedOrders.get(1).getPlatformCommission());
        assertEquals(savedOrders.get(0).getCheckoutGroupId(), savedOrders.get(1).getCheckoutGroupId());
    }

    @Test
    void confirmOrderPaymentUpdatesAllSplitChildOrdersAndClearsCart() throws Exception {
        OrderServiceImpl orderService = new OrderServiceImpl(
                orderRepository, cartRepository, userService, foodRepository, driverSimulatorService, new ObjectMapper());
        ReflectionTestUtils.setField(orderService, "razorpayKeySecret", "secret123");

        OrderEntity c1 = OrderEntity.builder()
                .id("ord-1").userId("user-1").checkoutGroupId("grp-1")
                .razorpayOrderId("rzp_order_1").paymentStatus("pending").orderStatus("Pending Payment").build();
        OrderEntity c2 = OrderEntity.builder()
                .id("ord-2").userId("user-1").checkoutGroupId("grp-1")
                .razorpayOrderId("rzp_order_1").paymentStatus("pending").orderStatus("Pending Payment").build();

        when(userService.findByUserId()).thenReturn("user-1");
        when(orderRepository.findByRazorpayOrderId("rzp_order_1")).thenReturn(List.of(c1, c2));

        String sig = hmacSha256("rzp_order_1|rzp_pay_1", "secret123");
        PaymentVerificationRequest req = new PaymentVerificationRequest();
        req.setOrderId("grp-1");
        req.setRazorpayOrderId("rzp_order_1");
        req.setRazorpayPaymentId("rzp_pay_1");
        req.setRazorpaySignature(sig);

        orderService.confirmOrderPayment(req);

        assertEquals("succeeded", c1.getPaymentStatus());
        assertEquals("Paid", c1.getOrderStatus());
        assertEquals("succeeded", c2.getPaymentStatus());
        assertEquals("Paid", c2.getOrderStatus());
        verify(orderRepository, times(2)).save(any(OrderEntity.class));
        verify(cartRepository).deleteByUserId("user-1");
    }

    @Test
    void closedRestaurantRejectsCheckout() {
        OrderServiceImpl orderService = new OrderServiceImpl(
                orderRepository, cartRepository, userService, foodRepository, driverSimulatorService, new ObjectMapper());
        ReflectionTestUtils.setField(orderService, "restaurantRepository", restaurantRepository);

        RestaurantEntity closedRest = RestaurantEntity.builder()
                .id("rest-1").name("Closed Kitchen").status("ACTIVE").open(false).build();
        FoodEntity food = FoodEntity.builder()
                .id("f1").name("Biryani").price(200.0).available(true).restaurantId("rest-1").build();

        when(userService.findByUserId()).thenReturn("user-1");
        when(foodRepository.findById("f1")).thenReturn(Optional.of(food));
        when(restaurantRepository.findById("rest-1")).thenReturn(Optional.of(closedRest));

        OrderRequest req = OrderRequest.builder()
                .orderedItems(List.of(OrderItem.builder().foodId("f1").quantity(1).build()))
                .build();

        ResponseStatusException ex = assertThrows(ResponseStatusException.class,
                () -> orderService.createPaymentOrder(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(orderRepository, never()).save(any());
    }

    @Test
    void restaurantAdminCannotEditAnotherRestaurantsFoodOrOrder() {
        AdminUser adminA = new AdminUser("Admin A", "a@rest.com", "pw", "RESTAURANT_ADMIN", "rest-A");
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(adminA, null, adminA.getAuthorities());
        when(authenticationFacade.getAuthentication()).thenReturn(auth);

        FoodServiceImpl foodService = new FoodServiceImpl();
        ReflectionTestUtils.setField(foodService, "foodRepository", foodRepository);
        ReflectionTestUtils.setField(foodService, "s3Client", s3Client);
        ReflectionTestUtils.setField(foodService, "authenticationFacade", authenticationFacade);

        FoodEntity foodB = FoodEntity.builder().id("food-B").restaurantId("rest-B").available(true).build();
        when(foodRepository.findById("food-B")).thenReturn(Optional.of(foodB));

        ResponseStatusException foodEx = assertThrows(ResponseStatusException.class,
                () -> foodService.updateAvailability("food-B", false));
        assertEquals(HttpStatus.FORBIDDEN, foodEx.getStatusCode());

        OrderServiceImpl orderService = new OrderServiceImpl(
                orderRepository, cartRepository, userService, foodRepository, driverSimulatorService, new ObjectMapper());
        ReflectionTestUtils.setField(orderService, "authenticationFacade", authenticationFacade);

        OrderEntity orderB = OrderEntity.builder().id("ord-B").restaurantId("rest-B").build();
        when(orderRepository.findById("ord-B")).thenReturn(Optional.of(orderB));

        ResponseStatusException orderEx = assertThrows(ResponseStatusException.class,
                () -> orderService.updateOrderStatus("ord-B", "Food Preparing"));
        assertEquals(HttpStatus.FORBIDDEN, orderEx.getStatusCode());
    }

    @Test
    void migrationAssignsExistingFoodsAcrossThreeRestaurantsPreservingS3Images() {
        MultiRestaurantMigrationRunner runner = new MultiRestaurantMigrationRunner(
                restaurantRepository, foodRepository, orderRepository, adminUserRepository, passwordEncoder);

        RestaurantEntity r1 = RestaurantEntity.builder().id("r1").name("MasalaBox Royal Kitchen").build();
        RestaurantEntity r2 = RestaurantEntity.builder().id("r2").name("Dakshini Spice & Chaat").build();
        RestaurantEntity r3 = RestaurantEntity.builder().id("r3").name("Wok & Mithai Studio").build();

        FoodEntity biryani = FoodEntity.builder()
                .id("1").name("Chicken Biryani").category("Biryani")
                .imageUrl("https://my-bucket.s3.amazonaws.com/biryani.jpg").build();
        FoodEntity dosa = FoodEntity.builder()
                .id("2").name("Masala Dosa").category("South Indian")
                .imageUrl("https://my-bucket.s3.amazonaws.com/dosa.jpg").build();
        FoodEntity noodles = FoodEntity.builder()
                .id("3").name("Hakka Noodles").category("Indo-Chinese")
                .imageUrl("https://my-bucket.s3.amazonaws.com/noodles.jpg").build();

        when(foodRepository.findAll()).thenReturn(List.of(biryani, dosa, noodles));

        runner.assignUnassignedFoods(r1, r2, r3);

        assertEquals("r1", biryani.getRestaurantId());
        assertEquals("https://my-bucket.s3.amazonaws.com/biryani.jpg", biryani.getImageUrl());
        assertEquals("r2", dosa.getRestaurantId());
        assertEquals("https://my-bucket.s3.amazonaws.com/dosa.jpg", dosa.getImageUrl());
        assertEquals("r3", noodles.getRestaurantId());
        assertEquals("https://my-bucket.s3.amazonaws.com/noodles.jpg", noodles.getImageUrl());
        verify(s3Client, never()).deleteObject(any(DeleteObjectRequest.class));
        assertNotNull(biryani.getRestaurantName());
    }

    @Test
    void assignPartnerToRestaurantCreatesAdminAndLinksOwner() {
        RestaurantServiceImpl restaurantService = new RestaurantServiceImpl(
                restaurantRepository, adminUserRepository, foodRepository, orderRepository, adminAuthService, authenticationFacade);

        RestaurantEntity rest = RestaurantEntity.builder()
                .id("rest-2").name("Dakshini Spice & Chaat").status("ACTIVE").build();
        AdminUser createdOwner = new AdminUser("Dakshini Admin", "gagan2@gmail.com", "hashed", "RESTAURANT_ADMIN", "rest-2");
        createdOwner.setId("adm-2");

        when(restaurantRepository.findById("rest-2")).thenReturn(Optional.of(rest));
        when(adminAuthService.createRestaurantAdmin("Dakshini Admin", "gagan2@gmail.com", "Pass@123", "rest-2"))
                .thenReturn(createdOwner);
        when(restaurantRepository.save(any(RestaurantEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(adminUserRepository.findById("adm-2")).thenReturn(Optional.of(createdOwner));

        RestaurantResponse resp = restaurantService.assignPartnerToRestaurant(
                "rest-2", new AssignPartnerRequest("Dakshini Admin", "gagan2@gmail.com", "Pass@123"));

        assertEquals("gagan2@gmail.com", resp.getOwnerEmail());
        assertEquals("adm-2", rest.getOwnerAdminId());
    }

    @Test
    void closedRestaurantRejectsAddToCart() {
        CartServiceImpl cartService = new CartServiceImpl(cartRepository, userService, foodRepository);
        ReflectionTestUtils.setField(cartService, "restaurantRepository", restaurantRepository);

        FoodEntity food = FoodEntity.builder()
                .id("f1").name("Biryani").available(true).restaurantId("rest-1").build();
        RestaurantEntity closedRest = RestaurantEntity.builder()
                .id("rest-1").name("Royal Kitchen").status("ACTIVE").open(false).build();
        CartRequest req = CartRequest.builder().foodId("f1").quantity(1).build();

        when(userService.findByUserId()).thenReturn("user-1");
        when(foodRepository.findById("f1")).thenReturn(Optional.of(food));
        when(restaurantRepository.findById("rest-1")).thenReturn(Optional.of(closedRest));

        ResponseStatusException ex = assertThrows(ResponseStatusException.class, () -> cartService.addToCart(req));
        assertEquals(HttpStatus.CONFLICT, ex.getStatusCode());
        verify(cartRepository, never()).save(any());
    }

    @Test
    void updatingRestaurantNameSyncsMenuFoods() {
        AdminUser admin = new AdminUser("Partner", "p@rest.com", "pw", "RESTAURANT_ADMIN", "rest-1");
        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(admin, null, admin.getAuthorities());
        when(authenticationFacade.getAuthentication()).thenReturn(auth);

        RestaurantEntity rest = RestaurantEntity.builder()
                .id("rest-1").name("Old Name").status("ACTIVE").open(true).build();
        FoodEntity dish = FoodEntity.builder()
                .id("f1").name("Biryani").restaurantId("rest-1").restaurantName("Old Name").build();

        when(restaurantRepository.findById("rest-1")).thenReturn(Optional.of(rest));
        when(restaurantRepository.save(any(RestaurantEntity.class))).thenAnswer(inv -> inv.getArgument(0));
        when(foodRepository.findByRestaurantId("rest-1")).thenReturn(List.of(dish));

        RestaurantServiceImpl restaurantService = new RestaurantServiceImpl(
                restaurantRepository, adminUserRepository, foodRepository, orderRepository, adminAuthService, authenticationFacade);

        RestaurantRequest updateReq = RestaurantRequest.builder().name("New Royal Kitchen").estimatedPrepMinutes(35).build();
        RestaurantResponse resp = restaurantService.updateMyRestaurant(updateReq);

        assertEquals("New Royal Kitchen", resp.getName());
        assertEquals(35, resp.getEstimatedPrepMinutes());
        assertEquals("New Royal Kitchen", dish.getRestaurantName());
        verify(foodRepository).save(dish);
    }

    @Test
    void orderPersistsLoggedInAccountEmailAndSortsNewestFirst() {
        OrderServiceImpl orderService = new OrderServiceImpl(
                orderRepository, cartRepository, userService, foodRepository, driverSimulatorService, new ObjectMapper()) {
            @Override
            protected String createRazorpayOrder(String receipt, long amountInPaise) {
                return "rzp_order_email_test";
            }
        };
        ReflectionTestUtils.setField(orderService, "restaurantRepository", restaurantRepository);
        ReflectionTestUtils.setField(orderService, "userRepository", userRepository);
        ReflectionTestUtils.setField(orderService, "razorpayKeyId", "rzp_test_key");

        RestaurantEntity rest = RestaurantEntity.builder()
                .id("rest-1").name("Royal Kitchen").status("ACTIVE").open(true).deliveryFee(30.0).build();
        FoodEntity food = FoodEntity.builder()
                .id("f1").name("Biryani").price(200.0).available(true).restaurantId("rest-1").build();
        UserEntity user = UserEntity.builder().id("user-1").email("gagan@gmail.com").build();

        when(userService.findByUserId()).thenReturn("user-1");
        when(userRepository.findById("user-1")).thenReturn(Optional.of(user));
        when(foodRepository.findById("f1")).thenReturn(Optional.of(food));
        when(restaurantRepository.findById("rest-1")).thenReturn(Optional.of(rest));

        List<OrderEntity> saved = new ArrayList<>();
        when(orderRepository.save(any(OrderEntity.class))).thenAnswer(inv -> {
            OrderEntity o = inv.getArgument(0);
            if (o.getId() == null) {
                o.setId("ord-new");
                saved.add(o);
            }
            return o;
        });

        OrderRequest req = OrderRequest.builder()
                .email("other@gmail.com")
                .orderedItems(List.of(OrderItem.builder().foodId("f1").quantity(1).build()))
                .build();
        orderService.createPaymentOrder(req);

        assertEquals("gagan@gmail.com", saved.get(0).getAccountEmail());
        assertEquals("gagan@gmail.com", saved.get(0).getEmail());

        OrderEntity older = OrderEntity.builder()
                .id("ord-1").userId("user-1").email("old@test.com")
                .createdAt(Instant.parse("2026-12-14T10:00:00Z")).build();
        OrderEntity newer = OrderEntity.builder()
                .id("ord-2").userId("user-1").email("new@test.com")
                .createdAt(Instant.parse("2026-12-15T06:00:00Z")).build();
        when(orderRepository.findAll()).thenReturn(List.of(older, newer));

        List<OrderResponse> adminOrders = orderService.getOrdersOfAllUsers();
        assertEquals("ord-2", adminOrders.get(0).getId());
        assertEquals("ord-1", adminOrders.get(1).getId());
    }

    private String hmacSha256(String data, String secret) throws Exception {
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        return HexFormat.of().formatHex(mac.doFinal(data.getBytes(StandardCharsets.UTF_8)));
    }
}
