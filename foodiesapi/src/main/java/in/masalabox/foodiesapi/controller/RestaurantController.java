package in.masalabox.foodiesapi.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import in.masalabox.foodiesapi.io.FoodResponse;
import in.masalabox.foodiesapi.io.RestaurantRequest;
import in.masalabox.foodiesapi.io.RestaurantResponse;
import in.masalabox.foodiesapi.service.FoodService;
import in.masalabox.foodiesapi.service.RestaurantService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class RestaurantController {

    private final RestaurantService restaurantService;
    private final FoodService foodService;

    @GetMapping("/restaurants")
    public List<RestaurantResponse> getActiveRestaurants() {
        return restaurantService.getActiveRestaurants();
    }

    @GetMapping("/restaurants/{id}")
    public RestaurantResponse getRestaurant(@PathVariable String id) {
        return restaurantService.getPublicRestaurantById(id);
    }

    @GetMapping("/restaurants/{id}/foods")
    public List<FoodResponse> getRestaurantFoods(@PathVariable String id) {
        restaurantService.getPublicRestaurantById(id);
        return foodService.readFoodsByRestaurant(id);
    }

    @GetMapping("/restaurant/me")
    public RestaurantResponse getMyRestaurant() {
        return restaurantService.getMyRestaurant();
    }

    @PutMapping("/restaurant/me")
    public RestaurantResponse updateMyRestaurant(@RequestBody RestaurantRequest request) {
        return restaurantService.updateMyRestaurant(request);
    }

    @GetMapping("/restaurant/me/foods")
    public List<FoodResponse> getMyRestaurantFoods() {
        return foodService.readMyRestaurantFoods();
    }
}
