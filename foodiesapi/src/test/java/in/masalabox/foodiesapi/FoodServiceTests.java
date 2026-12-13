package in.masalabox.foodiesapi;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;
import org.springframework.mock.web.MockMultipartFile;

import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.io.FoodRequest;
import in.masalabox.foodiesapi.io.FoodResponse;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.service.FoodServiceImpl;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.http.SdkHttpResponse;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;

@ExtendWith(MockitoExtension.class)
class FoodServiceTests {

    @Mock
    private FoodRepository foodRepository;

    @Mock
    private S3Client s3Client;

    @InjectMocks
    private FoodServiceImpl foodService;

    @Test
    void updateFoodChangesDetailsAndKeepsExistingImage() {
        FoodEntity existingFood = food("food-1", true);
        FoodRequest request = request("Updated biryani", 325.00, null);
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(existingFood));
        when(foodRepository.save(existingFood)).thenReturn(existingFood);

        FoodResponse response = foodService.updateFood("food-1", request, null);

        assertEquals("Updated biryani", response.getName());
        assertEquals(325.00, response.getPrice());
        assertEquals("Updated description", response.getDescription());
        assertEquals(existingFood.getImageUrl(), response.getImageUrl());
        assertTrue(response.isAvailable());
        verify(s3Client, never()).putObject(org.mockito.ArgumentMatchers.any(PutObjectRequest.class),
                org.mockito.ArgumentMatchers.any(RequestBody.class));
    }

    @Test
    void updateFoodPreservesAvailabilityWhenRequestOmitsIt() {
        FoodEntity existingFood = food("food-1", false);
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(existingFood));
        when(foodRepository.save(existingFood)).thenReturn(existingFood);

        FoodResponse response = foodService.updateFood("food-1", request("Biryani", 299.00, null), null);

        assertFalse(response.isAvailable());
    }

    @Test
    void updateAvailabilityTogglesFoodWithoutReplacingDetails() {
        FoodEntity existingFood = food("food-1", true);
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(existingFood));
        when(foodRepository.save(existingFood)).thenReturn(existingFood);

        FoodResponse response = foodService.updateAvailability("food-1", false);

        assertFalse(response.isAvailable());
        assertEquals("Biryani", response.getName());
        assertEquals(299.00, response.getPrice());
    }

    @Test
    void addFoodDefaultsToAvailableWhenAvailabilityIsOmitted() {
        MockMultipartFile image = new MockMultipartFile(
                "file", "biryani.jpg", "image/jpeg", new byte[] { 1 });
        PutObjectResponse uploadResponse = org.mockito.Mockito.mock(PutObjectResponse.class);
        SdkHttpResponse httpResponse = SdkHttpResponse.builder().statusCode(200).build();
        when(uploadResponse.sdkHttpResponse()).thenReturn(httpResponse);
        when(s3Client.putObject(org.mockito.ArgumentMatchers.any(PutObjectRequest.class),
                org.mockito.ArgumentMatchers.any(RequestBody.class))).thenReturn(uploadResponse);
        when(foodRepository.save(org.mockito.ArgumentMatchers.any(FoodEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        FoodResponse response = foodService.addFood(request("Biryani", 299.00, null), image);

        assertTrue(response.isAvailable());
    }

    @Test
    void failedImageReplacementDoesNotDeleteThePreviousImage() {
        FoodEntity existingFood = food("food-1", true);
        existingFood.setImageUrl("https://bucket.s3.amazonaws.com/old-image.jpg");
        MockMultipartFile image = new MockMultipartFile(
                "file", "new-biryani.jpg", "image/jpeg", new byte[] { 1 });
        PutObjectResponse uploadResponse = org.mockito.Mockito.mock(PutObjectResponse.class);
        SdkHttpResponse httpResponse = SdkHttpResponse.builder().statusCode(200).build();
        when(uploadResponse.sdkHttpResponse()).thenReturn(httpResponse);
        when(s3Client.putObject(org.mockito.ArgumentMatchers.any(PutObjectRequest.class),
                org.mockito.ArgumentMatchers.any(RequestBody.class))).thenReturn(uploadResponse);
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(existingFood));
        when(foodRepository.save(existingFood)).thenThrow(new RuntimeException("Database unavailable"));

        org.junit.jupiter.api.Assertions.assertThrows(RuntimeException.class,
                () -> foodService.updateFood("food-1", request("Biryani", 299.00, true), image));

        verify(s3Client, never()).deleteObject(org.mockito.ArgumentMatchers.argThat(
                (DeleteObjectRequest request) -> "old-image.jpg".equals(request.key())));
    }

    @Test
    void legacyFoodWithoutAvailabilityFieldDefaultsToAvailable() {
        com.mongodb.client.MongoClient mongoClient = org.mockito.Mockito.mock(com.mongodb.client.MongoClient.class);
        MongoTemplate mongoTemplate = new MongoTemplate(new SimpleMongoClientDatabaseFactory(mongoClient, "test"));

        FoodEntity legacyFood = mongoTemplate.getConverter().read(
                FoodEntity.class,
                new org.bson.Document("_id", "legacy-food").append("name", "Biryani"));

        assertTrue(legacyFood.isAvailable());
    }

    @Test
    void replacingImageDeletesThePreviousS3ObjectAfterSaving() {
        FoodEntity existingFood = food("food-1", true);
        existingFood.setImageUrl("https://bucket.s3.amazonaws.com/old-image.jpg");
        MockMultipartFile image = new MockMultipartFile(
                "file", "new-biryani.jpg", "image/jpeg", new byte[] { 1 });
        PutObjectResponse uploadResponse = org.mockito.Mockito.mock(PutObjectResponse.class);
        SdkHttpResponse httpResponse = SdkHttpResponse.builder().statusCode(200).build();
        when(uploadResponse.sdkHttpResponse()).thenReturn(httpResponse);
        when(s3Client.putObject(org.mockito.ArgumentMatchers.any(PutObjectRequest.class),
                org.mockito.ArgumentMatchers.any(RequestBody.class))).thenReturn(uploadResponse);
        when(foodRepository.findById("food-1")).thenReturn(Optional.of(existingFood));
        when(foodRepository.save(existingFood)).thenReturn(existingFood);

        FoodResponse response = foodService.updateFood("food-1", request("Biryani", 299.00, true), image);

        assertTrue(response.getImageUrl().endsWith(".jpg"));
        verify(s3Client).deleteObject(org.mockito.ArgumentMatchers.argThat(
                (DeleteObjectRequest request) -> "old-image.jpg".equals(request.key())));
    }

    private FoodEntity food(String id, boolean available) {
        return FoodEntity.builder()
                .id(id)
                .name("Biryani")
                .description("Description")
                .category("Biryani")
                .price(299.00)
                .imageUrl("https://bucket.s3.amazonaws.com/image.jpg")
                .available(available)
                .build();
    }

    private FoodRequest request(String name, double price, Boolean available) {
        return new FoodRequest(name, "Updated description", price, "Biryani", available);
    }
}
