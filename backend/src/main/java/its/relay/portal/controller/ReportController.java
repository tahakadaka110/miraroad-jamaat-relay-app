package its.relay.portal.controller;

import com.google.cloud.Timestamp;
import its.relay.portal.service.AdminFirebaseService;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.*;

@RestController
@RequestMapping("/api/v1/admin/reports")
@CrossOrigin(origins = "*", allowedHeaders = "*", exposedHeaders = {"Content-Disposition", "Authorization"})
public class ReportController {

    private static final Logger logger = LoggerFactory.getLogger(ReportController.class);

    private final AdminFirebaseService adminFirebaseService;

    @Value("${features.reports.enabled:false}")
    private boolean reportsEnabled;

    public ReportController(AdminFirebaseService adminFirebaseService) {
        this.adminFirebaseService = adminFirebaseService;
    }

    /**
     * Download Total Users Report (with groups)
     */
    @GetMapping("/total-users")
    public ResponseEntity<?> downloadTotalUsersReport() {
        if (!reportsEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Reports feature is not enabled"));
        }

        try {
            List<Map<String, Object>> users = adminFirebaseService.getAllUsersWithGroups();

            byte[] excelBytes = generateUserReport(users, "Total Users Report");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=Total_Users_Report.xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);

        } catch (Exception e) {
            logger.error("Error generating total users report", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate report"));
        }
    }

    /**
     * Download Enabled Users Report
     */
    @GetMapping("/enabled-users")
    public ResponseEntity<?> downloadEnabledUsersReport() {
        if (!reportsEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Reports feature is not enabled"));
        }

        try {
            List<Map<String, Object>> users = adminFirebaseService.getEnabledUsers();

            byte[] excelBytes = generateUserReport(users, "Enabled Users Report");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=Enabled_Users_Report.xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);

        } catch (Exception e) {
            logger.error("Error generating enabled users report", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate report"));
        }
    }

    /**
     * Download Disabled Users Report
     */
    @GetMapping("/disabled-users")
    public ResponseEntity<?> downloadDisabledUsersReport() {
        if (!reportsEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Reports feature is not enabled"));
        }

        try {
            List<Map<String, Object>> users = adminFirebaseService.getDisabledUsers();

            byte[] excelBytes = generateUserReport(users, "Disabled Users Report");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=Disabled_Users_Report.xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);

        } catch (Exception e) {
            logger.error("Error generating disabled users report", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate report"));
        }
    }

    /**
     * Download Active Users Report
     */
    @GetMapping("/active-users")
    public ResponseEntity<?> downloadActiveUsersReport() {
        if (!reportsEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Reports feature is not enabled"));
        }

        try {
            List<Map<String, Object>> users = adminFirebaseService.getActiveUsers();

            byte[] excelBytes = generateUserReport(users, "Active Users Report");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=Active_Users_Report.xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);

        } catch (Exception e) {
            logger.error("Error generating active users report", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate report"));
        }
    }

    /**
     * Download Event-Based Login Report (All Time)
     */
    @GetMapping("/event-login/{eventId}")
    public ResponseEntity<?> downloadEventLoginReport(@PathVariable String eventId) {
        if (!reportsEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Reports feature is not enabled"));
        }

        try {
            List<Map<String, Object>> loginData = adminFirebaseService.getEventLoginData(eventId);

            byte[] excelBytes = generateEventLoginReport(loginData, eventId, "All Time");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=Event_Login_Report_" + eventId + ".xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);

        } catch (Exception e) {
            logger.error("Error generating event login report for event: {}", eventId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate report"));
        }
    }

    /**
     * Download Today's Login Report for a specific event
     */
    @GetMapping("/today-login/{eventId}")
    public ResponseEntity<?> downloadTodayLoginReport(@PathVariable String eventId) {
        if (!reportsEnabled) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Reports feature is not enabled"));
        }

