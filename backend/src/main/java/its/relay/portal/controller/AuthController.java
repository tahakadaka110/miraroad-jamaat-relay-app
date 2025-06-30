package its.relay.portal.controller;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import its.relay.portal.model.LoginRequest;
import its.relay.portal.model.BulkUserRequest;
import its.relay.portal.service.FirebaseService;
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
@RequestMapping("/api")
@CrossOrigin(origins = "${cors.allowed.origins:http://localhost:3000}", allowCredentials = "true")
public class AuthController {

    @Value("${jwt.secret.string}")
    private String jwtSecretString;

    @Value("${jwt.expiry.hours:3}")
    private int jwtExpiryHours;

    private SecretKey secretKey;
    private final FirebaseService firebaseService;

    public AuthController(FirebaseService firebaseService) {
        this.firebaseService = firebaseService;
    }

    @PostConstruct
    public void init() {
        secretKey = Keys.hmacShaKeyFor(jwtSecretString.getBytes(StandardCharsets.UTF_8));
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@RequestBody LoginRequest request) throws Exception {
        String itsNumber = request.getItsNumber();

        if (!firebaseService.isValidITSNumber(itsNumber)) {
            return ResponseEntity.ok(Map.of("success", false, "message", "Invalid ITS Number"));
        }

        if (firebaseService.isUserDisabled(itsNumber)) {
            return ResponseEntity.ok(Map.of("success", false, "message", "ITS Number has been disabled"));
        }

        if (firebaseService.isUserActive(itsNumber)) {
            return ResponseEntity.ok(Map.of("success", false, "message", "User already logged in on another device"));
        }

        // Create JWT token
        String token = Jwts.builder()
                .setSubject(itsNumber)
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + jwtExpiryHours * 60 * 60 * 1000L))
                .signWith(secretKey)
                .compact();

        firebaseService.saveSession(itsNumber, token);

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("token", token);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validateToken(HttpServletRequest request) {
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

            String itsNumber = claims.getSubject();

            // Check if token is valid in Firebase/database - TODO Check for token expiry
            if (!firebaseService.isTokenValid(itsNumber, token)) {
                response.put("success", false);
                response.put("message", "Invalid or expired token");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            if (!firebaseService.isValidITSNumber(itsNumber)) {
                response.put("success", false);
                response.put("message", "Invalid ITS Number");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            if (firebaseService.isUserDisabled(itsNumber)) {
                response.put("success", false);
                response.put("message", "ITS Number has been disabled");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);
            }

            // Token is valid
            response.put("success", true);
            response.put("message", "Token is valid");

            return ResponseEntity.ok(response);

        } catch (JwtException e) {
            // JWT parsing failed
            response.put("success", false);
            response.put("message", "Invalid JWT token: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(response);

        } catch (Exception e) {
            // General error
            response.put("success", false);
            response.put("message", "Token validation failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(@RequestHeader("Authorization") String authHeader) throws Exception {
        if (authHeader != null && authHeader.startsWith("Bearer ")) {
            String token = authHeader.substring(7);
            try {
                Claims claims = Jwts.parserBuilder()
                        .setSigningKey(secretKey)
                        .build()
                        .parseClaimsJws(token)
                        .getBody();

                String itsNumber = claims.getSubject();
                firebaseService.invalidateExistingSession(itsNumber);
                firebaseService.updateUserActivity(itsNumber, false);
            } catch (Exception e) {
                // Token already invalid, still return success
            }
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Logged out"));
    }

   /* @PostMapping("/bulk-create")
    public ResponseEntity<Map<String, Object>> bulkCreateUsers(@RequestBody BulkUserRequest request) {
        Map<String, Object> response = new HashMap<>();
        Map<String, String> userResults = new HashMap<>();

        try {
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
            return ResponseEntity.ok(response);

        } catch (Exception e) {
            response.put("success", false);
            response.put("message", "Bulk creation failed: " + e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(response);
        }
    }*/

    @GetMapping("/getStream")
    public ResponseEntity<Map<String, Object>> getStream(HttpServletRequest request) {
        Map<String, Object> response = new HashMap<>();
        try {
            String videoId = firebaseService.getCurrentLiveVideoId();
            System.out.println(videoId);

            if (videoId == null || videoId.isEmpty()) {
                return ResponseEntity.ok(Map.of("success", true, "videoId", ""));
            }

            return ResponseEntity.ok(Map.of("success", true, "videoId", videoId));

        } catch (Exception e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to fetch stream info"));
        }
    }


}