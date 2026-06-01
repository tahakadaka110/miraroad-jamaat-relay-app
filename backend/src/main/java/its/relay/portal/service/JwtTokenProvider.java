package its.relay.portal.service;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.Date;

/**
 * Centralized JWT token provider service
 * Eliminates code duplication across controllers and filters
 */
@Component
public class JwtTokenProvider {

    private static final Logger logger = LoggerFactory.getLogger(JwtTokenProvider.class);

    @Value("${jwt.secret.string}")
    private String jwtSecretString;

    @Value("${jwt.expiry.hours:3}")
    private int jwtExpiryHours;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        if (jwtSecretString == null || jwtSecretString.length() < 32) {
            throw new IllegalStateException("JWT secret must be at least 32 characters long");
        }
        secretKey = Keys.hmacShaKeyFor(jwtSecretString.getBytes(StandardCharsets.UTF_8));
        logger.info("JWT Token Provider initialized with {}hour expiry", jwtExpiryHours);
    }

    /**
     * Create JWT token for regular user
     */
    public String createUserToken(String itsNumber) {
        return Jwts.builder()
                .subject(itsNumber)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiryHours * 60 * 60 * 1000L))
                .signWith(secretKey)
                .compact();
    }

    /**
     * Create JWT token for admin user
     */
    public String createAdminToken(String itsNumber) {
        return Jwts.builder()
                .subject("ADMIN_" + itsNumber)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + jwtExpiryHours * 60 * 60 * 1000L))
                .claim("role", "ADMIN")
                .signWith(secretKey)
                .compact();
    }

    /**
     * Parse and validate JWT token
     * @throws JwtException if token is invalid or expired
     */
    public Claims parseAndValidateToken(String token) throws JwtException {
        return Jwts.parser()
                .verifyWith(secretKey)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Extract subject (ITS number) from token without full validation
     * Useful for logging/debugging
     */
    public String getSubjectFromToken(String token) {
        try {
            Claims claims = parseAndValidateToken(token);
            return claims.getSubject();
        } catch (JwtException e) {
            logger.warn("Failed to extract subject from token: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Check if token is expired
     */
    public boolean isTokenExpired(String token) {
        try {
            Claims claims = parseAndValidateToken(token);
            return claims.getExpiration().before(new Date());
        } catch (JwtException e) {
            return true;
        }
    }
}
