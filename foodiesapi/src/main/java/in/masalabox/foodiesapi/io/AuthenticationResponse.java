package in.masalabox.foodiesapi.io;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthenticationResponse {
    private String token;
    private String email;
    private String role;
    private String restaurantId;
    private String restaurantName;

    public AuthenticationResponse(String token, String email) {
        this(token, email, "ROLE_USER", null, null);
    }
}
