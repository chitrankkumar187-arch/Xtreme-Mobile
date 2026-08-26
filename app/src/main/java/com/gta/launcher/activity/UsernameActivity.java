package com.gta.launcher.activity;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import android.view.inputmethod.EditorInfo;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.gta.game.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.Transaction;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class UsernameActivity extends AppCompatActivity {

    private static final String TAG = "UsernameActivity";

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    private EditText usernameInput;
    private Button createUsernameButton;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setFullScreenMode();
        setContentView(R.layout.activity_username);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        usernameInput = findViewById(R.id.usernameInput);
        createUsernameButton = findViewById(R.id.createUsernameButton);
        progressBar = findViewById(R.id.usernameProgress);

        FirebaseUser user = auth.getCurrentUser();

        // The user must already be authenticated through Google.
        if (user == null) {
            Toast.makeText(
                    this,
                    "Please sign in with Google first.",
                    Toast.LENGTH_LONG
            ).show();

            finish();
            return;
        }

        setupUsernameInput();
        
        createUsernameButton.setOnClickListener(
            v -> createUsername()
        );
        
        usernameInput.setOnEditorActionListener((v, actionId, event) -> {
            
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                createUsername();
                return true;
            }
            
            return false;
        });
    }

    private void setupUsernameInput() {

        usernameInput.addTextChangedListener(
                new TextWatcher() {

                    @Override
                    public void beforeTextChanged(
                            CharSequence s,
                            int start,
                            int count,
                            int after) {
                    }

                    @Override
                    public void onTextChanged(
                            CharSequence s,
                            int start,
                            int before,
                            int count) {

                        // Keep the field lowercase.
                        String current = s.toString();

                        if (!current.equals(current.toLowerCase(Locale.US))) {

                            int cursorPosition =
                                    usernameInput.getSelectionStart();

                            usernameInput.setText(
                                    current.toLowerCase(Locale.US)
                            );

                            if (cursorPosition >= 0
                                    && cursorPosition <= usernameInput.length()) {

                                usernameInput.setSelection(
                                        cursorPosition
                                );
                            }
                        }
                    }

                    @Override
                    public void afterTextChanged(Editable s) {
                    }
                }
        );
    }

    private void createUsername() {

        FirebaseUser user = auth.getCurrentUser();

        if (user == null) {
            showError("Google account is not signed in.");
            return;
        }

        String username =
                usernameInput.getText()
                        .toString()
                        .trim()
                        .toLowerCase(Locale.US);

        /*
         * Requirement:
         * lowercase English letters only.
         */
        if (!username.matches("^[a-z]+$")) {

            usernameInput.setError(
                    "Use lowercase letters a-z only."
            );

            return;
        }

        /*
         * Keep the username reasonably sized.
         */
        if (username.length() < 3) {

            usernameInput.setError(
                    "Username must be at least 3 letters."
            );

            return;
        }

        if (username.length() > 24) {

            usernameInput.setError(
                    "Username must not exceed 24 letters."
            );

            return;
        }

        setLoading(true);

        final String uid = user.getUid();
        final String email =
                user.getEmail() != null
                        ? user.getEmail()
                        : "";

        final String displayName =
                user.getDisplayName() != null
                        ? user.getDisplayName()
                        : "";

        DocumentReference usernameRef =
                firestore
                        .collection("usernames")
                        .document(username);

        DocumentReference userRef =
                firestore
                        .collection("users")
                        .document(uid);

        firestore.runTransaction(
                transaction -> {

                    /*
                     * FIRST perform all reads.
                     *
                     * Firestore transactions require reads
                     * before writes.
                     */
                    DocumentSnapshot usernameSnapshot =
                            transaction.get(usernameRef);

                    DocumentSnapshot existingUserSnapshot =
                            transaction.get(userRef);

                    /*
                     * Someone already owns this username.
                     */
                    if (usernameSnapshot.exists()) {

                        throw new FirebaseFirestoreException(
                                "USERNAME_TAKEN",
                                FirebaseFirestoreException.Code.ABORTED
                        );
                    }

                    /*
                     * A profile already exists for this UID.
                     * This protects against accidental duplicate
                     * profile creation.
                     */
                    if (existingUserSnapshot.exists()) {

                        throw new FirebaseFirestoreException(
                                "PROFILE_EXISTS",
                                FirebaseFirestoreException.Code.ABORTED
                        );
                    }

                    /*
                     * Create username reservation.
                     */
                    Map<String, Object> usernameData =
                            new HashMap<>();

                    usernameData.put("uid", uid);

                    transaction.set(
                            usernameRef,
                            usernameData
                    );

                    /*
                     * Create user's profile.
                     */
                    Map<String, Object> userData =
                            new HashMap<>();

                    userData.put(
                            "username",
                            username
                    );

                    userData.put(
                        "gc",
                        0L
                    );

                    userData.put(
                            "email",
                            email
                    );

                    userData.put(
                            "displayName",
                            displayName
                    );

                    userData.put(
                            "createdAt",
                            FieldValue.serverTimestamp()
                    );

                    userData.put(
                            "lastLogin",
                            FieldValue.serverTimestamp()
                    );

                    transaction.set(
                            userRef,
                            userData
                    );

                    return null;
                }
        )
        .addOnSuccessListener(
                unused -> {

                    setLoading(false);

                    Toast.makeText(
                            this,
                            "Account created successfully!",
                            Toast.LENGTH_SHORT
                    ).show();

                    openHome();
                }
        )
        .addOnFailureListener(
                e -> {

                    setLoading(false);

                    Log.e(
                            TAG,
                            "Username transaction failed",
                            e
                    );

                    if (e instanceof FirebaseFirestoreException) {

                        FirebaseFirestoreException exception =
                                (FirebaseFirestoreException) e;

                        /*
                         * We used ABORTED specifically for
                         * username/profile conflicts.
                         */
                        if ("USERNAME_TAKEN".equals(
                                exception.getMessage())) {

                            usernameInput.setError(
                                    "Username is already taken."
                            );

                            Toast.makeText(
                                    this,
                                    "Choose another username.",
                                    Toast.LENGTH_SHORT
                            ).show();

                            return;
                        }

                        if ("PROFILE_EXISTS".equals(
                                exception.getMessage())) {

                            openHome();
                            return;
                        }
                    }

                    showError(
                            "Could not create account. Check your internet connection."
                    );
                }
        );
    }

    private void openHome() {

        startActivity(
                new android.content.Intent(
                        UsernameActivity.this,
                        MainActivity.class
                )
        );

        finish();
    }

    private void setLoading(boolean loading) {

        createUsernameButton.setEnabled(!loading);
        usernameInput.setEnabled(!loading);

        progressBar.setVisibility(
                loading
                        ? View.VISIBLE
                        : View.GONE
        );
    }

    private void showError(String message) {

        Toast.makeText(
                this,
                message,
                Toast.LENGTH_LONG
        ).show();
    }

    private void setFullScreenMode() {

        try {

            getWindow()
                    .getDecorView()
                    .setSystemUiVisibility(
                            View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                                    | View.SYSTEM_UI_FLAG_FULLSCREEN
                                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    );

            getWindow().setFlags(
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS
            );

        } catch (Exception e) {

            Log.e(
                    TAG,
                    "Fullscreen setup failed",
                    e
            );
        }
    }
}
