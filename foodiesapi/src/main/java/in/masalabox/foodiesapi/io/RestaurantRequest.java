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
public class RestaurantRequest {
    private String name;
    private String description;
    private List<String> cuisineTypes;
    private String logoUrl;
    private String address;
    private String city;
    private String state;
    private String zip;
    private Double latitude;
    private Double longitude;
    private String phone;
    private String email;
    private String openTime;
    private String closeTime;
    private Boolean open;
    private Double deliveryFee;
    private Integer estimatedPrepMinutes;
}
