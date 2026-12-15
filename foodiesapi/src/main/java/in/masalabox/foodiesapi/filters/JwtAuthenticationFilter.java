package in.masalabox.foodiesapi.filters;

import in.masalabox.foodiesapi.service.AdminAuthService;
import in.masalabox.foodiesapi.util.JwtUtil;
import java.util.Arrays;
import java.util.List;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.lang.NonNull;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.http.HttpMethod;
import org.springframework.security.web.servlet.util.matcher.PathPatternRequestMatcher;
import org.springframework.security.web.util.matcher.RequestMatcher;

import java.io.IOException;


@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final PathPatternRequestMatcher.Builder MATCHER = PathPatternRequestMatcher.withDefaults();

    // Define public paths that should be ignored by the filter
    private final List<RequestMatcher> publicMatchers = Arrays.asList(
        // Allow GET access to /api/foods and /api/restaurants without a token
        MATCHER.matcher(HttpMethod.GET, "/api/foods/**"),
        MATCHER.matcher(HttpMethod.GET, "/api/restaurants/**"),

        // Allow POST access for user registration/login and admin login (no public admin signup)
        MATCHER.matcher(HttpMethod.POST, "/api/register"),
        MATCHER.matcher(HttpMethod.POST, "/api/login"),
        MATCHER.matcher(HttpMethod.POST, "/api/admin/auth/login"),

        MATCHER.matcher(HttpMethod.GET, "/api/health"),
        MATCHER.matcher("/ws/**"),
        MATCHER.matcher("/error")
    );

    @Autowired
    private JwtUtil jwtUtil;

    @Autowired
    @Qualifier("delegatingUserDetailsService")
    private UserDetailsService userDetailsService;

    @Autowired
    private AdminAuthService adminAuthService;

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) throws ServletException {
        return publicMatchers.stream().anyMatch(matcher -> matcher.matches(request));
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain
    ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");

        if (StringUtils.hasText(authHeader) && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            
            try {
                String email = jwtUtil.extractUsername(token);

                if (email != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                    String role = jwtUtil.extractRole(token);
                    UserDetails userDetails = ("SUPER_ADMIN".equals(role)
                            || "RESTAURANT_ADMIN".equals(role)
                            || "ADMIN".equals(role))
                            ? adminAuthService.loadAdminByEmail(email)
                            : userDetailsService.loadUserByUsername(email);

                    if (userDetails.isEnabled() && jwtUtil.validateToken(token, userDetails)) {
                        UsernamePasswordAuthenticationToken authenticationToken =
                                new UsernamePasswordAuthenticationToken(
                                        userDetails,
                                        null,
                                        userDetails.getAuthorities()
                                );
                        authenticationToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(authenticationToken);
                    }
                }
            } catch (Exception e) {
                System.err.println("JWT Filter Error: " + e.getMessage());
            }
        }

        filterChain.doFilter(request, response);
    }


}
