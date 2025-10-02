package com.example.wordgame;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import okhttp3.*;

import java.io.IOException;
import java.lang.reflect.Type;
import java.util.*;
import java.util.concurrent.TimeUnit;

public class Game_Functions extends AppCompatActivity {

    private TextView tvPlayer, tvScore, tvAttempts, tvTimer, tvMaskedWord, tvFeedback;
    private EditText etGuess, etLetter;
    private Button btnSubmit, btnLetter, btnLength, btnTip, btnNext, btnBack;

    private OkHttpClient client;
    private String secretWord = "";
    private char[] masked;
    private int score = 100;
    private int attemptsLeft = 10;
    private int wrongAttempts = 0;
    private long startTime;
    private Handler timerHandler;
    private Runnable timerRunnable;
    private SharedPreferences prefs;
    private boolean tipUsedThisRound = false;

    private Gson gson = new Gson();
    private static final String PREF_KEY_SCORES = "leaderboard_scores";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.game_view);

        prefs = getSharedPreferences("wordgame_prefs", MODE_PRIVATE);
        client = new OkHttpClient.Builder()
                .callTimeout(15, TimeUnit.SECONDS)
                .build();

        timerHandler = new Handler(Looper.getMainLooper());

        initViews();
        initListeners();
        startNewRound();
    }

    private void initViews() {
        tvPlayer = findViewById(R.id.tvPlayer);
        tvScore = findViewById(R.id.tvScore);
        tvAttempts = findViewById(R.id.tvAttempts);
        tvTimer = findViewById(R.id.tvTimer);
        tvMaskedWord = findViewById(R.id.tvMaskedWord);
        tvFeedback = findViewById(R.id.tvFeedback);
        etGuess = findViewById(R.id.etGuess);
        etLetter = findViewById(R.id.etLetter);
        btnSubmit = findViewById(R.id.btnSubmit);
        btnLetter = findViewById(R.id.btnLetter);
        btnLength = findViewById(R.id.btnLength);
        btnTip = findViewById(R.id.btnTip);
        btnNext = findViewById(R.id.btnNext);
        btnBack = findViewById(R.id.btnBack);

        String player = prefs.getString("player_name", "Player");
        tvPlayer.setText("Player: " + player);

        timerRunnable = new Runnable() {
            @Override
            public void run() {
                long elapsed = System.currentTimeMillis() - startTime;
                long seconds = elapsed / 1000;
                long mins = seconds / 60;
                long sec = seconds % 60;
                tvTimer.setText(String.format(Locale.getDefault(), "Time: %02d:%02d", mins, sec));
                timerHandler.postDelayed(this, 1000);
            }
        };
    }

    private void initListeners() {
        btnSubmit.setOnClickListener(v -> submitGuess());
        btnLetter.setOnClickListener(v -> revealLetter());
        btnLength.setOnClickListener(v -> revealLength());
        btnTip.setOnClickListener(v -> showTip());
        btnNext.setOnClickListener(v -> startNewRound());
        btnBack.setOnClickListener(v -> finish());
    }

    private void startNewRound() {
        // stop any existing timer
        timerHandler.removeCallbacks(timerRunnable);

        tvFeedback.setText("");
        score = 100;
        attemptsLeft = 10;
        wrongAttempts = 0;
        tipUsedThisRound = false;
        updateScoreAttempts();
        tvMaskedWord.setText("Loading...");
        btnTip.setEnabled(false);
        fetchRandomWord();
    }

    private void updateScoreAttempts() {
        tvScore.setText("Score: " + score);
        tvAttempts.setText("Attempts left: " + attemptsLeft);
    }

    private void fetchRandomWord() {
        Request request = new Request.Builder()
                .url("https://random-word-api.vercel.app/api?words=1")
                .get().build();

        client.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(Call call, IOException e) {
                runOnUiThread(() -> {
                    tvMaskedWord.setText("Failed to load word. Tap Next to retry.");
                    tvFeedback.setText("Network error: " + e.getMessage());
                });
            }

            @Override
            public void onResponse(Call call, Response response) {
                try {
                    if (!response.isSuccessful() || response.body() == null) {
                        runOnUiThread(() -> {
                            tvMaskedWord.setText("Failed to load word. Tap Next to retry.");
                            tvFeedback.setText("Server error: " + response.code());
                        });
                        return;
                    }

                    String body = response.body().string();
                    Gson gson = new Gson();
                    String[] arr = gson.fromJson(body, String[].class);

                    final String chosen = (arr != null && arr.length > 0 && arr[0] != null && !arr[0].trim().isEmpty())
                            ? arr[0].toLowerCase(Locale.ROOT)
                            : "apple";

                    runOnUiThread(() -> {
                        secretWord = chosen;
                        masked = new char[secretWord.length()];
                        Arrays.fill(masked, '_');
                        tvMaskedWord.setText(formatMasked());
                        startTime = System.currentTimeMillis();
                        timerHandler.removeCallbacks(timerRunnable);
                        timerHandler.post(timerRunnable);
                        btnTip.setEnabled(false);
                        tvFeedback.setText("");
                        updateScoreAttempts();
                    });
                } catch (Exception ex) {
                    runOnUiThread(() -> {
                        tvMaskedWord.setText("Failed to parse word. Tap Next to retry.");
                        tvFeedback.setText("Parsing error: " + ex.getMessage());
                    });
                } finally {
                    if (response.body() != null) response.close();
                }
            }
        });
    }

    private String formatMasked() {
        StringBuilder sb = new StringBuilder();
        for (char c : masked) sb.append(c).append(' ');
        return sb.toString().trim();
    }

    private void submitGuess() {
        String guess = etGuess.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (guess.isEmpty()) { tvFeedback.setText("Enter a guess."); return; }

        if (secretWord == null || secretWord.isEmpty()) {
            tvFeedback.setText("Word not loaded yet.");
            return;
        }

        if (guess.equals(secretWord)) {
            timerHandler.removeCallbacks(timerRunnable);
            tvFeedback.setText("Correct! Word: " + secretWord + " | Score: " + score);
            saveScore(score);
            timerHandler.postDelayed(this::startNewRound, 1500);
        } else {
            wrongAttempts++;
            attemptsLeft--;
            score = Math.max(0, score - 10);
            updateScoreAttempts();
            tvFeedback.setText("Wrong guess.");
            if (wrongAttempts >= 5 && !tipUsedThisRound) btnTip.setEnabled(true);
            if (attemptsLeft <= 0 || score <= 0) {
                timerHandler.removeCallbacks(timerRunnable);
                tvFeedback.setText("Failed! Word was: " + secretWord);
                saveScore(score);
                timerHandler.postDelayed(this::startNewRound, 1500);
            }
        }
        etGuess.setText("");
        tvMaskedWord.setText(formatMasked());
    }

    private void revealLetter() {
        String letterText = etLetter.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (letterText.isEmpty() || letterText.length() != 1) { tvFeedback.setText("Enter a single letter."); return; }
        if (score < 5) { tvFeedback.setText("Not enough points to reveal a letter (5 points)."); return; }

        char letter = letterText.charAt(0);
        int count = 0;
        for (int i = 0; i < secretWord.length(); i++) {
            if (secretWord.charAt(i) == letter) {
                if (masked[i] != letter) masked[i] = letter;
                count++;
            }
        }
        score = Math.max(0, score - 5);
        updateScoreAttempts();
        tvFeedback.setText("Letter '" + letter + "' occurs " + count + " times.");
        etLetter.setText("");

        if (new String(masked).equals(secretWord)) {
            timerHandler.removeCallbacks(timerRunnable);
            tvFeedback.setText("Word completed! Score: " + score);
            saveScore(score);
            timerHandler.postDelayed(this::startNewRound, 1500);
        } else {
            tvMaskedWord.setText(formatMasked());
        }
    }

    private void revealLength() {
        if (score < 5) { tvFeedback.setText("Not enough points to reveal length (5 points)."); return; }
        score = Math.max(0, score - 5);
        updateScoreAttempts();
        tvFeedback.setText("Word length: " + secretWord.length());
    }

    private void showTip() {
        if (wrongAttempts < 5) { tvFeedback.setText("Tip available after 5 wrong attempts."); return; }
        if (tipUsedThisRound) { tvFeedback.setText("Tip already used for this round."); return; }
        if (score < 5) { tvFeedback.setText("Not enough points."); return; }

        score -= 5;
        tipUsedThisRound = true;
        btnTip.setEnabled(false);
        updateScoreAttempts();

        tvFeedback.setText("Tip: first letter = " + secretWord.charAt(0));
    }

    private void saveScore(int newScore) {
        SharedPreferences prefs = getSharedPreferences("wordgame_prefs", MODE_PRIVATE);
        Gson gson = new Gson();

        // Load old scores
        String json = prefs.getString(PREF_KEY_SCORES, "[]");
        Type type = new TypeToken<List<Integer>>() {}.getType();
        List<Integer> scores = gson.fromJson(json, type);

        if (scores == null) {
            scores = new ArrayList<>();
        }

        // Add new score
        scores.add(newScore);

        // Sort and keep top 5
        Collections.sort(scores, Collections.reverseOrder());
        if (scores.size() > 5) {
            scores = scores.subList(0, 5);
        }

        // Save back
        prefs.edit().putString(PREF_KEY_SCORES, gson.toJson(scores)).apply();
    }


    @Override
    protected void onDestroy() {
        super.onDestroy();
        timerHandler.removeCallbacks(timerRunnable);
    }
}
