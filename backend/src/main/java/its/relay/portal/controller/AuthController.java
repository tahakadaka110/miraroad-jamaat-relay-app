package its.relay.portal.controller;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import its.relay.portal.constants.MessageConstants;
import its.relay.portal.dto.ApiResponseDTO;
import its.relay.portal.model.LoginRequest;
import its.relay.portal.model.UserValidationResult;
import its.relay.portal.model.Event;
import its.relay.portal.service.FirebaseService;
import its.relay.portal.service.JwtTokenProvider;
import its.relay.portal.service.AdminFirebaseService;
import its.relay.portal.service.EventService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/v1")
@CrossOrigin(origins = "${cors.allowed.origins:http://localhost:3000}", allowCredentials = "true")
public class AuthController {

    private static final Logger logger = LoggerFactory.getLogger(AuthController.class);

    private final FirebaseService firebaseService;
    private final JwtTokenProvider jwtTokenProvider;
    private final AdminFirebaseService adminFirebaseService;
    private final EventService eventService;

    public AuthController(FirebaseService firebaseService, JwtTokenProvider jwtTokenProvider, AdminFirebaseService adminFirebaseService, EventService eventService) {
        this.firebaseService = firebaseService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.adminFirebaseService = adminFirebaseService;
        this.eventService = eventService;
    }

    /**
     * User login endpoint with rate limiting
     * Optimized to use single Firestore query instead of 4 separate queries
     */
    @PostMapping("/login")
    @RateLimiter(name = "login-limiter")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request) {
        String itsNumber = request.getItsNumber();
        logger.info("Login attempt for ITS number: {}", itsNumber);

        // Single optimized query replaces 4 separate queries
        UserValidationResult validation = firebaseService.validateUserForLogin(itsNumber);

        if (!validation.exists()) {
            logger.warn("Login failed - Invalid ITS number: {}", itsNumber);
            return ResponseEntity.ok(Map.of("success", false, "message", MessageConstants.AUTH_INVALID_ITS));
        }

        if (!validation.isEnabled()) {
            logger.warn("Login failed - Disabled user: {}", itsNumber);
            return ResponseEntity.ok(Map.of("success", false, "message", MessageConstants.AUTH_USER_DISABLED));
        }

        if (validation.isActive()) {
            logger.warn("Login failed - User already active: {}", itsNumber);
            return ResponseEntity.ok(Map.of("success", false, "message", MessageConstants.AUTH_ALREADY_ACTIVE));
        }

        // Create JWT token using centralized provider
        String token = jwtTokenProvider.createUserToken(itsNumber);

        try {
            firebaseService.saveSession(itsNumber, token);
            logger.info("Login successful for ITS number: {}", itsNumber);

            Map<String, Object> response = new HashMap<>();
            response.put("success", true);
            response.put("token", token);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error saving session for ITS number: {}", itsNumber, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", MessageConstants.AUTH_SESSION_FAILED));
        }
    }

    /**
     * Validate JWT token endpoint
     */
    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.put("success", false);
                response.put("message", MessageConstants.AUTH_MISSING_HEADER);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String token = authHeader.substring(7);

            // Use centralized JWT provider for validation
            Claims claims = jwtTokenProvider.parseAndValidateToken(token);
            String itsNumber = claims.getSubject();

            // Check if token is valid in Firestore
            if (!firebaseService.isTokenValid(itsNumber, token)) {
                response.put("success", false);
                response.put("message", MessageConstants.AUTH_INVALID_TOKEN);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Use optimized validation
            UserValidationResult validation = firebaseService.validateUserForLogin(itsNumber);

            if (!validation.exists()) {
                response.put("success", false);
                response.put("message", MessageConstants.AUTH_INVALID_ITS);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            if (!validation.isEnabled()) {
                response.put("success", false);
                response.put("message", MessageConstants.AUTH_USER_DISABLED);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Token is valid
            response.put("success", true);
            response.put("message", MessageConstants.AUTH_TOKEN_VALID);
            return ResponseEntity.ok(response);

        } catch (JwtException e) {
            logger.warn("JWT validation failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", MessageConstants.AUTH_INVALID_TOKEN);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);

        } catch (Exception e) {
            logger.error("Token validation failed", e);
            response.put("success", false);
            response.put("message", MessageConstants.AUTH_VALIDATION_FAILED);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Logout endpoint
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(@RequestHeader("Authorization") String authHeader) {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = jwtTokenProvider.parseAndValidateToken(token);
                String itsNumber = claims.getSubject();
                firebaseService.invalidateExistingSession(itsNumber);
                firebaseService.updateUserActivity(itsNumber, false);
                logger.info("User logged out: {}", itsNumber);
            } catch (Exception e) {
                logger.warn("Error during logout: {}", e.getMessage());
                // Token already invalid, still return success
            }
        }
        return ResponseEntity.ok(Map.of("success", true, "message", MessageConstants.AUTH_LOGOUT_SUCCESS));
    }

    /**
     * Get current live stream video ID
     */
    @GetMapping("/getStream")
    public ResponseEntity<Map<String, Object>> getStream(HttpServletRequest request) {
        try {
            String videoId = firebaseService.getCurrentLiveVideoId();

            if (videoId == null || videoId.isEmpty()) {
                return ResponseEntity.ok(Map.of("success", true, "videoId", ""));
            }

            return ResponseEntity.ok(Map.of("success", true, "videoId", videoId));

        } catch (Exception e) {
            logger.error("Failed to fetch stream info", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", MessageConstants.STREAM_FETCH_FAILED));
        }
    }

    /**
     * Get Jamaat Settings - accessible to both users and admins
     */
    @GetMapping("/jamaat-settings")
    public ResponseEntity<Map<String, Object>> getJamaatSettings() {
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> settings = adminFirebaseService.getJamaatSettings();

            response.put("success", true);
            response.put("settings", settings);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting jamaat settings", e);
            response.put("success", false);
            response.put("message", MessageConstants.SETTINGS_FETCH_FAILED);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get active event details - accessible to authenticated users
     */
    @GetMapping("/active-event")
    public ResponseEntity<Map<String, Object>> getActiveEvent(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Extract user ITS number from JWT token
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.put("success", false);
                response.put("message", MessageConstants.AUTH_MISSING_HEADER);
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String token = authHeader.substring(7);
            Claims claims = jwtTokenProvider.parseAndValidateToken(token);
            String itsNumber = claims.getSubject();

            // Get active event filtered by user's groups
            Event activeEvent = eventService.getActiveEventForUser(itsNumber);

            if (activeEvent == null) {
                response.put("success", true);
                response.put("event", null);
                response.put("message", MessageConstants.EVENT_NO_ACTIVE);
            } else {
                // Track event login when user accesses the event
                try {
                    adminFirebaseService.trackEventLogin(activeEvent.getEventId(), itsNumber);
                    logger.info("Event login tracked for user: {} on event: {}", itsNumber, activeEvent.getEventId());
                } catch (Exception e) {
                    logger.error("Error tracking event login for user: {} on event: {}", itsNumber, activeEvent.getEventId(), e);
                    // Don't fail the request if tracking fails
                }

                response.put("success", true);
                response.put("event", activeEvent);
            }

            return ResponseEntity.ok(response);

        } catch (JwtException e) {
            logger.warn("JWT validation failed in getActiveEvent: {}", e.getMessage());
            response.put("success", false);
            response.put("message", MessageConstants.AUTH_INVALID_TOKEN);
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);

        } catch (Exception e) {
            logger.error("Error getting active event", e);
            response.put("success", false);
            response.put("message", MessageConstants.EVENT_CREATION_FAILED);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
