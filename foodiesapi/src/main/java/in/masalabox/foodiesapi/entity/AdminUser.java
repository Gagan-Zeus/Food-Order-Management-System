package in.masalabox.foodiesapi.entity;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import lombok.Data; // Assumes Lombok is used
import lombok.NoArgsConstructor;

// Spring Security Imports
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.Collections;

@Data
@NoArgsConstructor
@Document(collection = "adminUsers")
public class AdminUser implements UserDetails {

    @Id
    private String id;
    private String name;

    @Indexed(unique = true)
    private String email; 
    private String password; // Hashed password storage
    private String role = "RESTAURANT_ADMIN"; // SUPER_ADMIN | RESTAURANT_ADMIN

    @Indexed
    private String restaurantId;
    private boolean active = true;

    public AdminUser(String name, String email, String password) {
        this.name = name;
        this.email = email;
        this.password = password;
    }

    public AdminUser(String name, String email, String password, String role, String restaurantId) {
        this.name = name;
        this.email = email;
        this.password = password;
        this.role = role;
        this.restaurantId = restaurantId;
        this.active = true;
    }

    // --- UserDetails Implementation ---

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        // Normalize legacy "ADMIN" role to "RESTAURANT_ADMIN" while keeping explicit authority
        String effectiveRole = (this.role == null || this.role.isBlank()) ? "RESTAURANT_ADMIN" : this.role;
        return Collections.singletonList(new SimpleGrantedAuthority(effectiveRole));
    }

    @Override
    public String getUsername() {
        return this.email;
    }
    
    // Default Security flags
    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return this.active; }
}