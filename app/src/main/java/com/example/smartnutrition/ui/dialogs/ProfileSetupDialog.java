package com.example.smartnutrition.ui.dialogs;

import android.app.Dialog;
import android.content.Context;
import android.os.Bundle;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.Button;
import android.widget.EditText;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.example.smartnutrition.R;
import com.example.smartnutrition.data.local.Profile;

/**
 * Dialog for setting up user profile (height, weight, age, goal, etc.).
 */
public class ProfileSetupDialog extends Dialog {

    private final Profile existingProfile;
    private final OnProfileSavedListener listener;

    private EditText etHeight, etWeight, etAge, etTargetWeight;
    private RadioGroup rgGender, rgGoal;
    private Button btnSave;

    public interface OnProfileSavedListener {
        void onProfileSaved(Profile profile);
    }

    public ProfileSetupDialog(@NonNull Context context,
                              Profile existingProfile,
                              OnProfileSavedListener listener) {
        super(context);
        this.existingProfile = existingProfile;
        this.listener = listener;
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.dialog_profile_setup);

        Window window = getWindow();
        if (window != null) {
            window.setLayout(ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT);
            window.setBackgroundDrawableResource(R.drawable.bg_dialog_rounded);
            window.getAttributes().width = getContext().getResources()
                    .getDisplayMetrics().widthPixels - dpToPx(24);
        }

        setCancelable(true);
        setCanceledOnTouchOutside(false);

        initViews();
        populateExisting();
        btnSave.setOnClickListener(v -> save());
    }

    private void initViews() {
        etHeight = findViewById(R.id.et_height);
        etWeight = findViewById(R.id.et_weight);
        etAge = findViewById(R.id.et_age);
        etTargetWeight = findViewById(R.id.et_target_weight);
        rgGender = findViewById(R.id.rg_gender);
        rgGoal = findViewById(R.id.rg_goal);
        btnSave = findViewById(R.id.btn_save_profile);
    }

    private void populateExisting() {
        if (existingProfile != null) {
            etHeight.setText(String.valueOf(existingProfile.getHeight()));
            etWeight.setText(String.valueOf(existingProfile.getWeight()));
            etAge.setText(String.valueOf(existingProfile.getAge()));
            etTargetWeight.setText(String.valueOf(existingProfile.getTargetWeight()));

            if ("女".equals(existingProfile.getGender())) {
                rgGender.check(R.id.rb_female);
            } else {
                rgGender.check(R.id.rb_male);
            }

            switch (existingProfile.getGoal()) {
                case "减肥": rgGoal.check(R.id.rb_lose); break;
                case "增肌": rgGoal.check(R.id.rb_gain); break;
                default: rgGoal.check(R.id.rb_maintain); break;
            }
        }
    }

    private void save() {
        Profile profile = new Profile();

        try {
            profile.setHeight(Integer.parseInt(etHeight.getText().toString().trim()));
            profile.setWeight(Integer.parseInt(etWeight.getText().toString().trim()));
            profile.setAge(Integer.parseInt(etAge.getText().toString().trim()));
            profile.setTargetWeight(Integer.parseInt(etTargetWeight.getText().toString().trim()));
        } catch (NumberFormatException e) {
            Toast.makeText(getContext(), "请输入有效的数字", Toast.LENGTH_SHORT).show();
            return;
        }

        if (profile.getHeight() <= 0 || profile.getWeight() <= 0 || profile.getAge() <= 0) {
            Toast.makeText(getContext(), "身高/体重/年龄必须大于0", Toast.LENGTH_SHORT).show();
            return;
        }

        profile.setGender(rgGender.getCheckedRadioButtonId() == R.id.rb_female ? "女" : "男");

        int goalId = rgGoal.getCheckedRadioButtonId();
        if (goalId == R.id.rb_lose) profile.setGoal("减肥");
        else if (goalId == R.id.rb_gain) profile.setGoal("增肌");
        else profile.setGoal("保持");

        if (listener != null) {
            listener.onProfileSaved(profile);
        }
        dismiss();
    }

    private int dpToPx(int dp) {
        float density = getContext().getResources().getDisplayMetrics().density;
        return (int) (dp * density + 0.5f);
    }
}
