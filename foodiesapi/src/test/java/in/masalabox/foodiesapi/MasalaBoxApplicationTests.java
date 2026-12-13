package in.masalabox.foodiesapi;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.fasterxml.jackson.databind.ObjectMapper;

import in.masalabox.foodiesapi.entity.UserEntity;
import in.masalabox.foodiesapi.io.AuthenticationRequest;
import in.masalabox.foodiesapi.repository.UserRepository;

/**
 * Real-account integration tests. They use the application's configured MongoDB
 * database and run only when the corresponding credentials are supplied.
 * Nothing is registered, updated, or deleted by these tests.
 */
@SpringBootTest
@AutoConfigureMockMvc
class MasalaBoxApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void malformedPublicRegistrationRequestIsNotMaskedAsForbidden() throws Exception {
        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{"))
            .andExpect(status().isBadRequest());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "TEST_REAL_EMAIL", matches = ".+")
    void realAccountRegistrationIsPersistedInMongoDB() {
        String email = System.getenv("TEST_REAL_EMAIL").trim();
        org.junit.jupiter.api.Assertions.assertTrue(
                userRepository.findFirstByEmailIgnoreCase(email).isPresent(),
                "The real account exists in the configured MongoDB database");
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "TEST_REAL_EMAIL", matches = ".+")
    void duplicateRealAccountRegistrationReturnsConflict() throws Exception {
        String email = System.getenv("TEST_REAL_EMAIL").trim();
        String password = System.getenv("TEST_REAL_PASSWORD");

        mockMvc.perform(post("/api/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new RealRegistrationRequest(email, password))))
            .andExpect(status().isConflict());
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "TEST_REAL_EMAIL", matches = ".+")
    void realAccountLoginReturnsToken() throws Exception {
        String email = System.getenv("TEST_REAL_EMAIL").trim();
        String password = System.getenv("TEST_REAL_PASSWORD");

        mockMvc.perform(post("/api/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(new AuthenticationRequest(email, password))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").isNotEmpty())
            .andExpect(jsonPath("$.email").value(email.toLowerCase()));
    }

    @Test
    @EnabledIfEnvironmentVariable(named = "TEST_REAL_EMAIL", matches = ".+")
    void realAccountRejectsIncorrectPassword() throws Exception {
        String email = System.getenv("TEST_REAL_EMAIL").trim();

        mockMvc.perform(post("/api/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new AuthenticationRequest(email, "definitely-not-the-real-password"))))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void nonexistentUserReturnsUnauthorized() throws Exception {
        mockMvc.perform(post("/api/login")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"nonexistent-integration-test@example.invalid\",\"password\":\"wrongpassword\"}"))
            .andExpect(status().isUnauthorized());
    }

    private record RealRegistrationRequest(String email, String password) {
        private String name() {
            return "Existing account";
        }
    }
}
