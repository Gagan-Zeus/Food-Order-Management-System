package in.masalabox.foodiesapi.service;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import in.masalabox.foodiesapi.io.FoodRequest;
import in.masalabox.foodiesapi.io.FoodResponse;

public interface FoodService {

    String uploadFile(MultipartFile file);

    FoodResponse addFood(FoodRequest request, MultipartFile file);

    FoodResponse updateFood(String id, FoodRequest request, MultipartFile file);

    FoodResponse updateAvailability(String id, boolean available);

    List<FoodResponse> readFoods();

    List<FoodResponse> readFoodsByRestaurant(String restaurantId);

    List<FoodResponse> readMyRestaurantFoods();

    FoodResponse readFood(String id);

    boolean deleteFile(String filename);

    void deleteFood(String id);

}
