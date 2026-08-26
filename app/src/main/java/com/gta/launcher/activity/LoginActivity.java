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
import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.google.firebase.auth.AuthCredential;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.GoogleAuthProvider;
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

        /*
         * If Firebase already has a signed-in user,
         * check whether the BharatVerse profile exists.
         */
        FirebaseUser currentUser = auth.getCurrentUser();

        if (currentUser != null) {
            checkExistingProfile(currentUser);
        }
    }

    /**
     * Main Google sign-in entry point.
     *
     * First try the normal Credential Manager bottom-sheet
     * flow with previously authorized Google accounts.
     */
    private void startGoogleSignIn() {
        requestAuthorizedAccounts();
    }

    /**
     * Step 1:
     * Ask Credential Manager for accounts that have already
     * authorized this application.
     */
    private void requestAuthorizedAccounts() {

        String serverClientId =
                getString(R.string.default_web_client_id);

        GetGoogleIdOption googleIdOption =
                new GetGoogleIdOption.Builder()
                        .setServerClientId(serverClientId)
                        .setFilterByAuthorizedAccounts(true)
                        .setAutoSelectEnabled(false)
                        .build();

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build();

        Log.d(TAG, "Requesting authorized Google accounts");

        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                executor,
                new androidx.credentials.CredentialManagerCallback<
                        GetCredentialResponse,
                        androidx.credentials.exceptions.GetCredentialException>() {

                    @Override
                    public void onResult(
                            GetCredentialResponse result) {

                        Log.d(TAG,
                                "Authorized account credential received");

                        handleCredential(
                                result.getCredential()
                        );
                    }

                    @Override
                    public void onError(
                            androidx.credentials.exceptions.GetCredentialException e) {

                        Log.e(
                                TAG,
                                "Authorized account request failed: "
                                        + e.getClass().getName()
                                        + " / "
                                        + e.getMessage(),
                                e
                        );

                        /*
                         * No authorized account:
                         * try all accounts on the device.
                         */
                        if (e instanceof androidx.credentials.exceptions.NoCredentialException) {

                            Log.d(
                                    TAG,
                                    "No authorized account. Trying all Google accounts."
                            );

                            runOnUiThread(
                                    () -> requestAllGoogleAccounts()
                            );

                            return;
                        }

                        showCredentialError(e);
                    }
                }
        );
    }

    /**
     * Step 2:
     * Ask for Google accounts without the authorization filter.
     *
     * This is the normal new-user/signup fallback.
     */
    private void requestAllGoogleAccounts() {

        String serverClientId =
                getString(R.string.default_web_client_id);

        GetGoogleIdOption googleIdOption =
                new GetGoogleIdOption.Builder()
                        .setServerClientId(serverClientId)
                        .setFilterByAuthorizedAccounts(false)
                        .setAutoSelectEnabled(false)
                        .build();

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(googleIdOption)
                        .build();

        Log.d(TAG, "Requesting all available Google accounts");

        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                executor,
                new androidx.credentials.CredentialManagerCallback<
                        GetCredentialResponse,
                        androidx.credentials.exceptions.GetCredentialException>() {

                    @Override
                    public void onResult(
                            GetCredentialResponse result) {

                        Log.d(
                                TAG,
                                "Google account credential received"
                        );

                        handleCredential(
                                result.getCredential()
                        );
                    }

                    @Override
                    public void onError(
                            androidx.credentials.exceptions.GetCredentialException e) {

                        Log.e(
                                TAG,
                                "All-account request failed: "
                                        + e.getClass().getName()
                                        + " / "
                                        + e.getMessage(),
                                e
                        );

                        /*
                         * If Credential Manager still has no
                         * credential, use the explicit
                         * Sign in with Google button flow.
                         */
                        if (e instanceof androidx.credentials.exceptions.NoCredentialException) {

                            Log.d(
                                    TAG,
                                    "No Credential Manager credential. "
                                            + "Falling back to explicit Google Sign-In."
                            );

                            runOnUiThread(
                                    () -> requestExplicitGoogleSignIn()
                            );

                            return;
                        }

                        showCredentialError(e);
                    }
                }
        );
    }

    /**
     * Step 3:
     * Explicit Sign in with Google flow.
     *
     * This is the fallback designed for cases where the
     * normal Credential Manager credential flow cannot
     * provide a credential.
     */
    private void requestExplicitGoogleSignIn() {

        String serverClientId =
                getString(R.string.default_web_client_id);

        GetSignInWithGoogleOption googleOption =
                new GetSignInWithGoogleOption.Builder(
                        serverClientId
                )
                        .build();

        GetCredentialRequest request =
                new GetCredentialRequest.Builder()
                        .addCredentialOption(googleOption)
                        .build();

        Log.d(
                TAG,
                "Launching explicit Sign in with Google flow"
        );

        credentialManager.getCredentialAsync(
                this,
                request,
                null,
                executor,
                new androidx.credentials.CredentialManagerCallback<
                        GetCredentialResponse,
                        androidx.credentials.exceptions.GetCredentialException>() {

                    @Override
                    public void onResult(
                            GetCredentialResponse result) {

                        Log.d(
                                TAG,
                                "Explicit Google credential received"
                        );

                        handleCredential(
                                result.getCredential()
                        );
                    }

                    @Override
                    public void onError(
                            androidx.credentials.exceptions.GetCredentialException e) {

                        Log.e(
                                TAG,
                                "Explicit Google sign-in failed: "
                                        + e.getClass().getName()
                                        + " / "
                                        + e.getMessage(),
                                e
                        );

                        showCredentialError(e);
                    }
                }
        );
    }

    /**
     * Convert returned Credential into Google ID token,
     * then authenticate that token with Firebase.
     */
    private void handleCredential(Credential credential) {

        if (!(credential instanceof CustomCredential)) {

            Log.e(
                    TAG,
                    "Credential is not CustomCredential"
            );

            showSimpleError(
                    "Google returned an unsupported credential."
            );

            return;
        }

        CustomCredential customCredential =
                (CustomCredential) credential;

        if (!TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(
                customCredential.getType())) {

            Log.e(
                    TAG,
                    "Credential type is not Google ID token: "
                            + customCredential.getType()
            );

            showSimpleError(
                    "Google credential type is unsupported."
            );

            return;
        }

        try {

            GoogleIdTokenCredential googleCredential =
                    GoogleIdTokenCredential.createFrom(
                            customCredential.getData()
                    );

            String idToken =
                    googleCredential.getIdToken();

            if (idToken == null || idToken.isEmpty()) {

                Log.e(
                        TAG,
                        "Google ID token is empty"
                );

                showSimpleError(
                        "Google returned an empty ID token."
                );

                return;
            }

            Log.d(
                    TAG,
                    "Google ID token received successfully"
            );

            firebaseAuthWithGoogle(idToken);

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Failed to parse Google credential",
                    e
            );

            showSimpleError(
                    "Google Sign-In failed."
            );
        }
    }

    /**
     * Authenticate Google ID token using Firebase.
     */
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

                                Log.e(
                                        TAG,
                                        "Firebase Google authentication failed",
                                        task.getException()
                                );

                                String errorMessage =
                                        task.getException() != null
                                                ? task.getException().getMessage()
                                                : "Unknown Firebase error";

                                Toast.makeText(
                                        this,
                                        "Firebase login failed: "
                                                + errorMessage,
                                        Toast.LENGTH_LONG
                                ).show();

                                return;
                            }

                            FirebaseUser user =
                                    auth.getCurrentUser();

                            if (user != null) {

                                Log.d(
                                        TAG,
                                        "Firebase authentication successful. UID="
                                                + user.getUid()
                                );

                                checkExistingProfile(user);

                            } else {

                                showSimpleError(
                                        "Firebase user was not returned."
                                );
                            }
                        }
                );
    }

    /**
     * Check whether this Firebase UID already has
     * a BharatVerse profile.
     */
    private void checkExistingProfile(
            @NonNull FirebaseUser user) {

        Log.d(
                TAG,
                "Checking BharatVerse profile for UID="
                        + user.getUid()
        );

        firestore
                .collection("users")
                .document(user.getUid())
                .get()
                .addOnSuccessListener(
                        documentSnapshot -> {

                            if (documentSnapshot.exists()) {

                                Log.d(
                                        TAG,
                                        "Existing BharatVerse account found"
                                );

                                openHome();

                            } else {

                                Log.d(
                                        TAG,
                                        "No BharatVerse profile found. "
                                                + "Opening username setup."
                                );

                                openUsernameSetup();
                            }
                        }
                )
                .addOnFailureListener(
                        e -> {

                            Log.e(
                                    TAG,
                                    "Firestore profile check failed",
                                    e
                            );

                            Toast.makeText(
                                    this,
                                    "Could not check BharatVerse account: "
                                            + e.getMessage(),
                                    Toast.LENGTH_LONG
                            ).show();
                        }
                );
    }

    /**
     * Open username creation for first-time users.
     */
    private void openUsernameSetup() {

        Intent intent =
                new Intent(
                        LoginActivity.this,
                        UsernameActivity.class
                );

        startActivity(intent);
        finish();
    }

    /**
     * Open existing launcher home.
     */
    private void openHome() {

        Intent intent =
                new Intent(
                        LoginActivity.this,
                        MainActivity.class
                );

        startActivity(intent);
        finish();
    }

    /**
     * Display detailed Credential Manager errors during
     * development so we can diagnose provider problems.
     */
    private void showCredentialError(
            androidx.credentials.exceptions.GetCredentialException e) {

        final String message =
                e.getClass().getSimpleName()
                        + ": "
                        + (e.getMessage() != null
                        ? e.getMessage()
                        : "Unknown credential error");

        runOnUiThread(
                () -> Toast.makeText(
                        LoginActivity.this,
                        message,
                        Toast.LENGTH_LONG
                ).show()
        );
    }

    private void showSimpleError(String message) {

        runOnUiThread(
                () -> Toast.makeText(
                        LoginActivity.this,
                        message,
                        Toast.LENGTH_LONG
                ).show()
        );
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        if (executor != null) {
            executor.shutdownNow();
        }
    }
}
