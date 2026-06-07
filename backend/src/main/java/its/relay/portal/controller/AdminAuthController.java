package its.relay.portal.controller;

import io.github.resilience4j.ratelimiter.annotation.RateLimiter;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import its.relay.portal.constants.MessageConstants;
import its.relay.portal.model.AdminLoginRequest;
import its.relay.portal.model.BulkUserRequest;
import its.relay.portal.model.Event;
import its.relay.portal.model.UserGroup;
import its.relay.portal.service.FirebaseService;
import its.relay.portal.service.AdminFirebaseService;
import its.relay.portal.service.EventService;
import its.relay.portal.service.GroupService;
import its.relay.portal.service.JwtTokenProvider;
import its.relay.portal.util.RemoveAllUserGroupsCleanup;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.ArrayList;

@RestController
@RequestMapping("/api/v1/admin")
@CrossOrigin(origins = "${cors.allowed.origins:http://localhost:3000}", allowCredentials = "true", exposedHeaders = {"Content-Disposition", "Authorization"})
public class AdminAuthController {

    private static final Logger logger = LoggerFactory.getLogger(AdminAuthController.class);

    private final FirebaseService firebaseService;
    private final AdminFirebaseService adminFirebaseService;
    private final EventService eventService;
    private final GroupService groupService;
    private final JwtTokenProvider jwtTokenProvider;
    private final RemoveAllUserGroupsCleanup removeAllUserGroupsCleanup;

    public AdminAuthController(FirebaseService firebaseService,
                              AdminFirebaseService adminFirebaseService,
                              EventService eventService,
                              GroupService groupService,
                              JwtTokenProvider jwtTokenProvider,
                              RemoveAllUserGroupsCleanup removeAllUserGroupsCleanup) {
        this.firebaseService = firebaseService;
        this.adminFirebaseService = adminFirebaseService;
        this.eventService = eventService;
        this.groupService = groupService;
        this.jwtTokenProvider = jwtTokenProvider;
        this.removeAllUserGroupsCleanup = removeAllUserGroupsCleanup;
    }

