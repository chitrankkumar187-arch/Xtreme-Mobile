package com.gta.launcher.activity;

import android.app.Activity;
import android.content.Intent;
import android.os.Build;
import android.os.Bundle;
import android.os.Environment;
import android.provider.Settings;
import android.util.Log;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.gta.game.R;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.EventListener;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;

import android.net.Uri;
import android.content.pm.PackageManager;
import android.os.Looper;
import android.os.Handler;

public class MainActivity extends AppCompatActivity {

    private static final String TAG = "MainActivity";

    private FirebaseAuth auth;
    private FirebaseFirestore firestore;

    private TextView usernameText;
    private TextView gcText;
    private Button startButton;
    private Button settingsButton;

    private Handler handler =
            new Handler(Looper.getMainLooper());

    private boolean storagePermissionGranted = false;

    private final ActivityResultLauncher<String[]> requestStoragePermissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestMultiplePermissions(),
                    permissions -> {

                        boolean allGranted = true;

                        for (Boolean granted : permissions.values()) {
                            if (!granted) {
                                allGranted = false;
                                break;
                            }
                        }

                        if (allGranted) {
                            storagePermissionGranted = true;

                            Log.d(TAG,
                                    "Storage permissions granted");

                        } else {

                            storagePermissionGranted = false;

                            Toast.makeText(
                                    this,
                                    "Storage permission is required.",
                                    Toast.LENGTH_LONG
                            ).show();

                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                requestManageStoragePermission();
                            }
                        }
                    }
            );

    private final ActivityResultLauncher<Intent> manageStorageLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.StartActivityForResult(),
                    result -> {

                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

                            if (Environment.isExternalStorageManager()) {

                                storagePermissionGranted = true;

                                Log.d(TAG,
                                        "Manage storage permission granted");

                            } else {

                                storagePermissionGranted = false;

                                Toast.makeText(
                                        this,
                                        "Full storage access is required.",
                                        Toast.LENGTH_LONG
                                ).show();
                            }
                        }
                    }
            );

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setFullScreenMode();

        setContentView(R.layout.main_activity);

        auth = FirebaseAuth.getInstance();
        firestore = FirebaseFirestore.getInstance();

        initViews();
        setupClickListeners();
        checkAndRequestStoragePermission();
        loadAccountData();
    }

    private void initViews() {

        usernameText =
                findViewById(R.id.usernameText);

        gcText =
                findViewById(R.id.gcText);

        startButton =
                findViewById(R.id.startButton);

        settingsButton =
                findViewById(R.id.settingsButton);
    }

    private void setupClickListeners() {

        startButton.setOnClickListener(v -> {

            v.animate()
                    .scaleX(0.92f)
                    .scaleY(0.92f)
                    .setDuration(80)
                    .withEndAction(() -> {

                        v.animate()
                                .scaleX(1f)
                                .scaleY(1f)
                                .setDuration(80)
                                .start();

                    })
                    .start();

            openServerSelection();
        });

        settingsButton.setOnClickListener(v ->
                startActivity(
                        new Intent(
                                MainActivity.this,
                                SettingsActivity.class
                        )
                )
        );
    }

    private void loadAccountData() {

        FirebaseUser user =
                auth.getCurrentUser();

        if (user == null) {

            Toast.makeText(
                    this,
                    "Account session expired.",
                    Toast.LENGTH_LONG
            ).show();

            Intent intent =
                    new Intent(
                            MainActivity.this,
                            LoginActivity.class
                    );

            intent.addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK
                            | Intent.FLAG_ACTIVITY_CLEAR_TASK
            );

            startActivity(intent);
            finish();
            return;
        }

        firestore
                .collection("users")
                .document(user.getUid())
                .addSnapshotListener(
                        new EventListener<DocumentSnapshot>() {

                            @Override
                            public void onEvent(
                                    DocumentSnapshot snapshot,
                                    FirebaseFirestoreException error) {

                                if (error != null) {

                                    Log.e(
                                            TAG,
                                            "Account listener failed",
                                            error
                                    );

                                    return;
                                }

                                if (snapshot == null ||
                                        !snapshot.exists()) {

                                    return;
                                }

                                String username =
                                        snapshot.getString("username");

                                Long gc =
                                        snapshot.getLong("gc");

                                if (username != null) {

                                    usernameText.setText(
                                            "@" + username
                                    );
                                }

                                long gcValue =
                                        gc != null ? gc : 0L;

                                gcText.setText(
                                        "GC  " + gcValue
                                );
                            }
                        }
                );
    }

    private void openServerSelection() {

        if (!storagePermissionGranted) {

            checkAndRequestStoragePermission();

            Toast.makeText(
                    this,
                    "Allow storage access, then press START again.",
                    Toast.LENGTH_SHORT
            ).show();

            return;
        }

        Intent intent =
                new Intent(
                        MainActivity.this,
                        ServerSelectionActivity.class
                );

        startActivity(intent);
    }

    private void checkAndRequestStoragePermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            if (Environment.isExternalStorageManager()) {

                storagePermissionGranted = true;

            } else {

                requestManageStoragePermission();
            }

        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {

            String[] permissions;

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {

                permissions = new String[]{
                        android.Manifest.permission.READ_MEDIA_IMAGES,
                        android.Manifest.permission.READ_MEDIA_VIDEO,
                        android.Manifest.permission.READ_MEDIA_AUDIO
                };

            } else {

                permissions = new String[]{
                        android.Manifest.permission.READ_EXTERNAL_STORAGE,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                };
            }

            boolean allGranted = true;

            for (String permission : permissions) {

                if (ContextCompat.checkSelfPermission(
                        this,
                        permission
                ) != PackageManager.PERMISSION_GRANTED) {

                    allGranted = false;
                    break;
                }
            }

            if (allGranted) {

                storagePermissionGranted = true;

            } else {

                requestStoragePermissionLauncher.launch(
                        permissions
                );
            }

        } else {

            storagePermissionGranted = true;
        }
    }

    private void requestManageStoragePermission() {

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

            try {

                Intent intent =
                        new Intent(
                                Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION
                        );

                intent.setData(
                        Uri.parse(
                                "package:" + getPackageName()
                        )
                );

                manageStorageLauncher.launch(intent);

            } catch (Exception e) {

                Intent intent =
                        new Intent(
                                Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION
                        );

                manageStorageLauncher.launch(intent);
            }
        }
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

            getWindow().setStatusBarColor(
                    android.graphics.Color.TRANSPARENT
            );

            getWindow().setNavigationBarColor(
                    android.graphics.Color.TRANSPARENT
            );

        } catch (Exception e) {

            Log.e(TAG,
                    "Fullscreen error",
                    e);
        }
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {

        super.onWindowFocusChanged(hasFocus);

        if (hasFocus) {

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
        }
    }

    @Override
    protected void onDestroy() {

        super.onDestroy();

        handler.removeCallbacksAndMessages(null);
    }
}
