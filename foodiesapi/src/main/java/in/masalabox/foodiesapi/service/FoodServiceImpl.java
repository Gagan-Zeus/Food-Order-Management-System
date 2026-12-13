package in.masalabox.foodiesapi.service;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import in.masalabox.foodiesapi.entity.FoodEntity;
import in.masalabox.foodiesapi.io.FoodRequest;
import in.masalabox.foodiesapi.io.FoodResponse;
import in.masalabox.foodiesapi.repository.FoodRepository;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import java.io.IOException;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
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
            if (newImageUrl != null && oldImageUrl != null) {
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
        existingFood.setAvailable(available);
        return convertToResponse(foodRepository.save(existingFood));
    }

    private FoodResponse convertToResponse(FoodEntity entity){
        return FoodResponse.builder()
            .id(entity.getId())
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
        List<FoodEntity> databaseEntries = foodRepository.findAll();
        return databaseEntries.stream().map(object -> convertToResponse(object)).collect(Collectors.toList());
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
        DeleteObjectRequest deleteObjectRequest = DeleteObjectRequest.builder()
                .bucket(bucketName)
                .key(filename)
                .build();
        s3Client.deleteObject(deleteObjectRequest);
        return true;
    }


    @Override
    public void deleteFood(String id) {
        FoodResponse response = readFood(id);
        String imageUrl = response.getImageUrl();
        String filename = imageUrl.substring(imageUrl.lastIndexOf("/")+1);
        boolean isFileDeleted = deleteFile(filename);
        if(isFileDeleted){
            foodRepository.deleteById(response.getId());
        }

    }
}

//responsible for uploading files to S3 bucket