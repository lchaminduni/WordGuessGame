package com.example.wordgame;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class Main_Functions extends AppCompatActivity {
    private SharedPreferences prefs;
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.main_view);

        prefs = getSharedPreferences("wordgame_prefs", MODE_PRIVATE);
        EditText etName = findViewById(R.id.etName);
        Button btnStart = findViewById(R.id.btnStart);
        Button btnLeaderboard = findViewById(R.id.btnLeaderboard);

        String savedName = prefs.getString("player_name", "");
        if (!savedName.isEmpty()) etName.setText(savedName);

        btnStart.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                // either require name or give default - here we prompt
                Toast.makeText(this, "Enter your name to start", Toast.LENGTH_SHORT).show();
                return;
            }
            prefs.edit().putString("player_name", name).apply();
            startActivity(new Intent(this, Game_Functions.class));
        });

        btnLeaderboard.setOnClickListener(v -> startActivity(new Intent(this, Leaderboard_Functions.class)));
    }
}
