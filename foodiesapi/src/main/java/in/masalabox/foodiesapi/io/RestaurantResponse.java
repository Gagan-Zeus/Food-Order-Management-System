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
public class RestaurantResponse {
    private String id;
    private String name;
    private String slug;
    private String description;
    private List<String> cuisineTypes;
    private String logoUrl;
    private String address;
    private String city;
    private String state;
    private String zip;
    private double latitude;
    private double longitude;
    private String phone;
    private String email;
    private String openTime;
    private String closeTime;
    private boolean open;
    private String status;
    private double commissionPercent;
    private double deliveryFee;
    private int estimatedPrepMinutes;
    private String ownerEmail;
    private long menuItemCount;
    private long orderCount;
    private double totalRevenue;
    private Instant createdAt;
}
