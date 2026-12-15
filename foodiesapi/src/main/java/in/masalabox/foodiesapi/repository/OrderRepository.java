package in.masalabox.foodiesapi.repository;

import java.util.List;

import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import in.masalabox.foodiesapi.entity.OrderEntity;


@Repository
public interface OrderRepository extends MongoRepository<OrderEntity, String>{

    List<OrderEntity> findByUserId(String userId);
    List<OrderEntity> findByRestaurantId(String restaurantId);
    List<OrderEntity> findByRazorpayOrderId(String razorpayOrderId);
    List<OrderEntity> findByCheckoutGroupId(String checkoutGroupId);
}