        try {
            List<Map<String, Object>> loginData = adminFirebaseService.getTodayEventLoginData(eventId);

            byte[] excelBytes = generateEventLoginReport(loginData, eventId, "Today");

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.parseMediaType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
            headers.add("Content-Disposition", "attachment; filename=Today_Login_Report_" + eventId + ".xlsx");

            return ResponseEntity.ok()
                    .headers(headers)
                    .body(excelBytes);

        } catch (Exception e) {
            logger.error("Error generating today's login report for event: {}", eventId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("success", false, "message", "Failed to generate report"));
        }
    }

    /**
     * Generate Excel report for user data (with groups)
     */
    private byte[] generateUserReport(List<Map<String, Object>> users, String reportTitle) throws IOException {
        logger.info("Generating {} with {} users", reportTitle, users.size());

        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet(reportTitle);

        // Create header style
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 12);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"ITS Number", "Name", "Mobile Number", "Enabled", "Groups", "Last Login Time", "Created At"};

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, 5000);
        }

        // Date format
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // Fill data rows
        int rowNum = 1;
        for (Map<String, Object> user : users) {
            Row row = sheet.createRow(rowNum++);

            // Handle ITS Number - try multiple field names
            String itsNumber = getString(user, "itsNumber");
            if (itsNumber == null || itsNumber.isEmpty()) {
                itsNumber = getString(user, "itsId");
            }
            if (itsNumber == null || itsNumber.isEmpty()) {
                itsNumber = getString(user, "its");
            }
            row.createCell(0).setCellValue(itsNumber);

            row.createCell(1).setCellValue(getString(user, "name"));

            row.createCell(2).setCellValue(getString(user, "phone"));

            // Handle "enable" field which is stored as "Y" or "N" string
            String enableValue = getString(user, "enable");
            row.createCell(3).setCellValue("Y".equals(enableValue) ? "Yes" : "No");

            // Get groups as comma-separated string
            @SuppressWarnings("unchecked")
            List<String> groups = (List<String>) user.get("groups");
            String groupsStr = (groups != null && !groups.isEmpty()) ? String.join(", ", groups) : "No Groups";
            row.createCell(4).setCellValue(groupsStr);

            // Format dates - Handle both Firestore Timestamp and Java Date
            // Use "lastActivity" field (not "lastLoginTime")
            Object lastActivityObj = user.get("lastActivity");
            if (lastActivityObj instanceof Timestamp) {
                Timestamp timestamp = (Timestamp) lastActivityObj;
                row.createCell(5).setCellValue(dateFormat.format(timestamp.toDate()));
            } else if (lastActivityObj instanceof Date) {
                row.createCell(5).setCellValue(dateFormat.format((Date) lastActivityObj));
            } else {
                // Leave blank if no value
                row.createCell(5).setCellValue("");
            }

            Object createdAtObj = user.get("createdAt");
            if (createdAtObj instanceof Timestamp) {
                Timestamp timestamp = (Timestamp) createdAtObj;
                row.createCell(6).setCellValue(dateFormat.format(timestamp.toDate()));
            } else if (createdAtObj instanceof Date) {
                row.createCell(6).setCellValue(dateFormat.format((Date) createdAtObj));
            } else {
                // Leave blank if no value
                row.createCell(6).setCellValue("");
            }
        }

        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        // Write to byte array
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        workbook.write(outputStream);
        workbook.close();

        logger.info("Generated Excel report with {} data rows (plus 1 header row)", rowNum - 1);
        return outputStream.toByteArray();
    }

    /**
     * Generate Excel report for event login data
     */
    private byte[] generateEventLoginReport(List<Map<String, Object>> loginData, String eventId, String timeRange) throws IOException {
        Workbook workbook = new XSSFWorkbook();
        Sheet sheet = workbook.createSheet("Event Login Report");

        // Create header style
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 12);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Event ID", "ITS Number", "User Name", "Mobile Number", "Login Time"};

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
            sheet.setColumnWidth(i, 5000);
        }

        // Date format
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss");

        // Fill data rows
        int rowNum = 1;
        for (Map<String, Object> login : loginData) {
            Row row = sheet.createRow(rowNum++);

            row.createCell(0).setCellValue(getString(login, "eventId"));
            row.createCell(1).setCellValue(getString(login, "itsNumber"));
            row.createCell(2).setCellValue(getString(login, "userName"));
            row.createCell(3).setCellValue(getString(login, "phone"));

            Object loginTimeObj = login.get("loginTime");
            if (loginTimeObj instanceof Timestamp) {
                Timestamp timestamp = (Timestamp) loginTimeObj;
                row.createCell(4).setCellValue(dateFormat.format(timestamp.toDate()));
            } else if (loginTimeObj instanceof Date) {
                row.createCell(4).setCellValue(dateFormat.format((Date) loginTimeObj));
            } else {
                row.createCell(4).setCellValue("-");
            }
        }

        // Auto-size columns
        for (int i = 0; i < headers.length; i++) {
            sheet.autoSizeColumn(i);
        }

        // Write to byte array
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        workbook.write(outputStream);
        workbook.close();

        return outputStream.toByteArray();
    }

    // Helper methods
    private String getString(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value == null) {
            return "";
        }
        // Handle both String and Number types
        String strValue = value.toString().trim();
        return strValue.isEmpty() ? "" : strValue;
    }

    private boolean getBoolean(Map<String, Object> map, String key) {
        Object value = map.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        return false;
    }
}
