package in.masalabox.foodiesapi.controller;

import org.springframework.http.HttpStatus; 
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestPart;

import org.springframework.web.server.ResponseStatusException;

import org.springframework.web.multipart.MultipartFile;
import in.masalabox.foodiesapi.io.FoodRequest;
import java.util.List;

import java.util.Map;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import in.masalabox.foodiesapi.io.FoodResponse;
import in.masalabox.foodiesapi.service.FoodService;
import lombok.AllArgsConstructor;


@RestController
@RequestMapping("/api/foods")
@AllArgsConstructor
public class FoodController {

    private final FoodService foodService;

    @PostMapping
    public FoodResponse addFood(@RequestPart("food") String foodString,
                                @RequestPart("file") MultipartFile file) {
        return foodService.addFood(parseFoodRequest(foodString), file);
    }

    @PutMapping("/{id}")
    public FoodResponse updateFood(@PathVariable String id,
                                   @RequestPart("food") String foodString,
                                   @RequestPart(value = "file", required = false) MultipartFile file) {
        return foodService.updateFood(id, parseFoodRequest(foodString), file);
    }

    @PatchMapping("/{id}/availability")
    public FoodResponse updateAvailability(@PathVariable String id,
                                           @RequestBody Map<String, Boolean> body) {
        Boolean available = body.get("available");
        if (available == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Availability is required");
        }
        return foodService.updateAvailability(id, available);
    }

    private FoodRequest parseFoodRequest(String foodString) {
        try {
            return new ObjectMapper().readValue(foodString, FoodRequest.class);
        } catch (JsonProcessingException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid JSON format");
        }
    }

    @GetMapping
    public List<FoodResponse> readFoods(@RequestParam(required = false) String restaurantId){
        if (restaurantId != null && !restaurantId.isBlank()) {
            return foodService.readFoodsByRestaurant(restaurantId);
        }
        return foodService.readFoods();
    }

    @GetMapping("/{id}")
    public FoodResponse readFood(@PathVariable String id){
        return foodService.readFood(id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteFood(@PathVariable String id){
        foodService.deleteFood(id);
    }
}
