package in.masalabox.foodiesapi;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import in.masalabox.foodiesapi.controller.FoodController;
import in.masalabox.foodiesapi.io.FoodResponse;
import in.masalabox.foodiesapi.service.FoodService;

@ExtendWith(MockitoExtension.class)
class FoodControllerTests {

    @Mock
    private FoodService foodService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.standaloneSetup(new FoodController(foodService)).build();
    }

    @Test
    void updateFoodAcceptsMultipartDetailsWithoutAnImage() throws Exception {
        MockMultipartFile food = new MockMultipartFile("food", "", MediaType.APPLICATION_JSON_VALUE,
                "{\"name\":\"Updated biryani\",\"description\":\"Fresh\",\"price\":325,\"category\":\"Biryani\",\"available\":true}"
                        .getBytes());
        when(foodService.updateFood(eq("food-1"), any(), isNull())).thenReturn(response());

        mockMvc.perform(multipart(HttpMethod.PUT, "/api/foods/food-1").file(food))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Updated biryani"))
                .andExpect(jsonPath("$.price").value(325.00))
                .andExpect(jsonPath("$.available").value(true));

        verify(foodService).updateFood(eq("food-1"), any(), isNull());
    }

    @Test
    void updateAvailabilityAcceptsBooleanRequest() throws Exception {
        FoodResponse unavailable = response();
        unavailable.setAvailable(false);
        when(foodService.updateAvailability("food-1", false)).thenReturn(unavailable);

        mockMvc.perform(patch("/api/foods/food-1/availability")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"available\":false}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(false));
    }

    @Test
    void missingAvailabilityReturnsBadRequest() throws Exception {
        mockMvc.perform(patch("/api/foods/food-1/availability")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    private FoodResponse response() {
        return FoodResponse.builder()
                .id("food-1")
                .name("Updated biryani")
                .description("Fresh")
                .price(325.00)
                .category("Biryani")
                .available(true)
                .build();
    }
}
