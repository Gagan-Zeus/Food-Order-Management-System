package in.masalabox.foodiesapi.io;

import java.time.Instant;
import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderResponse {
    private String id;
    private String userId;
    private String checkoutGroupId;
    private String restaurantId;
    private String restaurantName;
    private String userAddress;
    private String phoneNumber;
    private String email;
    private String accountEmail;
    private double subtotal;
    private double taxAmount;
    private double deliveryFee;
    private double amount;
    private double platformCommission;
    private double restaurantPayout;
    private String paymentStatus;
    private String orderStatus;
    private List<OrderItem> orderedItems;
    private Instant createdAt;

}
