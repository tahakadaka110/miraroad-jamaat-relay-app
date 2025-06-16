package its.relay.portal.controller;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import its.relay.portal.model.AdminLoginRequest;
import its.relay.portal.model.BulkUserRequest;
import its.relay.portal.service.FirebaseService;
import its.relay.portal.service.AdminFirebaseService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import javax.annotation.PostConstruct;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@CrossOrigin(origins = "${cors.allowed.origins:http://localhost:3000}", allowCredentials = "true")
public class AdminAuthController {

    @Value("${jwt.secret.string}")
    private String jwtSecretString;

    @Value("${jwt.expiry.hours:3}")
    private int jwtExpiryHours;

    private SecretKey secretKey;
    private final FirebaseService firebaseService;
    private final AdminFirebaseService adminFirebaseService;

    public AdminAuthController(FirebaseService firebaseService, AdminFirebaseService adminFirebaseService) {
        this.firebaseService = firebaseService;
        this.adminFirebaseService = adminFirebaseService;
    }

    @PostConstruct
    public void init() {
        secretKey = Keys.hmacShaKeyFor(jwtSecretString.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> adminLogin(@RequestBody AdminLoginRequest request) throws Exception {
        String itsNumber = request.getItsNumber();
        String password = request.getPassword();

        Map<String, Object> response = new HashMap<>();

        // Validate admin credentials
        if (!adminFirebaseService.isValidAdmin(itsNumber)) {
            response.put("success", false);
            response.put("message", "Invalid Admin ITS Number");
            return ResponseEntity.ok(response);
        }

        // Check password (you can implement more sophisticated password checking)
        if (!adminFirebaseService.validateAdminPassword(itsNumber, password)) {
            response.put("success", false);
            response.put("message", "Invalid Admin Password");
            return ResponseEntity.ok(response);
        }

        // Create JWT token for admin
        String token = Jwts.builder()
                .setSubject("ADMIN_" + itsNumber)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiryHours * 60 * 60 * 1000L))
                .claim("role", "ADMIN")
                .signWith(secretKey)
                .compact();

        // Save admin session
        adminFirebaseService.saveAdminSession(itsNumber, token);

        response.put("success", true);
        response.put("token", token);
        response.put("message", "Admin login successful");
        return ResponseEntity.ok(response);
    }

    @GetMapping("/profile")
    public ResponseEntity<Map<String, Object>> getAdminProfile(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                response.put("success", false);
                response.put("message", "Missing or invalid Authorization header");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String token = authHeader.substring(7);

            // Parse and validate JWT token
            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

            String subject = claims.getSubject();

            // Extract admin ITS number (remove ADMIN_ prefix)
            if (!subject.startsWith("ADMIN_")) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            String adminItsNumber = subject.substring(6); // Remove "ADMIN_" prefix

            // Check if token is valid in database
            if (!adminFirebaseService.isAdminTokenValid(adminItsNumber, token)) {
                response.put("success", false);
                response.put("message", "Invalid or expired admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Get admin profile
            Map<String, Object> adminProfile = adminFirebaseService.getAdminProfile(adminItsNumber);

            response.put("success", true);
            response.put("admin", adminProfile);
            return ResponseEntity.ok(response);

        } catch (JwtException e) {
            response.put("success", false);
            response.put("message", "Invalid JWT token: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Profile fetch failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @GetMapping("/dashboard-stats")
    public ResponseEntity<Map<String, Object>> getDashboardStats(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            String adminItsNumber = validateAdminToken(request);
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
            response.put("success", false);
            response.put("message", "Failed to fetch dashboard stats: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> adminLogout(@RequestHeader("Authorization") String authHeader) {
        Map<String, Object> response = new HashMap<>();

        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = Jwts.parserBuilder()
                        .setSigningKey(secretKey)
                        .build()
                        .parseClaimsJws(token)
                        .getBody();

                String subject = claims.getSubject();
                if (subject.startsWith("ADMIN_")) {
                    String adminItsNumber = subject.substring(6);
                    adminFirebaseService.invalidateAdminSession(adminItsNumber);
                }
            } catch (Exception e) {
                // Token already invalid, still return success
            }
        }

        response.put("success", true);
        response.put("message", "Admin logged out successfully");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/bulk-create")
    public ResponseEntity<Map<String, Object>> bulkCreateUsers(
            @RequestBody BulkUserRequest request,
            HttpServletRequest httpRequest) {

        Map<String, Object> response = new HashMap<>();

        try {
            // Validate admin token
            String adminItsNumber = validateAdminToken(httpRequest);
            if (adminItsNumber == null) {
                response.put("success", false);
                response.put("message", "Invalid admin token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            Map<String, String> userResults = new HashMap<>();
            String[] itsNumbers = request.getItsNumbers().split(",");

            for (String rawIts : itsNumbers) {
                String itsNumber = rawIts.trim();
                try {
                    if (firebaseService.isUserPresent(itsNumber)) {
                        userResults.put(itsNumber, "User already exists");
                        continue;
                    }

                    firebaseService.createUser(itsNumber);
                    userResults.put(itsNumber, "Created successfully");

                } catch (Exception e) {
                    userResults.put(itsNumber, "Error: " + e.getMessage());
                }
            }

            response.put("success", true);
            response.put("results", userResults);
            response.put("message", "Bulk user creation completed");
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Bulk creation failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    // Helper method to validate admin token and extract ITS number
    private String validateAdminToken(HttpServletRequest request) {
        try {
            String authHeader = request.getHeader("Authorization");

            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                return null;
            }

            String token = authHeader.substring(7);

            Claims claims = Jwts.parserBuilder()
                    .setSigningKey(secretKey)
                    .build()
                    .parseClaimsJws(token)
                    .getBody();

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
            return null;
        }
    }
}