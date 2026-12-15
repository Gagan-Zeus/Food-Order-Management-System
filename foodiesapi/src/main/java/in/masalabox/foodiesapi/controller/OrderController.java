package in.masalabox.foodiesapi.controller;

import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import in.masalabox.foodiesapi.io.OrderRequest;
import in.masalabox.foodiesapi.io.OrderResponse;
import in.masalabox.foodiesapi.io.PaymentOrderResponse;
import in.masalabox.foodiesapi.io.PaymentVerificationRequest;
import in.masalabox.foodiesapi.io.PaymentStatusRequest;
import in.masalabox.foodiesapi.service.OrderService;
import lombok.AllArgsConstructor;

@RestController
@RequestMapping("/api/orders")
@AllArgsConstructor
public class OrderController {

    private final OrderService orderService;

    @PostMapping("/create-payment-order")
    public PaymentOrderResponse createPaymentOrder(@RequestBody OrderRequest request) {
        return orderService.createPaymentOrder(request);
    }

    @PostMapping("/confirm")
    public void confirmOrder(@RequestBody PaymentVerificationRequest request) {
        orderService.confirmOrderPayment(request);
    }

    @PostMapping("/cancel-payment")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updatePaymentStatus(@RequestBody PaymentStatusRequest request) {
        orderService.updatePaymentStatus(request);
    }
   

    @GetMapping
    public List<OrderResponse> getOrders(){
        return orderService.getUserOrders();
    }

    @GetMapping("/{orderId}")
    public OrderResponse getOrder(@PathVariable String orderId) {
        return orderService.getOrderById(orderId);
    }

    @DeleteMapping("/{orderId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteOrder(@PathVariable String orderId){
        orderService.removeOrder(orderId);
    }

    //admin panel (scoped by restaurant for RESTAURANT_ADMIN, all/filtered for SUPER_ADMIN)
    @GetMapping("/all")
    public List<OrderResponse> getOrdersOfAllUsers(@RequestParam(required = false) String restaurantId){
        return orderService.getOrdersOfAllUsers(restaurantId);
    }

    //admin panel
    @PatchMapping("/status/{orderId}")
    public void updateOrderStatus(@PathVariable String orderId, @RequestBody Map<String, String> body) {
        String status = body.get("status"); 
        orderService.updateOrderStatus(orderId, status);
    }
}
