package in.masalabox.foodiesapi.service;

import in.masalabox.foodiesapi.entity.AdminUser;
import in.masalabox.foodiesapi.entity.RestaurantEntity;
import in.masalabox.foodiesapi.io.AuthenticationRequest;
import in.masalabox.foodiesapi.io.AuthenticationResponse;
import in.masalabox.foodiesapi.repository.AdminUserRepository;
import in.masalabox.foodiesapi.repository.RestaurantRepository;
import in.masalabox.foodiesapi.util.JwtUtil;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminAuthService {

    @Autowired
    private AdminUserRepository adminUserRepository;

    @Autowired
    private RestaurantRepository restaurantRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtUtil jwtUtil;

    /**
     * Public self-registration is disabled; restaurant accounts are created only by Super Admin.
     */
    public AdminUser createRestaurantAdmin(String name, String email, String rawPassword, String restaurantId) {
        String normalizedEmail = email == null ? "" : email.trim().toLowerCase();
        if (normalizedEmail.isEmpty() || rawPassword == null || rawPassword.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Admin email and password are required");
        }
        if (adminUserRepository.findFirstByEmailIgnoreCase(normalizedEmail).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered as an Admin.");
        }

        AdminUser newAdmin = new AdminUser(
                name != null ? name.trim() : "",
                normalizedEmail,
                passwordEncoder.encode(rawPassword),
                "RESTAURANT_ADMIN",
                restaurantId
        );
        return adminUserRepository.save(newAdmin);
    }

    /**
     * Authenticates an AdminUser (SUPER_ADMIN or RESTAURANT_ADMIN) directly against adminUsers.
     */
    public AuthenticationResponse loginAdmin(AuthenticationRequest request) {
        if (request == null || request.getEmail() == null || request.getPassword() == null) {
            throw new BadCredentialsException("Email and password are required");
        }
        String normalizedEmail = request.getEmail().trim().toLowerCase();
        AdminUser adminUser = adminUserRepository.findFirstByEmailIgnoreCase(normalizedEmail)
                .orElseThrow(() -> new UsernameNotFoundException("Admin not found with email: " + normalizedEmail));

        if (!passwordEncoder.matches(request.getPassword(), adminUser.getPassword())) {
            throw new BadCredentialsException("Invalid admin credentials");
        }

        if (!adminUser.isEnabled()) {
            throw new DisabledException("Your restaurant account is currently suspended.");
        }

        String effectiveRole = (adminUser.getRole() == null || adminUser.getRole().isBlank() || "ADMIN".equals(adminUser.getRole()))
                ? "RESTAURANT_ADMIN"
                : adminUser.getRole();

        String restaurantName = null;
        if ("RESTAURANT_ADMIN".equals(effectiveRole) && adminUser.getRestaurantId() != null) {
            RestaurantEntity restaurant = restaurantRepository.findById(adminUser.getRestaurantId()).orElse(null);
            if (restaurant != null) {
                if ("SUSPENDED".equalsIgnoreCase(restaurant.getStatus())) {
                    throw new DisabledException("This restaurant is currently suspended by Super Admin.");
                }
                restaurantName = restaurant.getName();
            }
        }

        final String jwt = jwtUtil.generateToken(adminUser);
        return new AuthenticationResponse(jwt, adminUser.getEmail(), effectiveRole, adminUser.getRestaurantId(), restaurantName);
    }

    public AdminUser loadAdminByEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new UsernameNotFoundException("Admin email cannot be empty");
        }
        return adminUserRepository.findFirstByEmailIgnoreCase(email.trim().toLowerCase())
                .orElseThrow(() -> new UsernameNotFoundException("Admin user not found: " + email));
    }
}