package com.gta.launcher.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;

import com.gta.game.R;
import com.google.android.libraries.identity.googleid.GetGoogleIdOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static com.google.android.libraries.identity.googleid.GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL;

public class LoginActivity extends AppCompatActivity {

    private static final String TAG = "LoginActivity";

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private CredentialManager credentialManager;

    private ExecutorService executor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_login);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        credentialManager = CredentialManager.create(this);
        executor = Executors.newSingleThreadExecutor();

        Button googleButton = findViewById(R.id.googleSignInButton);

        googleButton.setOnClickListener(v -> startGoogleSignIn());

        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser != null) {
            checkExistingProfile(currentUser);
        }
    }

    private void startGoogleSignIn() {
    requestGoogleCredential(true);
    }

    private void requestGoogleCredential(boolean authorizedOnly) {

    String serverClientId =
            getString(R.string.default_web_client_id);

    GetGoogleIdOption googleIdOption =
            new GetGoogleIdOption.Builder()
                    .setServerClientId(serverClientId)
                    .setFilterByAuthorizedAccounts(authorizedOnly)
                    .setAutoSelectEnabled(false)
                    .build();

    GetCredentialRequest request =
            new GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build();

    credentialManager.getCredentialAsync(
            this,
            request,
            null,
            executor,
            new androidx.credentials.CredentialManagerCallback<
                    GetCredentialResponse,
                    androidx.credentials.exceptions.GetCredentialException>() {

                @Override
                public void onResult(GetCredentialResponse result) {
                    handleCredential(result.getCredential());
                }

                @Override
                public void onError(
                        androidx.credentials.exceptions.GetCredentialException e) {

                    Log.e(TAG,
                            "Credential request failed: "
                                    + e.getClass().getName()
                                    + " / "
                                    + e.getMessage(),
                            e);

                    if (e instanceof androidx.credentials.exceptions.NoCredentialException
                            && authorizedOnly) {

                        Log.d(TAG,
                                "No authorized Google account found. Retrying with all accounts.");

                        runOnUiThread(() ->
                                requestGoogleCredential(false)
                        );

                        return;
                    }

                    runOnUiThread(() ->
                            Toast.makeText(
                                    LoginActivity.this,
                                    "Google Sign-In failed: "
                                            + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show()
                    );
                }
            }
    );
    }

    private void handleCredential(Credential credential) {

    if (!(credential instanceof CustomCredential)) {
        Log.e(TAG, "Unknown credential type");
        return;
    }

    CustomCredential customCredential =
            (CustomCredential) credential;

    if (!TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(
            customCredential.getType())) {

        Log.e(TAG, "Credential is not Google ID token");
        return;
    }

    try {

        GoogleIdTokenCredential googleCredential =
                GoogleIdTokenCredential.createFrom(
                        customCredential.getData()
                );

        String idToken = googleCredential.getIdToken();

        firebaseAuthWithGoogle(idToken);

    } catch (Exception e) {

        Log.e(TAG,
                "Google token parsing/auth credential failed",
                e);

        runOnUiThread(() ->
                Toast.makeText(
                        LoginActivity.this,
                        "Google Sign-In failed",
                        Toast.LENGTH_LONG
                ).show()
        );
    }
    }

    private void firebaseAuthWithGoogle(String idToken) {

        AuthCredential credential =
                GoogleAuthProvider.getCredential(
                        idToken,
                        null
                );

        auth.signInWithCredential(credential)
                .addOnCompleteListener(
                        this,
                        task -> {

                            if (!task.isSuccessful()) {

                                Log.e(TAG,
                                        "Firebase Google auth failed",
                                        task.getException());

                                Toast.makeText(
                                        this,
                                        "Login failed",
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            FirebaseUser user =
                                    auth.getCurrentUser();

                            if (user != null) {
                                checkExistingProfile(user);
                            }
                        }
                );
    }

    private void checkExistingProfile(
            @NonNull FirebaseUser user) {

        firestore
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(
                        documentSnapshot -> {

                            if (documentSnapshot.exists()) {

                                openHome();

                            } else {

                                openUsernameSetup();
                            }
                        })
                .addOnFailureListener(
                        e -> {

                            Log.e(TAG,
                                    "Firestore check failed",
                                    e);

                            Toast.makeText(
                                    this,
                                    "Could not check account",
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                );
    }

    private void openUsernameSetup() {

        Intent intent =
                new Intent(
                        LoginActivity.this,
                        UsernameActivity.class
                );

        startActivity(intent);
        finish();
    }

    private void openHome() {

        Intent intent =
                new Intent(
                        LoginActivity.this,
                        MainActivity.class
                );

        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
