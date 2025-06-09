package its.relay.portal.service;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import io.jsonwebtoken.security.Keys;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import javax.annotation.PostConstruct;
import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

@Service
public class ZoomService {

    private static final Logger logger = LoggerFactory.getLogger(ZoomService.class);

    @Value("${zoom.sdk.key}")
    private String sdkKey;

    @Value("${zoom.sdk.secret}")
    private String sdkSecret;

    @Value("${zoom.meeting.number}")
    private String meetingNumber;

    @Value("${zoom.meeting.password}")
    private String meetingPassword;

    @Value("${zoom.meeting.role:0}")
    private int defaultRole;

    @Value("${zoom.signature.expiry.hours:2}")
    private int signatureExpiryHours;

    private SecretKey secretKey;

    @PostConstruct
    public void init() {
        validateConfiguration();
        this.secretKey = Keys.hmacShaKeyFor(sdkSecret.getBytes(StandardCharsets.UTF_8));
        logger.info("ZoomService initialized successfully");
    }

    public Map<String, Object> generateZoomSignature(String itsNumber) {
        validateConfiguration();

        long currentTime = System.currentTimeMillis() / 1000;
        long expirationTime = currentTime + (signatureExpiryHours * 60 * 60);

        Map<String, Object> claims = new HashMap<>();
        claims.put("appKey", sdkKey);
        claims.put("sdkKey", sdkKey);
        claims.put("mn", meetingNumber);
        claims.put("role", defaultRole);
        claims.put("iat", currentTime);
        claims.put("exp", expirationTime);
        claims.put("tokenExp", expirationTime);
        claims.put("video_webrtc_mode", 0);

        String signature = Jwts.builder()
                .setHeaderParam("alg", "HS256")
                .setHeaderParam("typ", "JWT")
                .setClaims(claims)
                .signWith(secretKey, SignatureAlgorithm.HS256)
                .compact();

        Map<String, Object> response = new HashMap<>();
        response.put("signature", signature);
        response.put("sdkKey", sdkKey);
        response.put("meetingNumber", meetingNumber);
        response.put("password", meetingPassword);
        response.put("userName", itsNumber);
        response.put("role", defaultRole);
        response.put("expiresAt", expirationTime);

        logger.debug("Zoom signature generated for user: {}", itsNumber);
        return response;
    }

    public Map<String, Object> getPublicZoomConfig() {
        Map<String, Object> config = new HashMap<>();
        config.put("sdkKey", sdkKey);
        config.put("meetingNumber", meetingNumber);
        config.put("hasPassword", StringUtils.hasText(meetingPassword));
        return config;
    }

    private void validateConfiguration() {
        if (!StringUtils.hasText(sdkKey)) {
            throw new IllegalArgumentException("Zoom SDK key is not configured");
        }
        if (!StringUtils.hasText(sdkSecret)) {
            throw new IllegalArgumentException("Zoom SDK secret is not configured");
        }
        if (!StringUtils.hasText(meetingNumber)) {
            throw new IllegalArgumentException("Zoom meeting number is not configured");
        }
    }
}