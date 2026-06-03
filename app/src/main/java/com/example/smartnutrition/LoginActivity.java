package com.example.smartnutrition;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.smartnutrition.data.local.RecordDatabase;
import com.example.smartnutrition.data.local.User;
import com.google.android.material.textfield.TextInputEditText;
import com.google.android.material.textfield.TextInputLayout;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class LoginActivity extends AppCompatActivity {

    private static final String PREFS = "auth";
    private static final String KEY_LOGGED_IN = "isLoggedIn";
    private static final String KEY_USER_ID = "currentUserId";
    private static final String KEY_USERNAME = "currentUsername";

    private TextInputEditText etUsername, etPassword, etConfirm;
    private TextInputLayout tilConfirm;
    private Button btnTabLogin, btnTabRegister, btnSubmit;

    private boolean isLoginMode = true;
    private final ExecutorService bg = Executors.newSingleThreadExecutor();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Auto-login if already logged in
        SharedPreferences prefs = getSharedPreferences(PREFS, MODE_PRIVATE);
        if (prefs.getBoolean(KEY_LOGGED_IN, false)) {
            goToMain();
            return;
        }

        setContentView(R.layout.activity_login);

        etUsername = findViewById(R.id.et_username);
        etPassword = findViewById(R.id.et_password);
        etConfirm = findViewById(R.id.et_confirm_password);
        tilConfirm = findViewById(R.id.til_confirm);
        btnTabLogin = findViewById(R.id.btn_tab_login);
        btnTabRegister = findViewById(R.id.btn_tab_register);
        btnSubmit = findViewById(R.id.btn_submit);

        btnTabLogin.setOnClickListener(v -> switchMode(true));
        btnTabRegister.setOnClickListener(v -> switchMode(false));
        btnSubmit.setOnClickListener(v -> submit());
    }

    private void switchMode(boolean login) {
        isLoginMode = login;
        int green = 0xFF4CAF50;
        int white = 0xFFFFFFFF;
        int gray  = 0xFFE8E8E8;

        if (login) {
            btnTabLogin.setTextColor(white);
            btnTabLogin.setBackgroundColor(green);
            btnTabRegister.setTextColor(green);
            btnTabRegister.setBackgroundColor(gray);
            tilConfirm.setVisibility(View.GONE);
            btnSubmit.setText("登 录");
        } else {
            btnTabRegister.setTextColor(white);
            btnTabRegister.setBackgroundColor(green);
            btnTabLogin.setTextColor(green);
            btnTabLogin.setBackgroundColor(gray);
            tilConfirm.setVisibility(View.VISIBLE);
            btnSubmit.setText("注 册");
        }
    }

    private void submit() {
        String username = etUsername.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        // Common validation
        if (username.isEmpty()) {
            Toast.makeText(this, "用户名不能为空", Toast.LENGTH_SHORT).show();
            return;
        }
        if (password.length() < 6) {
            Toast.makeText(this, "密码长度至少6位", Toast.LENGTH_SHORT).show();
            return;
        }

        if (isLoginMode) {
            doLogin(username, password);
        } else {
            String confirm = etConfirm.getText().toString().trim();
            if (!password.equals(confirm)) {
                Toast.makeText(this, "两次密码不一致", Toast.LENGTH_SHORT).show();
                return;
            }
            doRegister(username, password);
        }
    }

    private void doLogin(String username, String password) {
        bg.execute(() -> {
            User user = RecordDatabase.getInstance(this).userDao().login(username, password);
            runOnUiThread(() -> {
                if (user != null) {
                    saveLoginState(user);
                    Toast.makeText(this, "登录成功", Toast.LENGTH_SHORT).show();
                    goToMain();
                } else {
                    Toast.makeText(this, "用户名或密码错误", Toast.LENGTH_SHORT).show();
                }
            });
        });
    }

    private void doRegister(String username, String password) {
        bg.execute(() -> {
            RecordDatabase db = RecordDatabase.getInstance(this);
            // Check duplicate
            User existing = db.userDao().findByUsername(username);
            if (existing != null) {
                runOnUiThread(() ->
                        Toast.makeText(this, "用户名已存在", Toast.LENGTH_SHORT).show());
                return;
            }

            User user = new User(username, password);
            long id = db.userDao().insert(user);
            user.setId(id);

            runOnUiThread(() -> {
                saveLoginState(user);
                Toast.makeText(this, "注册成功！", Toast.LENGTH_SHORT).show();
                goToMain();
            });
        });
    }

    private void saveLoginState(User user) {
        getSharedPreferences(PREFS, MODE_PRIVATE).edit()
                .putBoolean(KEY_LOGGED_IN, true)
                .putLong(KEY_USER_ID, user.getId())
                .putString(KEY_USERNAME, user.getUsername())
                .apply();
    }

    public static void logout(android.app.Activity activity) {
        activity.getSharedPreferences(PREFS, android.content.Context.MODE_PRIVATE).edit()
                .clear().apply();
        Intent intent = new Intent(activity, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }

    private void goToMain() {
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }
}
