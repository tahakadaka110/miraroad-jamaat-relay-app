package its.relay.portal.controller;

import io.jsonwebtoken.Claims;
import its.relay.portal.dto.RegistrationRequestDTO;
import its.relay.portal.service.JwtTokenProvider;
import its.relay.portal.service.RegistrationRequestService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Admin controller for managing registration requests
 * Requires admin authentication
 */
@RestController
@RequestMapping("/api/v1/admin/registration")
@CrossOrigin(origins = "${cors.allowed.origins:http://localhost:3000}", allowCredentials = "true")
public class AdminRegistrationController {

    private static final Logger logger = LoggerFactory.getLogger(AdminRegistrationController.class);

    private final RegistrationRequestService registrationRequestService;
    private final JwtTokenProvider jwtTokenProvider;

    public AdminRegistrationController(RegistrationRequestService registrationRequestService, JwtTokenProvider jwtTokenProvider) {
        this.registrationRequestService = registrationRequestService;
        this.jwtTokenProvider = jwtTokenProvider;
    }

    /**
     * Extract admin ITS number from JWT token
     */
    private String extractAdminItsNumber(HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return null;
            }

            String token = authHeader.substring(7);
            Claims claims = jwtTokenProvider.parseAndValidateToken(token);
            String subject = claims.getSubject();

            // Admin tokens have "ADMIN_" prefix
            if (subject.startsWith("ADMIN_")) {
                return subject.substring(6);
            }

            return null;
        } catch (Exception e) {
            logger.error("Error extracting admin ITS number", e);
            return null;
        }
    }

    /**
     * Get all registration requests (optionally filter by status)
     */
    @GetMapping("/requests")
    public ResponseEntity<Map<String, Object>> getRegistrationRequests(
            @RequestParam(required = false) String status,
            HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Check if feature is enabled
            if (!registrationRequestService.isRegistrationEnabled()) {
                response.put("success", false);
                response.put("message", "Registration feature is not enabled");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // Validate admin
            String adminItsNumber = extractAdminItsNumber(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Get requests
            List<RegistrationRequestDTO> requests = registrationRequestService.getRegistrationRequests(status);

            response.put("success", true);
            response.put("requests", requests);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching registration requests", e);
            response.put("success", false);
            response.put("message", "Failed to fetch registration requests");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get pending requests count
     */
    @GetMapping("/pending-count")
    public ResponseEntity<Map<String, Object>> getPendingCount(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Check if feature is enabled
            if (!registrationRequestService.isRegistrationEnabled()) {
                response.put("success", false);
                response.put("message", "Registration feature is not enabled");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // Validate admin
            String adminItsNumber = extractAdminItsNumber(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            int count = registrationRequestService.getPendingRequestsCount();

            response.put("success", true);
            response.put("count", count);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching pending count", e);
            response.put("success", false);
            response.put("count", 0);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Approve a registration request
     */
    @PostMapping("/approve/{requestId}")
    public ResponseEntity<Map<String, Object>> approveRequest(
            @PathVariable String requestId,
            HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Check if feature is enabled
            if (!registrationRequestService.isRegistrationEnabled()) {
                response.put("success", false);
                response.put("message", "Registration feature is not enabled");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // Validate admin
            String adminItsNumber = extractAdminItsNumber(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Approve request
            registrationRequestService.approveRequest(requestId, adminItsNumber);

            response.put("success", true);
            response.put("message", "Registration request approved successfully");

            logger.info("Registration request {} approved by admin {}", requestId, adminItsNumber);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException | IllegalStateException e) {
            logger.warn("Invalid approval request: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error approving registration request", e);
            response.put("success", false);
            response.put("message", "Failed to approve registration request");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Reject a registration request
     */
    @PostMapping("/reject/{requestId}")
    public ResponseEntity<Map<String, Object>> rejectRequest(
            @PathVariable String requestId,
            @RequestBody(required = false) Map<String, String> body,
            HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Check if feature is enabled
            if (!registrationRequestService.isRegistrationEnabled()) {
                response.put("success", false);
                response.put("message", "Registration feature is not enabled");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // Validate admin
            String adminItsNumber = extractAdminItsNumber(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Get rejection reason (optional)
            String rejectionReason = (body != null) ? body.get("rejectionReason") : null;

            // Reject request
            registrationRequestService.rejectRequest(requestId, adminItsNumber, rejectionReason);

            response.put("success", true);
            response.put("message", "Registration request rejected successfully");

            logger.info("Registration request {} rejected by admin {}", requestId, adminItsNumber);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException | IllegalStateException e) {
            logger.warn("Invalid rejection request: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error rejecting registration request", e);
            response.put("success", false);
            response.put("message", "Failed to reject registration request");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
