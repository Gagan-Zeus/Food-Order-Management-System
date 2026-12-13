package in.masalabox.foodiesapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import in.masalabox.foodiesapi.entity.CartEntity;
import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.io.CartRequest;
import in.masalabox.foodiesapi.repository.CartRepository;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.service.CartServiceImpl;
import in.masalabox.foodiesapi.service.userService;

@ExtendWith(MockitoExtension.class)
class CartServiceAvailabilityTests {

    @Mock
    private CartRepository cartRepository;

    @Mock
    private userService userService;

    @Mock
    private FoodRepository foodRepository;

    @InjectMocks
    private CartServiceImpl cartService;

    @Test
    void unavailableFoodCannotBeAddedToCart() {
        FoodEntity food = FoodEntity.builder().id("food-1").name("Biryani").available(false).build();
        CartRequest request = new CartRequest();
        request.setFoodId("food-1");
        request.setQuantity(1);
        when(userService.findByUserId()).thenReturn("user-1");
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(food));

        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> cartService.addToCart(request));

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(cartRepository, never()).save(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void availableFoodCanBeAddedToCart() {
        FoodEntity food = FoodEntity.builder().id("food-1").name("Biryani").available(true).build();
        CartEntity cart = new CartEntity("user-1", new HashMap<>());
        CartRequest request = new CartRequest();
        request.setFoodId("food-1");
        request.setQuantity(2);
        when(userService.findByUserId()).thenReturn("user-1");
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(food));
        when(cartRepository.findByUserId("user-1")).thenReturn(List.of(cart));
        when(cartRepository.save(cart)).thenReturn(cart);

        cartService.addToCart(request);

        assertEquals(2, cart.getItems().get("food-1"));
        verify(cartRepository).save(cart);
    }
}
