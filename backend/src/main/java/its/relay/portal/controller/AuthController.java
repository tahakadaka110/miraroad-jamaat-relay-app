package its.relay.portal.controller;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import its.relay.portal.model.LoginRequest;
import its.relay.portal.service.FirebaseService;
import org.springframework.beans.factory.annotation.Value;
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
@CrossOrigin(origins = "${cors.allowed.origins:https://localhost:3000}", allowCredentials = "true")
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

        if (firebaseService.isUserActive(itsNumber)) {
            return ResponseEntity.ok(Map.of(
                    "success", false,
                    "message", "User already logged in from another session"
            ));
        }
        // Invalidate existing session before creating new one
        firebaseService.invalidateExistingSession(itsNumber);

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

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(@RequestHeader("Authorization") String authHeader) throws Exception {
        System.out.println("Inside Logout");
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
}