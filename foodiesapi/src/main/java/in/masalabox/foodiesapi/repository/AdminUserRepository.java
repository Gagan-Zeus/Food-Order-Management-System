package in.masalabox.foodiesapi.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import in.masalabox.foodiesapi.entity.AdminUser;

public interface AdminUserRepository extends MongoRepository<AdminUser, String> {

    Optional<AdminUser> findByEmail(String email);

    Optional<AdminUser> findFirstByEmailIgnoreCase(String email);

    List<AdminUser> findByRole(String role);

    List<AdminUser> findByRestaurantId(String restaurantId);
}