    /**
     * Admin login endpoint with rate limiting
     */
    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> adminLogin(@Valid @RequestBody AdminLoginRequest request) {
        String itsNumber = request.getItsNumber();
        String password = request.getPassword();
        logger.info("Admin login attempt for ITS number: {}", itsNumber);

        Map<String, Object> response = new HashMap<>();

        // Validate admin credentials
        if (!adminFirebaseService.isValidAdmin(itsNumber)) {
            logger.warn("Admin login failed - Invalid admin ITS: {}", itsNumber);
            response.put("success", false);
            response.put("message", MessageConstants.ADMIN_INVALID_ITS);
            return ResponseEntity.ok(response);
        }

        // Validate password with BCrypt
        if (!adminFirebaseService.validateAdminPassword(itsNumber, password)) {
            logger.warn("Admin login failed - Invalid password for ITS: {}", itsNumber);
            response.put("success", false);
            response.put("message", MessageConstants.ADMIN_INVALID_PASSWORD);
            return ResponseEntity.ok(response);
        }

        try {
            // Create JWT token using centralized provider
            String token = jwtTokenProvider.createAdminToken(itsNumber);

            // Save admin session
            adminFirebaseService.saveAdminSession(itsNumber, token);

            logger.info("Admin login successful for ITS: {}", itsNumber);
            response.put("success", true);
            response.put("token", token);
            response.put("message", MessageConstants.ADMIN_LOGIN_SUCCESS);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error during admin login for ITS: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Login failed. Please try again.");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get dashboard statistics
     */
    @GetMapping("/dashboard-stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Get dashboard statistics
            Map<String, Object> stats = adminFirebaseService.getDashboardStats();

            response.put("success", true);
            response.put("stats", stats);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching dashboard stats", e);
            response.put("success", false);
            response.put("message", "Failed to fetch dashboard stats");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Admin logout
     */
    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> adminLogout(@RequestHeader("Authorization") String authHeader) {
        Map<String, Object> response = new HashMap<>();

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = jwtTokenProvider.parseAndValidateToken(token);
                String subject = claims.getSubject();

                if (subject.startsWith("ADMIN_")) {
                    String adminItsNumber = subject.substring(6);
                    adminFirebaseService.invalidateAdminSession(adminItsNumber);
                    logger.info("Admin logged out: {}", adminItsNumber);
                }
            } catch (Exception e) {
                logger.warn("Error during admin logout: {}", e.getMessage());
                // Token already invalid, still return success
            }
        }

        response.put("success", true);
        response.put("message", "Admin logged out successfully");
        return ResponseEntity.ok(response);
    }

    /**
     * Create new admin user
     */
    @PostMapping("/create-admin")
    public ResponseEntity<Map<String, Object>> createAdminUser(
            @RequestBody Map<String, String> request,
            HttpServletRequest httpRequest) {
        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(httpRequest);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String itsNumber = request.get("itsNumber");
            String name = request.get("name");
            String password = request.get("password");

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

            if (password == null || password.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Password is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (password.length() < 6) {
                response.put("success", false);
                response.put("message", "Password must be at least 6 characters long");
                return ResponseEntity.badRequest().body(response);
            }

            if (adminFirebaseService.isAdminPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", "Admin already exists");
                return ResponseEntity.ok(response);
            }

            // Create admin with name and password
            adminFirebaseService.createAdmin(itsNumber, name, "", password);

            logger.info("Admin created by {}: {}", adminItsNumber, itsNumber);
            response.put("success", true);
            response.put("message", "Admin created successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error creating admin", e);
            response.put("success", false);
            response.put("message", "Failed to create admin");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Bulk create users with groups in CSV format
     * Format: ITS,Name,Phone,Groups (semicolon-separated group IDs)
     */
    @PostMapping("/users/bulk-create")
    public ResponseEntity<Map<String, Object>> bulkCreateUsers(@RequestBody BulkUserRequest request) {
        Map<String, Object> response = new HashMap<>();
        Map<String, String> userResults = new HashMap<>();

        try {
            String[] lines = request.getBulkUserData().split("\\r?\\n");

            for (String line : lines) {
                String[] parts = line.split(",");
                if (parts.length < 3 || parts.length > 4) {
                    userResults.put(line, "Invalid format - Expected: ITS,Name,Phone or ITS,Name,Phone,Groups");
                    continue;
                }

                String itsNumber = parts[0].trim();
                String name = parts[1].trim();
                String phone = parts[2].trim();

                // Parse groups from 4th column if present (semicolon-separated)
                List<String> groups = new ArrayList<>();
                if (parts.length == 4 && !parts[3].trim().isEmpty()) {
                    String[] groupIds = parts[3].trim().split(";");
                    for (String groupId : groupIds) {
                        String trimmedGroupId = groupId.trim();
                        if (!trimmedGroupId.isEmpty()) {
                            groups.add(trimmedGroupId);
                        }
                    }
                }

                try {
                    if (firebaseService.isUserPresent(itsNumber)) {
                        userResults.put(itsNumber, MessageConstants.USER_ALREADY_EXISTS);
                        continue;
                    }

                    firebaseService.createUser(itsNumber, name, phone, groups);
                    userResults.put(itsNumber, "Created successfully");

                } catch (Exception e) {
                    logger.error("Error creating user: {}", itsNumber, e);
                    userResults.put(itsNumber, "Error: " + e.getMessage());
                }
            }

            response.put("success", true);
            response.put("results", userResults);
            response.put("message", "Bulk user creation completed");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Bulk creation failed", e);
            response.put("success", false);
            response.put("message", "Bulk creation failed");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Create a single user
     */
    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(@RequestBody Map<String, Object> request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String itsNumber = (String) request.get("itsNumber");
            String name = (String) request.get("name");
            String phone = (String) request.get("phone");
            List<String> groups = (List<String>) request.get("groups");

            if (itsNumber == null || name == null || phone == null) {
                response.put("success", false);
                response.put("message", "ITS Number, Name, and Phone are required");
                return ResponseEntity.badRequest().body(response);
            }

            if (firebaseService.isUserPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_ALREADY_EXISTS);
                return ResponseEntity.badRequest().body(response);
            }

            firebaseService.createUser(itsNumber, name, phone, groups);

            response.put("success", true);
            response.put("message", MessageConstants.USER_CREATED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error creating user", e);
            response.put("success", false);
            response.put("message", "Failed to create user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get user status
     */
    @GetMapping("/user-status/{itsNumber}")
    public ResponseEntity<Map<String, Object>> getUserStatus(@PathVariable String itsNumber) {
        logger.debug("Getting status for user: {}", itsNumber);
        Map<String, Object> response = new HashMap<>();

        try {
            Map<String, Object> user = firebaseService.getUserStatus(itsNumber);
            if (user == null) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            response.put("success", true);
            response.put("active", user.get("active"));
            logger.debug("User {} status: {}", itsNumber, user.get("active"));
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error retrieving status for: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Error retrieving status");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Reset single user status
     */
    @PostMapping("/reset-status/{itsNumber}")
    public ResponseEntity<Map<String, Object>> resetUserStatus(@PathVariable String itsNumber) {
        Map<String, Object> response = new HashMap<>();

        try {
            firebaseService.resetUserStatus(itsNumber);
            logger.info("User status reset: {}", itsNumber);

            response.put("success", true);
            response.put("message", "Status reset to inactive");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error resetting status for: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Error resetting status");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Reset all users status
     */
    @PostMapping("/reset-all-status")
    public ResponseEntity<Map<String, Object>> resetAllUsersStatus() {
        Map<String, Object> response = new HashMap<>();

        try {
            firebaseService.resetAllUsersStatus();
            logger.info("All users status reset to inactive");

            response.put("success", true);
            response.put("message", "All users reset to inactive");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error resetting all statuses", e);
            response.put("success", false);
            response.put("message", "Error resetting all statuses");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Enable user
     */
    @PostMapping("/enable/{itsNumber}")
    public ResponseEntity<Map<String, Object>> enableUser(@PathVariable String itsNumber) {
        Map<String, Object> response = new HashMap<>();

        try {
            firebaseService.enableUser(itsNumber);
            logger.info("User enabled: {}", itsNumber);

            response.put("success", true);
            response.put("message", MessageConstants.USER_ENABLED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error enabling user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Error enabling User");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Disable user
     */
    @PostMapping("/disable/{itsNumber}")
    public ResponseEntity<Map<String, Object>> disableUser(@PathVariable String itsNumber) {
        Map<String, Object> response = new HashMap<>();

        try {
            firebaseService.disableUser(itsNumber);
            logger.info("User disabled: {}", itsNumber);

            response.put("success", true);
            response.put("message", MessageConstants.USER_DISABLED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error disabling user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Error disabling User");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Enable all users
     */
    @PostMapping("/enableAll")
    public ResponseEntity<Map<String, Object>> enableAllUser() {
        Map<String, Object> response = new HashMap<>();

        try {
            firebaseService.enableAllUser();
            logger.info("All users enabled");

            response.put("success", true);
            response.put("message", "All Users have been enabled");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error enabling all users", e);
            response.put("success", false);
            response.put("message", "Error enabling users");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Disable all users
     */
    @PostMapping("/disableAll")
    public ResponseEntity<Map<String, Object>> disableAllUser() {
        Map<String, Object> response = new HashMap<>();

        try {
            firebaseService.disableAllUser();
            logger.info("All users disabled");

            response.put("success", true);
            response.put("message", "All Users have been disabled");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error disabling all users", e);
            response.put("success", false);
            response.put("message", "Error disabling users");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Helper method to validate admin token and extract ITS number
     */
    private String validateAndExtractAdminIts(HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return null;
            }

            String token = authHeader.substring(7);
            Claims claims = jwtTokenProvider.parseAndValidateToken(token);
            String subject = claims.getSubject();

            if (!subject.startsWith("ADMIN_")) {
                return null;
            }

            String adminItsNumber = subject.substring(6);

            // Check if token is valid in database
            if (!adminFirebaseService.isAdminTokenValid(adminItsNumber, token)) {
                return null;
            }

            return adminItsNumber;

        } catch (Exception e) {
            logger.warn("Admin token validation failed: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Save Jamaat Settings
     */
    @PostMapping("/jamaat-settings")
    public ResponseEntity<Map<String, Object>> saveJamaatSettings(
            @RequestBody its.relay.portal.model.JamaatSettings settings,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            adminFirebaseService.saveJamaatSettings(
                    settings.getName(),
                    settings.getPhone(),
                    settings.getEmail(),
                    settings.getLogoBase64()
            );

            response.put("success", true);
            response.put("message", "Jamaat settings saved successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error saving jamaat settings", e);
            response.put("success", false);
            response.put("message", "Failed to save settings");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get Jamaat Settings
     */
    @GetMapping("/jamaat-settings")
    public ResponseEntity<Map<String, Object>> getJamaatSettings(HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Map<String, Object> settings = adminFirebaseService.getJamaatSettings();

            response.put("success", true);
            response.put("settings", settings);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error getting jamaat settings", e);
            response.put("success", false);
            response.put("message", "Failed to get settings");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ==================== EVENT MANAGEMENT ENDPOINTS ====================

    /**
     * Create a new event
     */
    @PostMapping("/events")
    public ResponseEntity<Map<String, Object>> createEvent(
            @RequestBody Event event,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Validate required fields
            if (event.getTitle() == null || event.getTitle().isEmpty()) {
                response.put("success", false);
                response.put("message", "Event title is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (event.getVideoId() == null || event.getVideoId().isEmpty()) {
                response.put("success", false);
                response.put("message", "Video ID is required");
                return ResponseEntity.badRequest().body(response);
            }

            String eventId = eventService.createEvent(event, adminItsNumber);

            response.put("success", true);
            response.put("message", MessageConstants.EVENT_CREATED);
            response.put("eventId", eventId);
            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            logger.warn("Cannot create event: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error creating event", e);
            response.put("success", false);
            response.put("message", "Failed to create event");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get all events
     */
    @GetMapping("/events")
    public ResponseEntity<Map<String, Object>> getAllEvents(HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            List<Event> events = eventService.getAllEvents();

            response.put("success", true);
            response.put("events", events);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching events", e);
            response.put("success", false);
            response.put("message", "Failed to fetch events");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get event by ID
     */
    @GetMapping("/events/{eventId}")
    public ResponseEntity<Map<String, Object>> getEventById(
            @PathVariable String eventId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Event event = eventService.getEventById(eventId);

            if (event == null) {
                response.put("success", false);
                response.put("message", MessageConstants.EVENT_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            response.put("success", true);
            response.put("event", event);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching event: {}", eventId, e);
            response.put("success", false);
            response.put("message", "Failed to fetch event");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update existing event
     */
    @PutMapping("/events/{eventId}")
    public ResponseEntity<Map<String, Object>> updateEvent(
            @PathVariable String eventId,
            @RequestBody Event event,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Validate required fields
            if (event.getTitle() == null || event.getTitle().isEmpty()) {
                response.put("success", false);
                response.put("message", "Event title is required");
                return ResponseEntity.badRequest().body(response);
            }

            if (event.getVideoId() == null || event.getVideoId().isEmpty()) {
                response.put("success", false);
                response.put("message", "Video ID is required");
                return ResponseEntity.badRequest().body(response);
            }

            eventService.updateEvent(eventId, event);

            response.put("success", true);
            response.put("message", MessageConstants.EVENT_UPDATED);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Cannot update event: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);

        } catch (Exception e) {
            logger.error("Error updating event: {}", eventId, e);
            response.put("success", false);
            response.put("message", "Failed to update event");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete event
     */
    @DeleteMapping("/events/{eventId}")
    public ResponseEntity<Map<String, Object>> deleteEvent(
            @PathVariable String eventId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            eventService.deleteEvent(eventId);

            response.put("success", true);
            response.put("message", MessageConstants.EVENT_DELETED);
            return ResponseEntity.ok(response);

        } catch (IllegalStateException e) {
            logger.warn("Cannot delete event: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Cannot delete event: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);

        } catch (Exception e) {
            logger.error("Error deleting event: {}", eventId, e);
            response.put("success", false);
            response.put("message", "Failed to delete event");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Activate event (set as active)
     */
    @PutMapping("/events/{eventId}/activate")
    public ResponseEntity<Map<String, Object>> activateEvent(
            @PathVariable String eventId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            eventService.activateEvent(eventId);

            response.put("success", true);
            response.put("message", MessageConstants.EVENT_ACTIVATED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error activating event: {}", eventId, e);
            response.put("success", false);
            response.put("message", "Failed to activate event: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Deactivate event (set as inactive)
     */
    @PutMapping("/events/{eventId}/deactivate")
    public ResponseEntity<Map<String, Object>> deactivateEvent(
            @PathVariable String eventId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            eventService.deactivateEvent(eventId);

            response.put("success", true);
            response.put("message", MessageConstants.EVENT_DEACTIVATED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error deactivating event: {}", eventId, e);
            response.put("success", false);
            response.put("message", "Failed to deactivate event: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Fix event isRestricted flag - UTILITY ENDPOINT
     */
    @PutMapping("/events/{eventId}/fix-restricted")
    public ResponseEntity<Map<String, Object>> fixEventRestricted(
            @PathVariable String eventId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            String adminItsNumber = validateAndExtractAdminIts(request);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Unauthorized");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            eventService.fixEventRestrictedFlag(eventId);

            response.put("success", true);
            response.put("message", "Event restricted flag fixed successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fixing event restricted flag: {}", eventId, e);
            response.put("success", false);
            response.put("message", "Failed to fix event: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ==================== GROUP MANAGEMENT ENDPOINTS ====================

    /**
     * Create a new user group
     */
    @PostMapping("/groups")
    public ResponseEntity<Map<String, Object>> createGroup(
            @RequestBody UserGroup group,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Extract admin ITS number from JWT
            String adminItsNumber = extractAdminItsNumber(request);

            // Validate group data
            if (group.getName() == null || group.getName().trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Group name is required");
                return ResponseEntity.badRequest().body(response);
            }

            // Create group
            String groupId = groupService.createGroup(group, adminItsNumber);

            response.put("success", true);
            response.put("groupId", groupId);
            response.put("message", MessageConstants.GROUP_CREATED);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Group creation failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error creating group", e);
            response.put("success", false);
            response.put("message", "Failed to create group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get all user groups
     */
    @GetMapping("/groups")
    public ResponseEntity<Map<String, Object>> getAllGroups(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token (method will throw if invalid)
            extractAdminItsNumber(request);

            List<UserGroup> groups = groupService.getAllGroups();

            response.put("success", true);
            response.put("groups", groups);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching groups", e);
            response.put("success", false);
            response.put("message", "Failed to fetch groups");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get group by ID
     */
    @GetMapping("/groups/{groupId}")
    public ResponseEntity<Map<String, Object>> getGroupById(
            @PathVariable String groupId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            UserGroup group = groupService.getGroupById(groupId);

            response.put("success", true);
            response.put("group", group);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Group not found: {}", groupId);
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);

        } catch (Exception e) {
            logger.error("Error fetching group: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to fetch group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update group
     */
    @PutMapping("/groups/{groupId}")
    public ResponseEntity<Map<String, Object>> updateGroup(
            @PathVariable String groupId,
            @RequestBody UserGroup group,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            // Validate group data
            if (group.getName() == null || group.getName().trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "Group name is required");
                return ResponseEntity.badRequest().body(response);
            }

            groupService.updateGroup(groupId, group);

            response.put("success", true);
            response.put("message", MessageConstants.GROUP_UPDATED);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Group update failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error updating group: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to update group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete group
     */
    @DeleteMapping("/groups/{groupId}")
    public ResponseEntity<Map<String, Object>> deleteGroup(
            @PathVariable String groupId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            groupService.deleteGroup(groupId);

            response.put("success", true);
            response.put("message", MessageConstants.GROUP_DELETED);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Group deletion failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error deleting group: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to delete group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Add user to group
     */
    @PostMapping("/groups/{groupId}/members")
    public ResponseEntity<Map<String, Object>> addUserToGroup(
            @PathVariable String groupId,
            @RequestBody Map<String, String> requestBody,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            String itsNumber = requestBody.get("itsNumber");
            if (itsNumber == null || itsNumber.trim().isEmpty()) {
                response.put("success", false);
                response.put("message", "ITS number is required");
                return ResponseEntity.badRequest().body(response);
            }

            groupService.addUserToGroup(itsNumber, groupId);

            response.put("success", true);
            response.put("message", "User added to group successfully");
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Add user to group failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error adding user to group", e);
            response.put("success", false);
            response.put("message", "Failed to add user to group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Remove user from group
     */
    @DeleteMapping("/groups/{groupId}/members/{itsNumber}")
    public ResponseEntity<Map<String, Object>> removeUserFromGroup(
            @PathVariable String groupId,
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            groupService.removeUserFromGroup(itsNumber, groupId);

            response.put("success", true);
            response.put("message", "User removed from group successfully");
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Remove user from group failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error removing user from group", e);
            response.put("success", false);
            response.put("message", "Failed to remove user from group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get group members
     */
    @GetMapping("/groups/{groupId}/members")
    public ResponseEntity<Map<String, Object>> getGroupMembers(
            @PathVariable String groupId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            List<String> members = groupService.getGroupMembers(groupId);

            response.put("success", true);
            response.put("members", members);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Get group members failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error fetching group members for groupId: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to fetch group members");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get user's groups
     */
    @GetMapping("/users/{itsNumber}/groups")
    public ResponseEntity<Map<String, Object>> getUserGroups(
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            List<String> groupIds = groupService.getUserGroups(itsNumber);

            // Get full group details
            List<UserGroup> groups = groupIds.stream()
                    .map(groupService::getGroupById)
                    .toList();

            response.put("success", true);
            response.put("groups", groups);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Get user groups failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error fetching groups for user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to fetch user groups");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get group members with details
     */
    @GetMapping("/groups/{groupId}/members-details")
    public ResponseEntity<Map<String, Object>> getGroupMembersWithDetails(
            @PathVariable String groupId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            List<Map<String, Object>> members = groupService.getGroupMembersWithDetails(groupId);

            response.put("success", true);
            response.put("groupId", groupId);
            response.put("members", members);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Get group members details failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error fetching group members details for groupId: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to fetch group members details");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Associate all users to a group
     */
    @PostMapping("/groups/{groupId}/associate-all")
    public ResponseEntity<Map<String, Object>> associateAllUsersToGroup(
            @PathVariable String groupId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            int count = groupService.associateAllUsersToGroup(groupId);

            response.put("success", true);
            response.put("message", count + " users associated with group");
            response.put("count", count);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Associate all users failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error associating all users to group: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to associate users to group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Disassociate all users from a group
     */
    @PostMapping("/groups/{groupId}/disassociate-all")
    public ResponseEntity<Map<String, Object>> disassociateAllUsersFromGroup(
            @PathVariable String groupId,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            int count = groupService.disassociateAllUsersFromGroup(groupId);

            response.put("success", true);
            response.put("message", count + " users disassociated from group");
            response.put("count", count);
            return ResponseEntity.ok(response);

        } catch (IllegalArgumentException e) {
            logger.warn("Disassociate all users failed: {}", e.getMessage());
            response.put("success", false);
            response.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(response);

        } catch (Exception e) {
            logger.error("Error disassociating all users from group: {}", groupId, e);
            response.put("success", false);
            response.put("message", "Failed to disassociate users from group");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ==================== USER MANAGEMENT ENDPOINTS ====================

    /**
     * Get all users with their groups
     */
    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getAllUsers(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            List<Map<String, Object>> users = firebaseService.getAllUsers();

            response.put("success", true);
            response.put("users", users);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching users", e);
            response.put("success", false);
            response.put("message", "Failed to fetch users");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Get user by ITS number
     */
    @GetMapping("/users/{itsNumber}")
    public ResponseEntity<Map<String, Object>> getUserById(
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            Map<String, Object> user = firebaseService.getUserById(itsNumber);

            if (user == null) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            response.put("success", true);
            response.put("user", user);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error fetching user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to fetch user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Update user details
     */
    @PutMapping("/users/{itsNumber}")
    public ResponseEntity<Map<String, Object>> updateUser(
            @PathVariable String itsNumber,
            @RequestBody Map<String, Object> updates,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            // Validate user exists
            if (!firebaseService.isUserPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            firebaseService.updateUser(itsNumber, updates);

            response.put("success", true);
            response.put("message", MessageConstants.USER_UPDATED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error updating user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to update user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Delete user
     */
    @DeleteMapping("/users/{itsNumber}")
    public ResponseEntity<Map<String, Object>> deleteUser(
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            // Validate user exists
            if (!firebaseService.isUserPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            firebaseService.deleteUser(itsNumber);

            response.put("success", true);
            response.put("message", MessageConstants.USER_DELETED);
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error deleting user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to delete user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Enable a single user
     */
    @PutMapping("/users/{itsNumber}/enable")
    public ResponseEntity<Map<String, Object>> enableUser(
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            // Validate user exists
            if (!firebaseService.isUserPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            firebaseService.enableUser(itsNumber);

            response.put("success", true);
            response.put("message", "User enabled successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error enabling user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to enable user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Disable a single user
     */
    @PutMapping("/users/{itsNumber}/disable")
    public ResponseEntity<Map<String, Object>> disableUser(
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            // Validate user exists
            if (!firebaseService.isUserPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            firebaseService.disableUser(itsNumber);

            response.put("success", true);
            response.put("message", "User disabled successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error disabling user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to disable user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Reset a single user to inactive status
     */
    @PutMapping("/users/{itsNumber}/reset")
    public ResponseEntity<Map<String, Object>> resetUser(
            @PathVariable String itsNumber,
            HttpServletRequest request) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            // Validate user exists
            if (!firebaseService.isUserPresent(itsNumber)) {
                response.put("success", false);
                response.put("message", MessageConstants.USER_NOT_FOUND);
                return ResponseEntity.status(HttpStatus.NOT_FOUND).body(response);
            }

            firebaseService.resetUserStatus(itsNumber);

            response.put("success", true);
            response.put("message", "User reset to inactive successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error resetting user: {}", itsNumber, e);
            response.put("success", false);
            response.put("message", "Failed to reset user");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Enable all users
     */
    @PutMapping("/users/enable-all")
    public ResponseEntity<Map<String, Object>> enableAllUsers(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            firebaseService.enableAllUser();

            response.put("success", true);
            response.put("message", "All users enabled successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error enabling all users", e);
            response.put("success", false);
            response.put("message", "Failed to enable all users");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * Disable all users
     */
    @PutMapping("/users/disable-all")
    public ResponseEntity<Map<String, Object>> disableAllUsers(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            extractAdminItsNumber(request);

            firebaseService.disableAllUser();

            response.put("success", true);
            response.put("message", "All users disabled successfully");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error disabling all users", e);
            response.put("success", false);
            response.put("message", "Failed to disable all users");
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    /**
     * ONE-TIME DATA CLEANUP: Remove all groups from all users
     * WARNING: This will remove all group associations from all users
     */
    @PostMapping("/cleanup/remove-all-user-groups")
    public ResponseEntity<Map<String, Object>> removeAllUserGroups(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            String adminItsNumber = extractAdminItsNumber(request);
            logger.warn("Admin {} initiated data cleanup: Removing all groups from all users", adminItsNumber);

            removeAllUserGroupsCleanup.removeAllGroupsFromAllUsers();

            response.put("success", true);
            response.put("message", "Successfully removed all groups from all users");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            logger.error("Error during data cleanup", e);
            response.put("success", false);
            response.put("message", "Failed to remove groups: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // ==================== HELPER METHODS ====================

    /**
     * Extract admin ITS number from JWT token in request
     */
    private String extractAdminItsNumber(HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                throw new JwtException("Missing or invalid Authorization header");
            }

            String token = authHeader.substring(7);
            Claims claims = jwtTokenProvider.parseAndValidateToken(token);
            return claims.getSubject();

        } catch (Exception e) {
            logger.error("Failed to extract admin ITS number from token", e);
            throw new JwtException("Invalid or expired token");
        }
    }
}
