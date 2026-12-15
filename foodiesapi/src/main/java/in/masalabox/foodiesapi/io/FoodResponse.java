package in.masalabox.foodiesapi.io;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder

public class FoodResponse {

    private String id;
    private String restaurantId;
    private String restaurantName;
    private String name;
    private String description;
    private String imageUrl;
    private double price;
    private String category;
    private boolean available;

}
