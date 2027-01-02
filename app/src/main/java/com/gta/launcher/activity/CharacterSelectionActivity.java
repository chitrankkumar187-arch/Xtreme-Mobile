package com.gta.launcher.activity;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.gta.game.R;
import com.gta.game.SAMP;
import com.gta.launcher.util.SampSettings;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.FieldValue;

import java.io.File;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import android.text.InputFilter;

public class CharacterSelectionActivity extends AppCompatActivity {

    private static final String TAG =
            "CharacterSelection";

    private FirebaseFirestore firestore;
    private FirebaseUser user;

    private String serverId;

    private LinearLayout slot1;
    private LinearLayout slot2;
    private LinearLayout slot3;

    private TextView slot1Text;
    private TextView slot2Text;
    private TextView slot3Text;

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(
                R.layout.activity_character_selection
        );

        firestore =
                FirebaseFirestore.getInstance();

        user =
                FirebaseAuth.getInstance()
                        .getCurrentUser();

        serverId =
                getIntent().getStringExtra("serverId");

        if (serverId == null) {
            serverId = "server01";
        }

        initViews();

        loadCharacters();
    }

    private void initViews() {

        slot1 =
                findViewById(R.id.slot1);

        slot2 =
                findViewById(R.id.slot2);

        slot3 =
                findViewById(R.id.slot3);

        slot1Text =
                findViewById(R.id.slot1Text);

        slot2Text =
                findViewById(R.id.slot2Text);

        slot3Text =
                findViewById(R.id.slot3Text);

        slot1.setOnClickListener(
                v -> handleSlotClick(1)
        );

        slot2.setOnClickListener(
                v -> handleSlotClick(2)
        );

        slot3.setOnClickListener(
                v -> handleSlotClick(3)
        );
    }

    private DocumentReference characterRef(int slot) {

        return firestore
                .collection("users")
                .document(user.getUid())
                .collection("servers")
                .document(serverId)
                .collection("characters")
                .document("slot" + slot);
    }

    private void loadCharacters() {

        if (user == null) {
            finish();
            return;
        }

        loadSlot(1, slot1Text);
        loadSlot(2, slot2Text);
        loadSlot(3, slot3Text);
    }

    private void loadSlot(
            int slot,
            TextView textView) {

        characterRef(slot)
                .addSnapshotListener(
                        (snapshot, error) -> {

                            if (error != null) {

                                Log.e(
                                        TAG,
                                        "Failed loading slot "
                                                + slot,
                                        error
                                );

                                return;
                            }

                            if (snapshot != null &&
                                    snapshot.exists()) {

                                String nickname =
                                        snapshot.getString(
                                                "nickname"
                                        );

                                textView.setText(
                                        nickname != null
                                                ? nickname
                                                : "EMPTY"
                                );

                            } else {

                                textView.setText(
                                        "EMPTY\nCREATE"
                                );
                            }
                        }
                );
    }

    private void handleSlotClick(int slot) {

        characterRef(slot)
                .get()
                .addOnSuccessListener(
                        snapshot -> {

                            if (snapshot.exists()) {

                                String nickname =
                                        snapshot.getString(
                                                "nickname"
                                        );

                                if (nickname != null) {

                                    connectWithCharacter(
                                            nickname
                                    );
                                }

                            } else {

                                showCreateCharacterDialog(
                                        slot
                                );
                            }
                        }
                )
                .addOnFailureListener(
                        e -> Toast.makeText(
                                this,
                                "Failed to load character.",
                                Toast.LENGTH_SHORT
                        ).show()
                );
    }

    private void showCreateCharacterDialog(
            int slot) {

        EditText input =
                new EditText(this);

        input.setSingleLine(true);
        input.setHint(
                "Example: Chitrank_Yadav"
        );
        input.setFilters(
            new InputFilter[]{
                new InputFilter.LengthFilter(24)
            }
        );

        LinearLayout container =
                new LinearLayout(this);

        container.setPadding(
                40,
                10,
                40,
                0
        );

        container.addView(input);

        AlertDialog dialog =
                new AlertDialog.Builder(this)
                        .setTitle(
                                "Create Character " + slot
                        )
                        .setMessage(
                                "Nickname format:\nChitrank_Yadav"
                        )
                        .setView(container)
                        .setNegativeButton(
                                "CANCEL",
                                null
                        )
                        .setPositiveButton(
                                "CREATE",
                                null
                        )
                        .create();

        dialog.setOnShowListener(
                d -> {

                    Button create =
                            dialog.getButton(
                                    AlertDialog.BUTTON_POSITIVE
                            );

                    create.setOnClickListener(
                            v -> {

                                String nickname =
                                        input.getText()
                                                .toString()
                                                .trim();

                                createCharacter(
                                        slot,
                                        nickname,
                                        dialog
                                );
                            }
                    );
                }
        );

        dialog.show();
    }

    private void createCharacter(
        int slot,
        String nickname,
        AlertDialog dialog) {

      final String finalNickname =
              nickname.trim();
  
      if (!finalNickname.matches(
              "^[A-Z][a-z]+_[A-Z][a-z]+$"
      )) {
  
          Toast.makeText(
                  this,
                  "Use format: Chitrank_Yadav",
                  Toast.LENGTH_LONG
          ).show();
  
          return;
      }
  
      final String normalized =
              finalNickname.toLowerCase(Locale.US);
  
      String reservationId =
              serverId + "_" + normalized;
  
      DocumentReference reservationRef =
              firestore
                      .collection(
                              "serverCharacterNames"
                      )
                      .document(reservationId);
  
      DocumentReference character =
              characterRef(slot);
  
      Map<String, Object> charData =
              new HashMap<>();
  
      charData.put(
              "nickname",
              finalNickname
      );
  
      charData.put(
              "createdAt",
              FieldValue.serverTimestamp()
      );
  
      firestore.runTransaction(
              transaction -> {
  
                  DocumentSnapshot reserved =
                          transaction.get(
                                  reservationRef
                          );
  
                  DocumentSnapshot existingSlot =
                          transaction.get(
                                  character
                          );
  
                  if (reserved.exists()) {
  
                      throw new FirebaseFirestoreException(
                              "NICKNAME_TAKEN",
                              FirebaseFirestoreException.Code.ABORTED
                      );
                  }
  
                  if (existingSlot.exists()) {
  
                      throw new FirebaseFirestoreException(
                              "SLOT_ALREADY_USED",
                              FirebaseFirestoreException.Code.ABORTED
                      );
                  }
  
                  Map<String, Object> reservation =
                          new HashMap<>();
  
                  reservation.put(
                          "uid",
                          user.getUid()
                  );
  
                  reservation.put(
                          "slot",
                          slot
                  );
  
                  reservation.put(
                          "nickname",
                          finalNickname
                  );
  
                  reservation.put(
                          "normalizedNickname",
                          normalized
                  );
  
                  transaction.set(
                          reservationRef,
                          reservation
                  );
  
                  transaction.set(
                          character,
                          charData
                  );
  
                  return null;
              }
      )
      .addOnSuccessListener(
              unused -> {
  
                  dialog.dismiss();
  
                  Toast.makeText(
                          this,
                          "Character created!",
                          Toast.LENGTH_SHORT
                  ).show();
              }
      )
      .addOnFailureListener(
              e -> {
  
                  if (e instanceof FirebaseFirestoreException) {
  
                      String message =
                              e.getMessage();
  
                      if ("NICKNAME_TAKEN"
                              .equals(message)) {
  
                          Toast.makeText(
                                  this,
                                  "Nickname already exists.",
                                  Toast.LENGTH_LONG
                          ).show();
  
                          return;
                      }
  
                      if ("SLOT_ALREADY_USED"
                              .equals(message)) {
  
                          Toast.makeText(
                                  this,
                                  "This character slot is already used.",
                                  Toast.LENGTH_LONG
                          ).show();
  
                          dialog.dismiss();
                          return;
                      }
                  }
  
                  Toast.makeText(
                          this,
                          "Character creation failed.",
                          Toast.LENGTH_LONG
                  ).show();
              }
      );
    }

    // libGame.so crashes with SIGSEGV in
    // TextureDatabaseRuntime::SortEntries() when the texture
    // cache is missing (it dereferences the failed load), so
    // check before launching the game and tell the user what
    // is missing instead of crashing on connect.
    private boolean isGameCachePresent() {
        String[] formats = {"etc2", "etc", "dxt", "pvr"};
        for (String fmt : formats) {
            File tmb = new File(
                    "/storage/emulated/0/GTA/texdb/mobile/mobile."
                            + fmt + ".tmb");
            if (tmb.isFile() && tmb.length() > 0) {
                return true;
            }
        }
        return false;
    }

    private void connectWithCharacter(
            String nickname) {

        if (!isGameCachePresent()) {
            Toast.makeText(
                    this,
                    "Game cache missing: extract it to "
                            + "/storage/emulated/0/GTA/ so that "
                            + "GTA/texdb/mobile/mobile.etc.tmb "
                            + "(or .dxt.tmb) exists. "
                            + "Check there is no GTA/GTA double folder.",
                    Toast.LENGTH_LONG
            ).show();
            return;
        }

        if (!SampSettings.setNickname(
                nickname
        )) {

            Toast.makeText(
                    this,
                    "Could not save nickname to SAMP settings.",
                    Toast.LENGTH_LONG
            ).show();

            return;
        }

        Toast.makeText(
                this,
                "Connecting as " + nickname,
                Toast.LENGTH_SHORT
        ).show();

        // If the game already ran in this process, its old server
        // connection is still alive. Restart the process so we connect
        // fresh with the selected character name.
        if (SAMP.isGameStarted()) {
            SAMP.restartProcessTo(this, SAMP.class);
            return;
        }

        Intent intent =
                new Intent(
                        this,
                        SAMP.class
                );

        startActivity(intent);
    }
}
