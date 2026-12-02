package com.sebatrejo.resem.backend.config;

import com.google.auth.oauth2.AccessToken;
import com.google.auth.oauth2.GoogleCredentials;
import com.google.cloud.firestore.Firestore;
import com.google.firebase.FirebaseApp;
import com.google.firebase.FirebaseOptions;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.cloud.FirestoreClient;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.io.IOException;
import java.util.Date;
import java.util.Optional;

@Configuration
public class FirebaseConfiguration {

    @Bean
    public FirebaseApp firebaseApp(
            @Value("${firebase.project-id}") String projectId,
            @Value("${firebase.emulator:false}") boolean emulator
    ) throws IOException {
        Optional<FirebaseApp> existingApp = FirebaseApp.getApps().stream()
                .filter(app -> FirebaseApp.DEFAULT_APP_NAME.equals(app.getName()))
                .findFirst();
        if (existingApp.isPresent()) {
            return existingApp.get();
        }

        GoogleCredentials credentials;
        if (emulator) {
            requireEmulatorHost("FIRESTORE_EMULATOR_HOST");
            requireEmulatorHost("FIREBASE_AUTH_EMULATOR_HOST");
            credentials = GoogleCredentials.create(new AccessToken("owner", new Date(253402300799000L)));
        } else {
            credentials = GoogleCredentials.getApplicationDefault();
        }

        FirebaseOptions options = FirebaseOptions.builder()
                .setCredentials(credentials)
                .setProjectId(projectId)
                .build();
        return FirebaseApp.initializeApp(options);
    }

    @Bean
    public Firestore firestore(FirebaseApp firebaseApp) {
        return FirestoreClient.getFirestore(firebaseApp);
    }

    @Bean
    public FirebaseAuth firebaseAuth(FirebaseApp firebaseApp) {
        return FirebaseAuth.getInstance(firebaseApp);
    }

    private void requireEmulatorHost(String variable) {
        if (System.getenv(variable) == null || System.getenv(variable).isBlank()) {
            throw new IllegalStateException(variable + " debe apuntar al emulador cuando se activa el perfil emulator.");
        }
    }
}