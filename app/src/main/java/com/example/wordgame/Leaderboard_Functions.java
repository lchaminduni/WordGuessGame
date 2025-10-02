package com.example.wordgame;

import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import android.content.SharedPreferences;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.List;


public class Leaderboard_Functions extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.leaderboard_view);

        TextView tv = findViewById(R.id.tvLeaderboard);
        SharedPreferences prefs = getSharedPreferences("wordgame_prefs", MODE_PRIVATE);

        String json = prefs.getString("leaderboard_scores", "[]");
        Gson gson = new Gson();
        Type type = new TypeToken<List<Integer>>() {}.getType();
        List<Integer> scores = gson.fromJson(json, type);

        if (scores.isEmpty()) {
            tv.setText("No scores yet. Play a game!");
        } else {
            StringBuilder sb = new StringBuilder("Leaderboard:\n");
            int rank = 1;
            for (int s : scores) {
                sb.append(rank++).append(". ").append(s).append("\n");
            }
            tv.setText(sb.toString());
        }
    }
}

