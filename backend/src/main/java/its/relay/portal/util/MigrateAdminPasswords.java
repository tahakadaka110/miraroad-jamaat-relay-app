package its.relay.portal.util;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.DocumentSnapshot;
import com.google.cloud.firestore.Firestore;
import com.google.cloud.firestore.QueryDocumentSnapshot;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Utility to migrate admin users from plain-text passwords to BCrypt hashed passwords
 *
 * Usage:
 * 1. Set FIREBASE_CREDENTIALS_BASE64 environment variable
 * 2. Run: ./mvnw compile exec:java -Dexec.mainClass="its.relay.portal.util.MigrateAdminPasswords"
 */
public class MigrateAdminPasswords {

    public static void main(String[] args) {
        try {
            // Initialize Firebase
            String base64Credentials = "ewogICJ0eXBlIjogInNlcnZpY2VfYWNjb3VudCIsCiAgInByb2plY3RfaWQiOiAibWlyYS1yb2FkLWphbWFhdC1yZWxheSIsCiAgInByaXZhdGVfa2V5X2lkIjogIjdkODEzY2VhZTIyOGU4OWQ4MDQwMWM3MGJkNzlkYjZiMjE1NDU1Y2MiLAogICJwcml2YXRlX2tleSI6ICItLS0tLUJFR0lOIFBSSVZBVEUgS0VZLS0tLS1cbk1JSUV2QUlCQURBTkJna3Foa2lHOXcwQkFRRUZBQVNDQktZd2dnU2lBZ0VBQW9JQkFRQ3BZbUtBOEpUZHRXdHNcbmFzemphd3VJTnR1MDBFQThQdm4zOFA2aklKRWRJdWkxYkExTWllWnY4N0pkUFlwMmZTUi9LRXNsZnRlRWNZOXJcbm1zWVgzUVpvd2FweGMyQW5EUGwwVnF4UUVyVlNSd2pneWNRU25Jb2JNUmxFZGlDSVJqSkM1QzhYS2k3emlGblpcblpWT0hsQnZib1k1UjFRbzZ1VGROT0ptbnRaSnEvL1lMUDgyemU0TVNqU0pLdGNlZmduYWd2bVNKb2puQUpaMGhcbnFTZE1ONm5JTHREYkZTT0Q5YjNoUllzNkNzVDBNZVJTOGtoR3p4UUpHLzV1b2UzVEpnVkg3OTRjc2FaYjBnMFhcblFQaHlBam0zeDRMdlY2WEduU3pYNlZWYS9ROWRtRWxmK0xqMnVLdU10NXp6WDYrNlpsWk9PRnFXTXVqc05jeTlcbk9HRG1DOFBkQWdNQkFBRUNnZ0VBSkQxSjhPZElHbFUxeWdqaGxDaHpXNjNNL05idlgxUmorOEdpWVRsWEFzSlVcbnduZi9NbWh3bG5RdnJaWThtUlEyS2tSdkszTURYakZEcTVSK0hGM3NBSjZxdmtJZWlNeFVWS2swalo4ckR4TG1cbm1kMWhKMUE1bGc2L3BxK1ZUMEtoZjBFOXQvbU0rUXFybW9EOHlZMk5Ga1R1NDZBdVk1ajc5WGdPRzkwVG1mT1hcblQ0L3BJTU1TS3J6N2FOZXE5a1NIK1JOT3ZSdnRRQ2NvNXhLbHF1bHZyNU52SzY5b1ZqUEJVbHE1SnVzYlg2RThcbjJBVzNLVWZOY1BRMURSMGFDalpieGlTc1R6N2duLy8vc3l1ZG42MnVtbW1HNG5HQXQzUFl4QlRvc1NhanRZbUZcbjJyeExpTUJYYTFXL1RDU0Y5ZmJzckhWcEtDc1V5Si9XbzhLdDVBODErd0tCZ1FEUjRteGhFTC9hajBsQVAwbGZcbkVWa2NKTXJBamIyQmQ3T1pUWisvVURaSVhSbE0zdEw3WHlzUjJLWmM3dEZEZVNNS0RNU0JGbm9mSEM5d2dBZ2xcbjBVVGxZcU9EYnlERlo2ZjVYNjJOOE0xVVBrbjF6dnc1OGNjVDdWQ3kzWEFOcFp0aElXTFJBR2ZSWTRvWnQ0M1ZcbnYvMzd1S1ppaVpHYTBZRGhFT2FqOUFkMG13S0JnUURPbWVqdHJZSzBhVDdKVVZ1cmNZaWJ4WTFyVXFIMFA3WHhcbkRoME9ZajhaVE4yS3l4Yk50aUZYTytFZ29CbVBBN0pKWlEwczkxNWErekNRYlc4WjVYcy9QQ2FuS1M5cjd2VnJcbkVWN1djcVpSS202c3kzMEZoQ1UyaGNQWWZJVzNINjJiWWxKK2JENlN1WGNVVzFoS1BGYVQxVlZsb1dYKzlCdVdcbmV5THNNUjlrNXdLQmdDOWlleTErNXBHbGY5Z3RjWmN4QjNrL0pUZEx5TmtOK1ZKSElDWEZLancwS0o0ZVFHdllcbkZKVTI0SGhpd29RRk9VL3ZpZjNLNFU5Y3dha1lmcjVxL0s3OUVnVitkVnVjQjJSWm9ZbEdNRlV3cXVvQURSblhcbjZDWXJrZWlQN2RobTV5bUtyQkNia3RUSE1FcVdFa09MMFArZnRKRFNsampweTdzRVljM3FMalM1QW9HQVNJUDNcbklPMkU4Z1A2Mkxpb3YxMWpRS0d2aUpzQlkzUzFUTDNTYndrRzhyOXJCMXRQVHJiOXJ0dkNvaXZ2cktYMGZ4UnJcbjhudUU3OVE0OElpb3RXTTV4akU3cy9LZHhYbWpSSWhkVEZJRGxIdWJTeVZGWlpsRFlvYkMvZ3ArK0k2eTVkWTFcbjlFL1VDclgwV1AzUzJJT2pNOUp1WGZTdmt6UmxOb1ZUOWFrc1JzTUNnWUJTdEdTR28vc2wyL29NK0VjbEtjUVBcbmhUR0pOZDRWN1BqQVBmd1JmSG1rWlh1NlVBYUVMK01NRjJGcjUxVHVrZUJqYUhNS1IvaFVTU1N1RlBkRlF0YkVcbnBycGVncVBBalI2TmJSb1k5ellmbEdYRUZ0TTErSzBrMkFLYmtPSmhpNkZWUUl1TVRGNUpOSU43UWowbHBzdHBcbmVodmdkSmttSEx1YjVtU1dzNU56SHc9PVxuLS0tLS1FTkQgUFJJVkFURSBLRVktLS0tLVxuIiwKICAiY2xpZW50X2VtYWlsIjogImZpcmViYXNlLWFkbWluc2RrLWZic3ZjQG1pcmEtcm9hZC1qYW1hYXQtcmVsYXkuaWFtLmdzZXJ2aWNlYWNjb3VudC5jb20iLAogICJjbGllbnRfaWQiOiAiMTA0MDg4Mzc5MjIxNzA3OTk4MjI3IiwKICAiYXV0aF91cmkiOiAiaHR0cHM6Ly9hY2NvdW50cy5nb29nbGUuY29tL28vb2F1dGgyL2F1dGgiLAogICJ0b2tlbl91cmkiOiAiaHR0cHM6Ly9vYXV0aDIuZ29vZ2xlYXBpcy5jb20vdG9rZW4iLAogICJhdXRoX3Byb3ZpZGVyX3g1MDlfY2VydF91cmwiOiAiaHR0cHM6Ly93d3cuZ29vZ2xlYXBpcy5jb20vb2F1dGgyL3YxL2NlcnRzIiwKICAiY2xpZW50X3g1MDlfY2VydF91cmwiOiAiaHR0cHM6Ly93d3cuZ29vZ2xlYXBpcy5jb20vcm9ib3QvdjEvbWV0YWRhdGEveDUwOS9maXJlYmFzZS1hZG1pbnNkay1mYnN2YyU0MG1pcmEtcm9hZC1qYW1hYXQtcmVsYXkuaWFtLmdzZXJ2aWNlYWNjb3VudC5jb20iLAogICJ1bml2ZXJzZV9kb21haW4iOiAiZ29vZ2xlYXBpcy5jb20iCn0K";

            byte[] decodedBytes = Base64.getDecoder().decode(base64Credentials);
            InputStream serviceAccount = new ByteArrayInputStream(decodedBytes);

            FirebaseOptions options = FirebaseOptions.builder()
                    .setCredentials(GoogleCredentials.fromStream(serviceAccount))
                    .build();

            if (FirebaseApp.getApps().isEmpty()) {
                FirebaseApp.initializeApp(options);
            }

            Firestore firestore = FirestoreClient.getFirestore();
            BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

            System.out.println("=".repeat(80));
            System.out.println("Admin Password Migration Tool");
            System.out.println("=".repeat(80));
            System.out.println();

            // Fetch all admin documents
            List<QueryDocumentSnapshot> admins = firestore.collection("admins")
                    .get()
                    .get()
                    .getDocuments();

            if (admins.isEmpty()) {
                System.out.println("No admin users found in Firestore.");
                return;
            }

            System.out.println("Found " + admins.size() + " admin user(s):");
            System.out.println();

            int migrated = 0;
            int skipped = 0;
            int errors = 0;

            for (QueryDocumentSnapshot admin : admins) {
                String itsNumber = admin.getId();
                String name = admin.getString("name");
                String passwordHash = admin.getString("passwordHash");
                String oldPassword = admin.getString("password");

                System.out.println("ITS: " + itsNumber + " | Name: " + name);

                // Case 1: Already has passwordHash - skip
                if (passwordHash != null && !passwordHash.isEmpty()) {
                    System.out.println("  ✓ Already migrated (has passwordHash)");
                    skipped++;
                    System.out.println();
                    continue;
                }

                // Case 2: Has old password field - migrate
                if (oldPassword != null && !oldPassword.isEmpty()) {
                    try {
                        String hash = passwordEncoder.encode(oldPassword);

                        Map<String, Object> updates = new HashMap<>();
                        updates.put("passwordHash", hash);

                        firestore.collection("admins")
                                .document(itsNumber)
                                .update(updates)
                                .get();

                        System.out.println("  ✓ Migrated successfully!");
                        System.out.println("    Old password: " + oldPassword);
                        System.out.println("    New hash: " + hash);
                        migrated++;
                    } catch (Exception e) {
                        System.out.println("  ✗ ERROR: " + e.getMessage());
                        errors++;
                    }
                    System.out.println();
                    continue;
                }

                // Case 3: No password at all
                System.out.println("  ⚠ WARNING: No password or passwordHash found!");
                System.out.println("    You need to manually set a password for this admin.");
                errors++;
                System.out.println();
            }

            System.out.println("=".repeat(80));
            System.out.println("Migration Summary:");
            System.out.println("  Migrated: " + migrated);
            System.out.println("  Skipped: " + skipped);
            System.out.println("  Errors: " + errors);
            System.out.println("=".repeat(80));

            if (migrated > 0) {
                System.out.println();
                System.out.println("✓ Migration complete! You can now login with the same passwords.");
                System.out.println("  The 'password' field has been converted to 'passwordHash'.");
            }

        } catch (Exception e) {
            System.err.println("ERROR: " + e.getMessage());
            e.printStackTrace();
            System.exit(1);
        }
    }
}
