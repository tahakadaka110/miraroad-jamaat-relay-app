package its.relay.portal.controller;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import its.relay.portal.service.RegistrationRequestService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * Public controller for user self-registration
 * No authentication required - public endpoints
 */
@RestController
@RequestMapping("/api/v1/registration")
@CrossOrigin(origins = "${cors.allowed.origins:http://localhost:3000}", allowCredentials = "true")
public class RegistrationController {

    private static final Logger logger = LoggerFactory.getLogger(RegistrationController.class);

    private final RegistrationRequestService registrationRequestService;

    public RegistrationController(RegistrationRequestService registrationRequestService) {
        this.registrationRequestService = registrationRequestService;
    }

    /**
     * Submit a new registration request
     * Rate limited to prevent abuse
     */
    @PostMapping("/submit")
    @RateLimiter(name = "registration-limiter")
    public ResponseEntity<Map<String, Object>> submitRegistration(@RequestBody Map<String, String> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Check if registration is enabled
            if (!registrationRequestService.isRegistrationEnabled()) {
                response.put("success", false);
                response.put("message", "Registration is currently disabled");
                return ResponseEntity.status(HttpStatus.FORBIDDEN).body(response);
            }

            // Validate input
            String itsNumber = request.get("itsNumber");
            String name = request.get("name");
            String phone = request.get("phone");
            String reason = request.get("reason");

            if (itsNumber == null || itsNumber.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "ITS Number is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (name == null || name.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Name is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (phone == null || phone.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Phone number is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (reason == null || reason.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Reason is required");
                return ResponseEntity.badRequest().body(response);
            }

            // Create registration request
            String requestId = registrationRequestService.createRegistrationRequest(
                    itsNumber.trim(),
                    name.trim(),
                    phone.trim(),
                    reason.trim()
            );

            response.put("success", true);
            response.put("message", "Registration request submitted successfully. An admin will review your request shortly.");
            response.put("requestId", requestId);

            logger.info("Registration request submitted: {} for ITS: {}", requestId, itsNumber);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Invalid registration request: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error submitting registration request", e);
            response.put("success", false);
            response.put("message", "Failed to submit registration request. Please try again later.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }
}
