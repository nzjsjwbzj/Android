package com.example.smartnutrition;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.utils.ProfilePrefs;
import com.google.gson.Gson;
import com.google.gson.annotations.SerializedName;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;

public class ChatActivity extends AppCompatActivity {

    private RecyclerView rvMessages;
    private EditText etInput;
    private ImageButton btnSend;
    private ProgressBar progressBar;
    private MsgAdapter adapter;
    private String conversationId = "";
    private final Gson gson = new Gson();
    private final OkHttpClient client = new OkHttpClient();
    private String apiKey, baseUrl;
    private Profile profile;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_chat);

        apiKey = BuildConfig.DIFY_CHAT_API_KEY;
        String url = BuildConfig.DIFY_API_URL;
        url = url.replaceAll("/v1/?$", "") + "/v1/";
        baseUrl = url;

        long uid = getSharedPreferences("auth", MODE_PRIVATE).getLong("currentUserId", -1);
        profile = new ProfilePrefs(this, uid).load();

        rvMessages = findViewById(R.id.rv_messages);
        etInput = findViewById(R.id.et_chat_input);
        btnSend = findViewById(R.id.btn_send);
        progressBar = findViewById(R.id.progress_chat);
        findViewById(R.id.btn_new_chat).setOnClickListener(v -> {
            conversationId = "";
            adapter.clear();
            addMessage("ai", "你好！我是 AI 饮食顾问。可以问我减肥吃什么、怎么搭配营养、某食物热量等。", false);
        });

        adapter = new MsgAdapter();
        rvMessages.setLayoutManager(new LinearLayoutManager(this));
        rvMessages.setAdapter(adapter);
        addMessage("ai", "你好！我是AI饮食顾问。你的档案："
                + profile.getGender() + " " + profile.getHeight() + "cm "
                + profile.getWeight() + "kg 目标" + profile.getGoal()
                + "。问问我吧！", false);

        btnSend.setOnClickListener(v -> send());
        etInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEND) { send(); return true; }
            return false;
        });
    }

    private void send() {
        String text = etInput.getText().toString().trim();
        if (text.isEmpty()) return;
        addMessage("user", text, true);
        etInput.setText("");
        progressBar.setVisibility(View.VISIBLE);
        btnSend.setEnabled(false);

        new Thread(() -> {
            try {
                ChatRequest req = new ChatRequest(text, profile);
                req.conversationId = conversationId;
                String json = gson.toJson(req);

                RequestBody body = RequestBody.create(
                        MediaType.parse("application/json"), json);
                Request httpReq = new Request.Builder()
                        .url(baseUrl + "chat-messages")
                        .addHeader("Authorization", "Bearer " + apiKey)
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                Response resp = client.newCall(httpReq).execute();
                String raw = resp.body() != null ? resp.body().string() : "";
                ChatResponse cr = gson.fromJson(raw, ChatResponse.class);

                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSend.setEnabled(true);
                    if (cr != null && cr.answer != null && !cr.answer.isEmpty()) {
                        conversationId = cr.conversationId != null ? cr.conversationId : "";
                        addMessage("ai", cr.answer, false);
                    } else {
                        addMessage("ai", "抱歉，出了点问题。原始: " + raw, false);
                    }
                });
            } catch (IOException e) {
                runOnUiThread(() -> {
                    progressBar.setVisibility(View.GONE);
                    btnSend.setEnabled(true);
                    addMessage("ai", "网络错误: " + e.getMessage(), false);
                });
            }
        }).start();
    }

    private void addMessage(String role, String text, boolean isUser) {
        adapter.add(new Msg(role, text, isUser));
        rvMessages.postDelayed(() ->
                rvMessages.smoothScrollToPosition(adapter.getItemCount() - 1), 100);
    }

    // ==================== Models ====================

    static class Msg {
        String role, text;
        boolean isUser;
        Msg(String r, String t, boolean u) { role = r; text = t; isUser = u; }
    }

    class MsgAdapter extends RecyclerView.Adapter<MsgAdapter.VH> {
        List<Msg> list = new ArrayList<>();
        void add(Msg m) { list.add(m); notifyItemInserted(list.size() - 1); }
        void clear() { list.clear(); notifyDataSetChanged(); }

        @Override public int getItemCount() { return list.size(); }

        @Override
        public VH onCreateViewHolder(android.view.ViewGroup parent, int vt) {
            return new VH(getLayoutInflater().inflate(R.layout.item_chat_message, parent, false));
        }

        @Override
        public void onBindViewHolder(VH h, int i) {
            Msg m = list.get(i);
            h.tv.setText(m.text);
            h.tv.setTextColor(m.isUser ? 0xFFFFFFFF : 0xFF212121);
            int bg = m.isUser ? 0xFF4CAF50 : 0xFFFFFFFF;
            android.graphics.drawable.GradientDrawable gd = new android.graphics.drawable.GradientDrawable();
            gd.setColor(bg);
            gd.setCornerRadius(24);
            if (!m.isUser) gd.setStroke(1, 0xFFE0E0E0);
            h.tv.setBackground(gd);
            h.tv.setPadding(28, 20, 28, 20);

            FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) h.tv.getLayoutParams();
            if (lp == null) lp = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            lp.gravity = m.isUser ? Gravity.END : Gravity.START;
            h.tv.setLayoutParams(lp);
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tv;
            VH(View v) { super(v); tv = v.findViewById(R.id.tv_bubble); }
        }
    }

    // ==================== API Models ====================

    static class ChatRequest {
        @SerializedName("inputs") Inputs inputs;
        @SerializedName("query") String query;
        @SerializedName("response_mode") String responseMode = "blocking";
        @SerializedName("user") String user = "android_user";
        @SerializedName("conversation_id") String conversationId = "";

        ChatRequest(String q, Profile p) {
            query = q;
            inputs = new Inputs(p);
        }

        static class Inputs {
            @SerializedName("gender") String gender;
            @SerializedName("height") int height;
            @SerializedName("weight") int weight;
            @SerializedName("age") int age;
            @SerializedName("goal") String goal;
            Inputs(Profile p) {
                gender = p.getGender(); height = p.getHeight();
                weight = p.getWeight(); age = p.getAge(); goal = p.getGoal();
            }
        }
    }

    static class ChatResponse {
        @SerializedName("answer") String answer;
        @SerializedName("conversation_id") String conversationId;
    }
}
