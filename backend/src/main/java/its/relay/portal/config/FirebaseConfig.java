package its.relay.portal.config;

import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;

@Configuration
public class FirebaseConfig {

    @Value("${firebase.credentials.base64}")
    private String firebaseCredsBase64;

    @Bean
    public Firestore firestore() throws IOException {

        //1. Load Credentials
        byte[] decodedCreds = Base64.getDecoder().decode(firebaseCredsBase64);

        // 2. Build GoogleCredentials from the service account
        GoogleCredentials credentials = GoogleCredentials.fromStream(new ByteArrayInputStream(decodedCreds));

        // 3. Create FirebaseOptions
        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .build();

        // 4. Initialize FirebaseApp only if not already initialized
        if (FirebaseApp.getApps().isEmpty()) {
            FirebaseApp.initializeApp(options);
        }

        // 5. Return the Firestore instance
        return FirestoreClient.getFirestore();
    }
}