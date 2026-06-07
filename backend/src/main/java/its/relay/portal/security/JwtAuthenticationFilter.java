package its.relay.portal.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import its.relay.portal.service.FirebaseService;
import its.relay.portal.service.JwtTokenProvider;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Arrays;
import java.util.List;

/**
 * JWT authentication filter for API endpoints
 * Now uses centralized JwtTokenProvider instead of duplicating JWT logic
 */
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private static final Logger logger = LoggerFactory.getLogger(JwtAuthenticationFilter.class);

    private final FirebaseService firebaseService;
    private final JwtTokenProvider jwtTokenProvider;

    // Paths that don't require authentication
    private static final List<String> EXCLUDED_PATHS = Arrays.asList(
            "/api/v1/login",
            "/api/v1/admin/login",
            "/api/v1/jamaat-settings",
            "/api/v1/registration/submit",
            "/actuator/health",
            "/actuator/prometheus"
    );

    public JwtAuthenticationFilter(FirebaseService firebaseService, JwtTokenProvider jwtTokenProvider) {
        this.firebaseService = firebaseService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain)
            throws ServletException, IOException {

        // Add CORS headers
        response.setHeader("Access-Control-Allow-Origin", request.getHeader("Origin") != null ? request.getHeader("Origin") : "*");
        response.setHeader("Access-Control-Allow-Methods", "GET, POST, PUT, DELETE, OPTIONS");
        response.setHeader("Access-Control-Allow-Headers", "Authorization, Content-Type");
        response.setHeader("Access-Control-Expose-Headers", "Authorization, Content-Disposition");
        response.setHeader("Access-Control-Allow-Credentials", "true");

        // Handle preflight requests
        if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
            response.setStatus(HttpServletResponse.SC_OK);
            return;
        }

        // Skip authentication for excluded paths
        if (shouldNotFilter(request)) {
            filterChain.doFilter(request, response);
            return;
        }

        String authHeader = request.getHeader("Authorization");

        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            sendUnauthorizedResponse(response, "Missing or invalid Authorization header");
            return;
        }

        String token = authHeader.substring(7);

        try {
            // Use centralized JWT provider for validation
            Claims claims = jwtTokenProvider.parseAndValidateToken(token);
            String itsNumber = claims.getSubject();

            // Admin tokens don't need Firebase validation
            if (!itsNumber.contains("ADMIN") && !firebaseService.isTokenValid(itsNumber, token)) {
                sendUnauthorizedResponse(response, "Invalid or expired token");
                return;
            }

            // Set user context for downstream use
            request.setAttribute("itsNumber", itsNumber);
            logger.debug("Request authenticated for: {}", itsNumber);

        } catch (JwtException e) {
            logger.warn("JWT validation failed: {}", e.getMessage());
            sendUnauthorizedResponse(response, "Invalid or expired token");
            return;
        } catch (Exception e) {
            logger.error("Unexpected error during authentication", e);
            sendUnauthorizedResponse(response, "Authentication failed");
            return;
        }

        filterChain.doFilter(request, response);
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();
        return EXCLUDED_PATHS.stream().anyMatch(path::equals) ||
                "OPTIONS".equalsIgnoreCase(request.getMethod());
    }

    private void sendUnauthorizedResponse(HttpServletResponse response, String message) throws IOException {
        response.setStatus(HttpStatus.UNAUTHORIZED.value());
        response.setContentType("application/json");
        response.getWriter().write("{\"success\": false, \"message\": \"" + message + "\"}");
    }
}
