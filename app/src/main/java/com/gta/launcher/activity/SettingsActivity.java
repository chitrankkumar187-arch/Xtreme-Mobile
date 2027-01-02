package com.gta.launcher.activity;

import android.content.Intent;
import android.content.pm.PackageInfo;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.CredentialManager;

import com.gta.game.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SettingsActivity extends AppCompatActivity {

    private static final String TAG = "SettingsActivity";

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;
    private ExecutorService executor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        setContentView(R.layout.activity_settings);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();
        executor = Executors.newSingleThreadExecutor();

        Button backButton = findViewById(R.id.settingsBackButton);
        backButton.setOnClickListener(v -> finish());

        Button logoutButton = findViewById(R.id.logoutButton);
        logoutButton.setOnClickListener(v -> confirmLogout());

        loadGeneralInfo();
    }

    /**
     * Fill the GENERAL section: signed-in account,
     * BharatVerse username and app version.
     */
    private void loadGeneralInfo() {

        TextView accountText =
                findViewById(R.id.settingsAccountText);
        TextView usernameText =
                findViewById(R.id.settingsUsernameText);
        TextView versionText =
                findViewById(R.id.settingsVersionText);

        FirebaseUser user = auth.getCurrentUser();

        if (user != null && user.getEmail() != null) {
            accountText.setText("Account: " + user.getEmail());
        }

        if (user != null) {
            firestore
                    .collection("users")
                    .document(user.getUid())
                    .get()
                    .addOnSuccessListener(documentSnapshot -> {

                        String username =
                                documentSnapshot.getString("username");

                        if (username != null) {
                            usernameText.setText(
                                    "Username: @" + username
                            );
                        }
                    })
                    .addOnFailureListener(e ->
                            Log.e(TAG,
                                    "Could not load username", e));
        }

        try {
            PackageInfo packageInfo =
                    getPackageManager()
                            .getPackageInfo(getPackageName(), 0);

            versionText.setText(
                    "Version: " + packageInfo.versionName
            );

        } catch (Exception e) {
            Log.e(TAG, "Could not read app version", e);
        }
    }

    private void confirmLogout() {

        new AlertDialog.Builder(this)
                .setTitle("Log out?")
                .setMessage(
                        "You will need to sign in with Google again "
                                + "to play."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Log out",
                        (dialog, which) -> logout())
                .show();
    }

    private void logout() {

        // Clear the Credential Manager state too, so the
        // next sign-in shows the full account picker and
        // does not silently reuse this account.
        CredentialManager credentialManager =
                CredentialManager.create(this);

        credentialManager.clearCredentialStateAsync(
                new ClearCredentialStateRequest(),
                null,
                executor,
                new androidx.credentials.CredentialManagerCallback<
                        Void,
                        androidx.credentials.exceptions
                                .ClearCredentialException>() {

                    @Override
                    public void onResult(Void result) {
                        Log.d(TAG, "Credential state cleared");
                    }

                    @Override
                    public void onError(
                            androidx.credentials.exceptions
                                    .ClearCredentialException e) {

                        Log.e(TAG,
                                "Clearing credential state failed",
                                e);
                    }
                }
        );

        auth.signOut();

        Toast.makeText(
                this,
                "Logged out",
                Toast.LENGTH_SHORT
        ).show();

        Intent intent =
                new Intent(
                        SettingsActivity.this,
                        LoginActivity.class
                );

        intent.addFlags(
                Intent.FLAG_ACTIVITY_NEW_TASK
                        | Intent.FLAG_ACTIVITY_CLEAR_TASK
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
