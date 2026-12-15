package in.masalabox.foodiesapi.entity;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import in.masalabox.foodiesapi.io.OrderItem;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Document(collection = "orders")
@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class OrderEntity {
    @Id
    private String id;
    @Indexed
    private String userId;
    @Indexed
    private String checkoutGroupId;
    @Indexed
    private String restaurantId;
    private String restaurantName;
    private String userAddress;
    private String phoneNumber;
    private String email;
    private String accountEmail;
    private List<OrderItem> orderedItems;
    private double subtotal;
    private double taxAmount;
    private double deliveryFee;
    private double amount;
    private double platformCommission;
    private double restaurantPayout;
    private String paymentStatus;
    @Indexed
    private String razorpayOrderId;
    private String razorpayPaymentId;
    private String orderStatus;
    private Instant createdAt;

}
