package in.masalabox.foodiesapi.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import in.masalabox.foodiesapi.entity.RestaurantEntity;

@Repository
public interface RestaurantRepository extends MongoRepository<RestaurantEntity, String> {

    Optional<RestaurantEntity> findBySlug(String slug);

    List<RestaurantEntity> findByStatus(String status);
}
