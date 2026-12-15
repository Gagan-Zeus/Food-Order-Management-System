package in.masalabox.foodiesapi.service;

import in.masalabox.foodiesapi.entity.OrderEntity;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.io.DriverLocation;
import in.masalabox.foodiesapi.repository.OrderRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import lombok.RequiredArgsConstructor;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DriverSimulatorService {
    private final SimpMessagingTemplate messagingTemplate;
    private final OrderRepository orderRepository;

    @Autowired(required = false)
    private RestaurantRepository restaurantRepository;

    @Async
    public void startDeliverySimulation(String orderId) {
        double originLat = 22.5726;
        double originLng = 88.3639;

        OrderEntity orderEntity = orderRepository.findById(orderId).orElse(null);
        if (orderEntity != null && orderEntity.getRestaurantId() != null && restaurantRepository != null) {
            RestaurantEntity restaurant = restaurantRepository.findById(orderEntity.getRestaurantId()).orElse(null);
            if (restaurant != null && restaurant.getLatitude() != 0 && restaurant.getLongitude() != 0) {
                originLat = restaurant.getLatitude();
                originLng = restaurant.getLongitude();
            }
        }

        double[][] route = new double[11][2];
        double targetLat = originLat + 0.065;
        double targetLng = originLng - 0.055;
        for (int idx = 0; idx < route.length; idx++) {
            double t = idx / (double) (route.length - 1);
            route[idx][0] = originLat + (targetLat - originLat) * t;
            route[idx][1] = originLng + (targetLng - originLng) * t;
        }

        int microSteps = 20;
        for (int i = 0; i < route.length - 1; i++) {
            double startLat = route[i][0];
            double startLng = route[i][1];
            double endLat = route[i + 1][0];
            double endLng = route[i + 1][1];

            double latStep = (endLat - startLat) / microSteps;
            double lngStep = (endLng - startLng) / microSteps;
            double currentLat = startLat;
            double currentLng = startLng;

            for (int j = 0; j < microSteps; j++) {
                DriverLocation loc = new DriverLocation(orderId, currentLat, currentLng, "MOVING");
                messagingTemplate.convertAndSend("/topic/delivery/" + orderId, loc);
                currentLat += latStep;
                currentLng += lngStep;

                try {
                    Thread.sleep(500);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }

        double[] finalPoint = route[route.length - 1];
        orderRepository.findById(orderId).ifPresent(order -> {
            order.setOrderStatus("Delivered");
            orderRepository.save(order);
        });

        DriverLocation completed = new DriverLocation(orderId, finalPoint[0], finalPoint[1], "COMPLETED");
        messagingTemplate.convertAndSend("/topic/delivery/" + orderId, completed);
    }
}
