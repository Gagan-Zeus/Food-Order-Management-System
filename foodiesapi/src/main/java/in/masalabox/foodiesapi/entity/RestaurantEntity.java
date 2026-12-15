package in.masalabox.foodiesapi.entity;

import java.time.Instant;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@AllArgsConstructor
@NoArgsConstructor
@Document(collection = "restaurants")
public class RestaurantEntity {

    @Id
    private String id;

    private String name;

    @Indexed(unique = true)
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

    @Builder.Default
    private boolean open = true;

    @Builder.Default
    private String status = "ACTIVE"; // ACTIVE | SUSPENDED

    @Builder.Default
    private double commissionPercent = 15.0;

    @Builder.Default
    private double deliveryFee = 25.0;

    @Builder.Default
    private int estimatedPrepMinutes = 25;

    private String ownerAdminId;
    private Instant createdAt;
    private Instant updatedAt;
}
