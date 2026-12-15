package in.masalabox.foodiesapi.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import in.masalabox.foodiesapi.io.AssignPartnerRequest;
import in.masalabox.foodiesapi.io.CreateRestaurantAdminRequest;
import in.masalabox.foodiesapi.io.RestaurantResponse;
import in.masalabox.foodiesapi.io.SuperAdminOverviewResponse;
import in.masalabox.foodiesapi.service.RestaurantService;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/super-admin")
@RequiredArgsConstructor
public class SuperAdminController {

    private final RestaurantService restaurantService;

    @GetMapping("/overview")
    public SuperAdminOverviewResponse getOverview() {
        return restaurantService.getSuperAdminOverview();
    }

    @GetMapping("/restaurants")
    public List<RestaurantResponse> listAllRestaurants() {
        return restaurantService.getAllRestaurantsForSuperAdmin();
    }

    @PostMapping("/restaurants")
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurantResponse createRestaurant(@RequestBody CreateRestaurantAdminRequest request) {
        return restaurantService.createRestaurantWithAdmin(request);
    }

    @PostMapping("/restaurants/{id}/partner")
    @ResponseStatus(HttpStatus.CREATED)
    public RestaurantResponse assignPartner(@PathVariable String id,
                                            @RequestBody AssignPartnerRequest request) {
        return restaurantService.assignPartnerToRestaurant(id, request);
    }

    @PatchMapping("/restaurants/{id}/status")
    public RestaurantResponse updateRestaurantStatus(@PathVariable String id,
                                                     @RequestBody Map<String, String> body) {
        String status = body != null ? body.get("status") : null;
        if (status == null || status.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "status is required");
        }
        return restaurantService.updateRestaurantStatus(id, status);
    }

    @PatchMapping("/restaurants/{id}/commission")
    public RestaurantResponse updateRestaurantCommission(@PathVariable String id,
                                                         @RequestBody Map<String, Double> body) {
        Double commissionPercent = body != null ? body.get("commissionPercent") : null;
        if (commissionPercent == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "commissionPercent is required");
        }
        return restaurantService.updateRestaurantCommission(id, commissionPercent);
    }
}
