package in.masalabox.foodiesapi.service;

import java.util.List;

import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.io.AssignPartnerRequest;
import in.masalabox.foodiesapi.io.CreateRestaurantAdminRequest;
import in.masalabox.foodiesapi.io.RestaurantRequest;
import in.masalabox.foodiesapi.io.RestaurantResponse;
import in.masalabox.foodiesapi.io.SuperAdminOverviewResponse;

public interface RestaurantService {

    List<RestaurantResponse> getActiveRestaurants();

    RestaurantResponse getPublicRestaurantById(String id);

    RestaurantEntity getRestaurantEntity(String id);

    RestaurantResponse getMyRestaurant();

    RestaurantResponse updateMyRestaurant(RestaurantRequest request);

    List<RestaurantResponse> getAllRestaurantsForSuperAdmin();

    RestaurantResponse createRestaurantWithAdmin(CreateRestaurantAdminRequest request);

    RestaurantResponse assignPartnerToRestaurant(String id, AssignPartnerRequest request);

    RestaurantResponse updateRestaurantStatus(String id, String status);

    RestaurantResponse updateRestaurantCommission(String id, double commissionPercent);

    SuperAdminOverviewResponse getSuperAdminOverview();
}
