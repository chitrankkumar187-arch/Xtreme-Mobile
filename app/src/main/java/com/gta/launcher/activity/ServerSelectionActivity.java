package com.gta.launcher.activity;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.gta.game.R;

public class ServerSelectionActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {

        super.onCreate(savedInstanceState);

        setContentView(
                R.layout.activity_server_selection
        );

        LinearLayout server01 =
                findViewById(R.id.server01);

        server01.setOnClickListener(v -> {

            Intent intent =
                    new Intent(
                            this,
                            CharacterSelectionActivity.class
                    );

            intent.putExtra(
                    "serverId",
                    "server01"
            );

            startActivity(intent);
        });
    }
}
