package in.masalabox.foodiesapi.io;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class FoodRequest {


    private String name;
    private String description;
    private double price;
    private String category;
    private Boolean available;
    private String restaurantId;

    public FoodRequest(String name, String description, double price, String category, Boolean available) {
        this.name = name;
        this.description = description;
        this.price = price;
        this.category = category;
        this.available = available;
    }
}
