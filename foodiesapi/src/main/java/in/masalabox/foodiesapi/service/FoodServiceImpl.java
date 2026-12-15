package in.masalabox.foodiesapi.service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import in.masalabox.foodiesapi.entity.AdminUser;
import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.io.FoodRequest;
import in.masalabox.foodiesapi.io.FoodResponse;
import in.masalabox.foodiesapi.repository.AdminUserRepository;
import in.masalabox.foodiesapi.repository.FoodRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;

import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import org.springframework.util.StringUtils; 



@Service
public class FoodServiceImpl implements FoodService {

    @Autowired
    private S3Client s3Client;
    @Autowired
    private FoodRepository foodRepository;
    @Autowired(required = false)
    private RestaurantRepository restaurantRepository;
    @Autowired(required = false)
    private AdminUserRepository adminUserRepository;
    @Autowired(required = false)
    private AuthenticationFacade authenticationFacade;

    @Value("${aws.s3.bucket.name}")
    private String bucketName;

    @Override
    public String uploadFile(MultipartFile file) {
        
    if (file == null || file.isEmpty()) {
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "File is empty or null");
    }

    
    String filenameExtension = StringUtils.getFilenameExtension(file.getOriginalFilename());

    
    String key;
    if (filenameExtension == null || filenameExtension.isEmpty()) {
        key = UUID.randomUUID().toString(); // Use just UUID if no extension
    } else {
        key = UUID.randomUUID().toString() + "." + filenameExtension;
    }
        try{
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(key)
                    .acl("public-read")
                    .contentType(file.getContentType())
                    .build();
            PutObjectResponse response = s3Client.putObject(putObjectRequest,RequestBody.fromBytes(file.getBytes()));

            if(response.sdkHttpResponse().isSuccessful()){
                return "https://" + bucketName + ".s3.amazonaws.com/" + key;
            }else{
                throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Failed to upload the file");
            }
        }catch (IOException ex){
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "An error occured while uploading the file");

        }
    }


    @Override
    public FoodResponse addFood(FoodRequest request, MultipartFile file) {
        FoodEntity newFoodEntity = convertToEntity(request);
        AdminUser admin = resolveCurrentAdmin();
        if (admin != null && !"SUPER_ADMIN".equalsIgnoreCase(admin.getRole())) {
            if (admin.getRestaurantId() == null || admin.getRestaurantId().isBlank()) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "No restaurant assigned to this admin account");
            }
            RestaurantEntity restaurant = getRestaurantOrThrow(admin.getRestaurantId());
            if (!"ACTIVE".equalsIgnoreCase(restaurant.getStatus())) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Your restaurant is currently suspended");
            }
            newFoodEntity.setRestaurantId(restaurant.getId());
            newFoodEntity.setRestaurantName(restaurant.getName());
        } else if (request.getRestaurantId() != null && !request.getRestaurantId().isBlank()) {
            RestaurantEntity restaurant = getRestaurantOrThrow(request.getRestaurantId());
            newFoodEntity.setRestaurantId(restaurant.getId());
            newFoodEntity.setRestaurantName(restaurant.getName());
        }
        String imageUrl = uploadFile(file);
        newFoodEntity.setImageUrl(imageUrl);
        newFoodEntity = foodRepository.save(newFoodEntity);
        return convertToResponse(newFoodEntity);

    }
    private FoodEntity convertToEntity(FoodRequest request){
        return FoodEntity.builder()
            .name(request.getName())
            .description(request.getDescription())
            .price(request.getPrice())
            .category(request.getCategory())
            .available(request.getAvailable() == null || request.getAvailable())
            .build();
    }

    @Override
    public FoodResponse updateFood(String id, FoodRequest request, MultipartFile file) {
        FoodEntity existingFood = getFoodEntity(id);
        enforceFoodOwnership(existingFood);
        String oldImageUrl = existingFood.getImageUrl();
        String newImageUrl = null;

        if (file != null && !file.isEmpty()) {
            newImageUrl = uploadFile(file);
        }

        try {
            existingFood.setName(request.getName());
            existingFood.setDescription(request.getDescription());
            existingFood.setPrice(request.getPrice());
            existingFood.setCategory(request.getCategory());
            if (request.getAvailable() != null) {
                existingFood.setAvailable(request.getAvailable());
            }
            if (newImageUrl != null) {
                existingFood.setImageUrl(newImageUrl);
            }
            FoodResponse response = convertToResponse(foodRepository.save(existingFood));
            if (newImageUrl != null && oldImageUrl != null && isOwnS3Url(oldImageUrl)) {
                deleteFile(oldImageUrl.substring(oldImageUrl.lastIndexOf("/") + 1));
            }
            return response;
        } catch (RuntimeException exception) {
            if (newImageUrl != null) {
                deleteFile(newImageUrl.substring(newImageUrl.lastIndexOf("/") + 1));
            }
            throw exception;
        }
    }

    @Override
    public FoodResponse updateAvailability(String id, boolean available) {
        FoodEntity existingFood = getFoodEntity(id);
        enforceFoodOwnership(existingFood);
        existingFood.setAvailable(available);
        return convertToResponse(foodRepository.save(existingFood));
    }

    private FoodResponse convertToResponse(FoodEntity entity) {
        return convertToResponse(entity, null);
    }

    private FoodResponse convertToResponse(FoodEntity entity, Map<String, String> restaurantNamesById) {
        String restaurantName = entity.getRestaurantName();
        if (entity.getRestaurantId() != null) {
            if (restaurantNamesById != null) {
                restaurantName = restaurantNamesById.getOrDefault(entity.getRestaurantId(), restaurantName);
            } else if (restaurantRepository != null) {
                restaurantName = restaurantRepository.findById(entity.getRestaurantId())
                        .map(RestaurantEntity::getName)
                        .orElse(restaurantName);
            }
        }
        return FoodResponse.builder()
            .id(entity.getId())
            .restaurantId(entity.getRestaurantId())
            .restaurantName(restaurantName)
            .name(entity.getName())
            .description(entity.getDescription())
            .imageUrl(entity.getImageUrl())
            .price(entity.getPrice())
            .category(entity.getCategory())
            .available(entity.isAvailable())
            .build();
    }


    @Override
    public List<FoodResponse> readFoods() {
        if (restaurantRepository != null) {
            List<RestaurantEntity> activeRestaurants = restaurantRepository.findByStatus("ACTIVE");
            Map<String, String> activeNamesById = activeRestaurants.stream()
                    .collect(Collectors.toMap(
                            RestaurantEntity::getId,
                            RestaurantEntity::getName,
                            (first, second) -> first));
            Set<String> activeIds = activeNamesById.keySet();
            if (!activeIds.isEmpty()) {
                return foodRepository.findAll().stream()
                        .filter(food -> food.getRestaurantId() == null || activeIds.contains(food.getRestaurantId()))
                        .map(food -> convertToResponse(food, activeNamesById))
                        .collect(Collectors.toList());
            }
        }
        return foodRepository.findAll().stream()
                .map(food -> convertToResponse(food, Collections.emptyMap()))
                .collect(Collectors.toList());
    }

    @Override
    public List<FoodResponse> readFoodsByRestaurant(String restaurantId) {
        Map<String, String> namesById = Collections.emptyMap();
        if (restaurantRepository != null && restaurantId != null) {
            namesById = restaurantRepository.findById(restaurantId)
                    .map(restaurant -> Map.of(restaurant.getId(), restaurant.getName()))
                    .orElse(Collections.emptyMap());
        }
        final Map<String, String> resolvedNames = namesById;
        return foodRepository.findByRestaurantId(restaurantId).stream()
                .map(food -> convertToResponse(food, resolvedNames))
                .collect(Collectors.toList());
    }

    @Override
    public List<FoodResponse> readMyRestaurantFoods() {
        AdminUser admin = resolveCurrentAdmin();
        if (admin == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Admin authentication required");
        }
        if ("SUPER_ADMIN".equalsIgnoreCase(admin.getRole())) {
            Map<String, String> allNamesById = restaurantRepository != null
                    ? restaurantRepository.findAll().stream()
                            .collect(Collectors.toMap(
                                    RestaurantEntity::getId,
                                    RestaurantEntity::getName,
                                    (first, second) -> first))
                    : Collections.emptyMap();
            return foodRepository.findAll().stream()
                    .map(food -> convertToResponse(food, allNamesById))
                    .collect(Collectors.toList());
        }
        if (admin.getRestaurantId() == null || admin.getRestaurantId().isBlank()) {
            return List.of();
        }
        return readFoodsByRestaurant(admin.getRestaurantId());
    }


    @Override
    public FoodResponse readFood(String id) {
        return convertToResponse(getFoodEntity(id));
    }

    private FoodEntity getFoodEntity(String id) {
        return foodRepository.findById(id).orElseThrow(
                () -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Food not found for the id: " + id));
    }


    @Override
    public boolean deleteFile(String filename) {
        if (filename == null || filename.isBlank()) {
            return false;
        }
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(filename)
                .build();
        s3Client.deleteObject(deleteObjectRequest);
        return true;
    }


    @Override
    public void deleteFood(String id) {
        FoodEntity food = getFoodEntity(id);
        enforceFoodOwnership(food);
        String imageUrl = food.getImageUrl();
        if (imageUrl != null && isOwnS3Url(imageUrl)) {
            String filename = imageUrl.substring(imageUrl.lastIndexOf("/") + 1);
            deleteFile(filename);
        }
        foodRepository.deleteById(food.getId());
    }

    private boolean isOwnS3Url(String imageUrl) {
        if (bucketName != null && !bucketName.isBlank()) {
            return imageUrl.contains(bucketName + ".s3");
        }
        return imageUrl.contains(".s3.");
    }

    private RestaurantEntity getRestaurantOrThrow(String restaurantId) {
        if (restaurantRepository == null) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Restaurant repository unavailable");
        }
        return restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Restaurant not found"));
    }

    private AdminUser resolveCurrentAdmin() {
        if (authenticationFacade == null) {
            return null;
        }
        Authentication auth = authenticationFacade.getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            return null;
        }
        if (auth.getPrincipal() instanceof AdminUser adminUser) {
            return adminUser;
        }
        if (adminUserRepository != null) {
            return adminUserRepository.findFirstByEmailIgnoreCase(auth.getName()).orElse(null);
        }
        return null;
    }

    private void enforceFoodOwnership(FoodEntity food) {
        AdminUser admin = resolveCurrentAdmin();
        if (admin == null || "SUPER_ADMIN".equalsIgnoreCase(admin.getRole())) {
            return;
        }
        if (admin.getRestaurantId() == null || !admin.getRestaurantId().equals(food.getRestaurantId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only manage menu items for your own restaurant");
        }
    }
}