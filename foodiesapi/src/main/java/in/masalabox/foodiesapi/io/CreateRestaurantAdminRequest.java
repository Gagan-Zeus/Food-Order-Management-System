package in.masalabox.foodiesapi.io;

import java.util.List;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
public class CreateRestaurantAdminRequest {
    private String ownerName;
    private String ownerEmail;
    private String ownerPassword;

    private String restaurantName;
    private String description;
    private List<String> cuisineTypes;
    private String address;
    private String city;
    private String state;
    private String zip;
    private Double latitude;
    private Double longitude;
    private String phone;
    private String restaurantEmail;
    private String openTime;
    private String closeTime;
    private Double deliveryFee;
    private Integer estimatedPrepMinutes;
    private Double commissionPercent;
}
