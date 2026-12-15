package in.masalabox.foodiesapi.repository;

import java.util.Collection;
import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import in.masalabox.foodiesapi.entity.FoodEntity;

@Repository
public interface FoodRepository extends MongoRepository<FoodEntity, String> {

    List<FoodEntity> findByRestaurantId(String restaurantId);

    List<FoodEntity> findByRestaurantIdIn(Collection<String> restaurantIds);

    long countByRestaurantId(String restaurantId);
}
