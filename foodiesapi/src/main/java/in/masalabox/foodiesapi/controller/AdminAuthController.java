package in.masalabox.foodiesapi.controller;

import java.util.Map;

import in.masalabox.foodiesapi.io.AuthenticationRequest;
import in.masalabox.foodiesapi.io.AuthenticationResponse;
import in.masalabox.foodiesapi.service.AdminAuthService;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.DisabledException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/auth")
public class AdminAuthController {

    @Autowired
    private AdminAuthService adminAuthService;

    /**
     * Public admin registration is disabled. Restaurant accounts are provisioned by Super Admin.
     */
    @PostMapping("/register")
    public ResponseEntity<Map<String, String>> registerAdmin() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN)
                .body(Map.of("message", "Restaurant accounts can only be created by Super Admin."));
    }

    /**
     * Endpoint for Admin Login (SUPER_ADMIN or RESTAURANT_ADMIN) and JWT Generation.
     */
    @PostMapping("/login")
    public ResponseEntity<?> loginAdmin(@RequestBody AuthenticationRequest authenticationRequest) {
        try {
            AuthenticationResponse response = adminAuthService.loginAdmin(authenticationRequest);
            return ResponseEntity.ok(response);
        } catch (DisabledException e) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("message", e.getMessage()));
        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("message", "Invalid admin credentials"));
        }
    }

}
