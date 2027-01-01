package com.litedirt.ai;

import android.app.Activity;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public final class MainActivity extends Activity {
    private static final String MODEL = "Dolphin Mistral";
    private static final int INK = Color.rgb(25, 33, 29);
    private static final int GREEN = Color.rgb(35, 93, 70);
    private static final int MUTED = Color.rgb(112, 124, 115);

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    private final JSONArray history = new JSONArray();
    private EditText serverInput;
    private EditText tokenInput;
    private EditText messageInput;
    private TextView statusText;
    private LinearLayout transcript;
    private ScrollView transcriptScroll;
    private Button sendButton;
    private String connectedServer = "";
    private String connectedToken = "";

    @Override
    public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildScreen();
        serverInput.setText(getPreferences(MODE_PRIVATE).getString("server", ""));
    }

    private void buildScreen() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18), dp(14), dp(18), dp(14));
        root.setBackgroundColor(Color.rgb(247, 248, 245));

        TextView title = text("Litedirt AI", 25, INK, true);
        root.addView(title, matchWrap());
        TextView subtitle = text("Private chat with " + MODEL + " via your Ollama server", 13, MUTED, false);
        LinearLayout.LayoutParams subtitleParams = matchWrap();
        subtitleParams.topMargin = dp(4);
        subtitleParams.bottomMargin = dp(14);
        root.addView(subtitle, subtitleParams);

        LinearLayout settings = new LinearLayout(this);
        settings.setOrientation(LinearLayout.VERTICAL);
        settings.setPadding(dp(12), dp(10), dp(12), dp(10));
        settings.setBackground(background(Color.WHITE, 12, 1, Color.rgb(232, 235, 231)));
        root.addView(settings, matchWrap());

        TextView serverLabel = text("Secure server URL (HTTPS)", 12, INK, true);
        settings.addView(serverLabel, matchWrap());
        serverInput = new EditText(this);
        serverInput.setSingleLine(true);
        serverInput.setTextSize(14);
        serverInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_URI);
        serverInput.setImeOptions(EditorInfo.IME_ACTION_DONE);
        serverInput.setHint("https://your-domain.example");
        settings.addView(serverInput, editParams());

        TextView tokenLabel = text("Optional server access token", 12, INK, true);
        LinearLayout.LayoutParams tokenLabelParams = matchWrap();
        tokenLabelParams.topMargin = dp(5);
        settings.addView(tokenLabel, tokenLabelParams);
        tokenInput = new EditText(this);
        tokenInput.setSingleLine(true);
        tokenInput.setTextSize(14);
        tokenInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        tokenInput.setHint("Leave blank unless your server requires it");
        settings.addView(tokenInput, editParams());

        Button connectButton = button("Connect");
        settings.addView(connectButton, buttonParams());
        statusText = text("Connect to your HTTPS server to check model availability.", 12, MUTED, false);
        LinearLayout.LayoutParams statusParams = matchWrap();
        statusParams.topMargin = dp(7);
        settings.addView(statusText, statusParams);
        connectButton.setOnClickListener(view -> connect());

        transcriptScroll = new ScrollView(this);
        transcriptScroll.setFillViewport(true);
        transcript = new LinearLayout(this);
        transcript.setOrientation(LinearLayout.VERTICAL);
        transcript.setPadding(dp(4), dp(14), dp(4), dp(14));
        TextView welcome = text("Your chat stays on the server you configure. Messages are not saved by this app.", 14, MUTED, false);
        welcome.setGravity(Gravity.CENTER);
        transcript.addView(welcome, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.MATCH_PARENT));
        transcriptScroll.addView(transcript);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, 0, 1);
        scrollParams.topMargin = dp(12);
        root.addView(transcriptScroll, scrollParams);

        LinearLayout composer = new LinearLayout(this);
        composer.setGravity(Gravity.CENTER_VERTICAL);
        composer.setOrientation(LinearLayout.HORIZONTAL);
        messageInput = new EditText(this);
        messageInput.setTextSize(15);
        messageInput.setMinLines(1);
        messageInput.setMaxLines(4);
        messageInput.setHint("Message " + MODEL + "…");
        messageInput.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        messageInput.setImeOptions(EditorInfo.IME_ACTION_SEND);
        LinearLayout.LayoutParams messageParams = new LinearLayout.LayoutParams(0, dp(52), 1);
        messageParams.rightMargin = dp(8);
        composer.addView(messageInput, messageParams);
        sendButton = button("Send");
        composer.addView(sendButton, buttonParams());
        sendButton.setOnClickListener(view -> sendMessage());
        messageInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) {
                sendMessage();
                return true;
            }
            return false;
        });
        LinearLayout.LayoutParams composerParams = matchWrap();
        composerParams.topMargin = dp(8);
        root.addView(composer, composerParams);

        TextView note = text("Open models can be inaccurate or produce unexpected responses.", 10, MUTED, false);
        note.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams noteParams = matchWrap();
        noteParams.topMargin = dp(7);
        root.addView(note, noteParams);
        setContentView(root);
    }

    private void connect() {
        String base = serverInput.getText().toString().trim().replaceAll("/+$", "");
        Uri uri = Uri.parse(base);
        if (!"https".equalsIgnoreCase(uri.getScheme()) || uri.getHost() == null) {
            statusText.setText("Enter a valid HTTPS server address.");
            return;
        }
        connectedServer = base;
        String token = tokenInput.getText().toString().trim();
        connectedToken = token;
        getPreferences(MODE_PRIVATE).edit().putString("server", base).apply();
        statusText.setText("Checking " + MODEL + "…");
        executor.execute(() -> {
            try {
                JSONObject result = request("GET", base + "/api/status", null, token, 10000);
                boolean available = result.optBoolean("available");
                boolean ready = result.optBoolean("ready");
                String message = ready ? MODEL + " is ready."
                        : available ? "Ollama is running; install dolphin-mistral on the server."
                        : "Ollama is unavailable on the server.";
                mainHandler.post(() -> statusText.setText(message));
            } catch (Exception error) {
                mainHandler.post(() -> statusText.setText(error.getMessage()));
            }
        });
    }

    private void sendMessage() {
        String prompt = messageInput.getText().toString().trim();
        if (prompt.isEmpty()) return;
        if (connectedServer.isEmpty()) {
            statusText.setText("Connect to a server before sending a message.");
            return;
        }

        messageInput.setText("");
        addBubble("You", prompt, true);
        try {
            history.put(new JSONObject().put("role", "user").put("content", prompt));
        } catch (JSONException error) {
            statusText.setText("Could not prepare the message.");
            return;
        }
        sendButton.setEnabled(false);
        statusText.setText("Waiting for " + MODEL + "…");
        String server = connectedServer;
        String token = connectedToken;

        executor.execute(() -> {
            try {
                JSONObject payload = new JSONObject();
                payload.put("messages", recentHistory());
                JSONObject result = request("POST", server + "/api/chat", payload, token, 300000);
                String reply = result.optString("reply", "");
                if (reply.isEmpty()) throw new IllegalStateException("The model returned an empty reply.");
                history.put(new JSONObject().put("role", "assistant").put("content", reply));
                mainHandler.post(() -> {
                    addBubble(MODEL, reply, false);
                    statusText.setText(MODEL + " is ready.");
                    sendButton.setEnabled(true);
                });
            } catch (Exception error) {
                mainHandler.post(() -> {
                    addBubble("Connection error", error.getMessage(), false);
                    statusText.setText("Request failed. Check the server URL, token, and Ollama status.");
                    sendButton.setEnabled(true);
                });
            }
        });
    }

    private JSONArray recentHistory() {
        JSONArray recent = new JSONArray();
        int first = Math.max(0, history.length() - 19);
        for (int i = first; i < history.length(); i++) recent.put(history.optJSONObject(i));
        return recent;
    }

    private JSONObject request(String method, String address, JSONObject body, String token, int timeout) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(address).openConnection();
        connection.setRequestMethod(method);
        connection.setConnectTimeout(10000);
        connection.setReadTimeout(timeout);
        connection.setRequestProperty("Accept", "application/json");
        if (!token.isEmpty()) connection.setRequestProperty("Authorization", "Bearer " + token);
        if (body != null) {
            connection.setDoOutput(true);
            connection.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            try (OutputStream output = connection.getOutputStream()) {
                output.write(body.toString().getBytes(StandardCharsets.UTF_8));
            }
        }

        int status = connection.getResponseCode();
        InputStream stream = status >= 400 ? connection.getErrorStream() : connection.getInputStream();
        String responseText = readText(stream);
        connection.disconnect();
        JSONObject response = new JSONObject(responseText);
        if (status < 200 || status >= 300) {
            throw new IllegalStateException(response.optString("error", "Server returned HTTP " + status + "."));
        }
        return response;
    }

    private String readText(InputStream stream) throws Exception {
        if (stream == null) return "{}";
        StringBuilder text = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) text.append(line);
        }
        return text.toString();
    }

    private void addBubble(String label, String content, boolean isUser) {
        if (transcript.getChildCount() == 1 && ((TextView) transcript.getChildAt(0)).getText().toString().startsWith("Your chat stays")) {
            transcript.removeAllViews();
        }
        LinearLayout wrapper = new LinearLayout(this);
        wrapper.setGravity(isUser ? Gravity.END : Gravity.START);
        TextView bubble = text(label + "\n" + content, 14, INK, false);
        bubble.setPadding(dp(12), dp(9), dp(12), dp(9));
        bubble.setBackground(background(isUser ? Color.rgb(234, 242, 235) : Color.WHITE, 11, 1, Color.rgb(232, 235, 231)));
        wrapper.addView(bubble, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        LinearLayout.LayoutParams params = matchWrap();
        params.bottomMargin = dp(9);
        transcript.addView(wrapper, params);
        transcriptScroll.post(() -> transcriptScroll.fullScroll(View.FOCUS_DOWN));
    }

    private TextView text(String value, int sizeSp, int color, boolean bold) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextSize(sizeSp);
        text.setTextColor(color);
        if (bold) text.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return text;
    }

    private Button button(String label) {
        Button button = new Button(this);
        button.setText(label);
        button.setTextColor(Color.WHITE);
        button.setAllCaps(false);
        button.setTextSize(13);
        button.setBackground(background(GREEN, 9, 0, GREEN));
        return button;
    }

    private GradientDrawable background(int color, int radiusDp, int strokeWidthDp, int strokeColor) {
        GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(radiusDp));
        if (strokeWidthDp > 0) drawable.setStroke(dp(strokeWidthDp), strokeColor);
        return drawable;
    }

    private LinearLayout.LayoutParams matchWrap() {
        return new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
    }

    private LinearLayout.LayoutParams editParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.height = dp(48);
        params.topMargin = dp(3);
        return params;
    }

    private LinearLayout.LayoutParams buttonParams() {
        LinearLayout.LayoutParams params = matchWrap();
        params.height = dp(46);
        params.topMargin = dp(7);
        return params;
    }

    private int dp(int value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override
    protected void onDestroy() {
        executor.shutdownNow();
        super.onDestroy();
    }
}
