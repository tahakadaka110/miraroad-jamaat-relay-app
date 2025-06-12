package its.relay.portal.controller;

import its.relay.portal.service.ZoomService;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
@CrossOrigin(origins = "${cors.allowed.origins:https://localhost:3000}", allowCredentials = "true")
public class ZoomController {

    private static final Logger logger = LoggerFactory.getLogger(ZoomController.class);

    private final ZoomService zoomService;

    public ZoomController(ZoomService zoomService) {
        this.zoomService = zoomService;
    }

    @PostMapping("/zoom-signature")
    public ResponseEntity<Map<String, Object>> getZoomSignature(HttpServletRequest request) {
        try {
            // Get the authenticated user's ITS number from request attribute
            String itsNumber = (String) request.getAttribute("itsNumber");

            if (itsNumber == null || itsNumber.isEmpty()) {
                logger.warn("Zoom signature requested without valid authentication");
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("success", false, "message", "Authentication required"));
            }

            Map<String, Object> zoomCredentials = zoomService.generateZoomSignature(itsNumber);

            logger.info("Zoom signature generated successfully for user: {}", itsNumber);
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", zoomCredentials
            ));

        } catch (IllegalArgumentException e) {
            logger.error("Invalid Zoom configuration: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                    .body(Map.of("success", false, "message", "Invalid configuration"));

        } catch (Exception e) {
            logger.error("Failed to generate Zoom signature", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate Zoom signature"));
        }
    }

    @GetMapping("/zoom-config")
    public ResponseEntity<Map<String, Object>> getZoomConfig() {
        try {
            Map<String, Object> config = zoomService.getPublicZoomConfig();
            return ResponseEntity.ok(Map.of(
                    "success", true,
                    "data", config
            ));
        } catch (Exception e) {
            logger.error("Failed to get Zoom configuration", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to get configuration"));
        }
    }
}