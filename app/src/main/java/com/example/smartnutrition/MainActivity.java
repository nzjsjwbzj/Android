package com.example.smartnutrition;

import android.Manifest;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.MediaStore;
import android.util.Log;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.ItemTouchHelper;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.data.remote.MealPlanResponse;
import com.example.smartnutrition.data.remote.NutritionInfo;
import com.example.smartnutrition.ui.adapter.RecordAdapter;
import android.widget.EditText;

import com.example.smartnutrition.data.local.WeightRecord;
import com.example.smartnutrition.ui.dialogs.MealPlanDialog;
import com.example.smartnutrition.ui.dialogs.ManualRecordDialog;
import com.example.smartnutrition.ui.dialogs.ProfileSetupDialog;
import com.example.smartnutrition.ui.dialogs.RecognitionResultDialog;
import com.example.smartnutrition.ui.dialogs.WeeklyStatsDialog;
import com.example.smartnutrition.ui.viewmodel.MainViewModel;
import com.example.smartnutrition.utils.CloudSyncHelper;
import com.google.android.material.floatingactionbutton.FloatingActionButton;

import android.widget.ImageButton;
import android.widget.LinearLayout;

import com.google.android.material.card.MaterialCardView;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * Main activity: shows today's total calories, a list of food records,
 * and allows the user to take photos / pick from gallery for AI recognition.
 */
public class MainActivity extends AppCompatActivity {

    private MainViewModel viewModel;

    private TextView tvTotalCalories, tvProfileSummary, tvRecommendedCalories;
    private View btnMealPlan;
    private RecyclerView rvRecords;
    private RecordAdapter adapter;
    private FloatingActionButton fabCamera, fabGallery, fabManual;
    private boolean isFabOpen = false;

    // Calendar
    private LinearLayout llDateStrip;
    private long selectedDateStart;
    private final SimpleDateFormat dateFmt = new SimpleDateFormat("MM/dd", Locale.getDefault());
    private final SimpleDateFormat dayFmt = new SimpleDateFormat("E", Locale.getDefault());

    // URI for camera-captured photo
    private Uri currentPhotoUri;

    // ==================== Activity Result Launchers ====================

    /** Take a photo with the camera (saves to a temp file). */
    private final ActivityResultLauncher<Uri> takePhotoLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success && currentPhotoUri != null) {
                    viewModel.processImage(currentPhotoUri);
                } else {
                    Toast.makeText(this, "拍照失败", Toast.LENGTH_SHORT).show();
                }
            });

    /** Pick an image from the gallery. */
    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    viewModel.processImage(uri);
                }
            });

    /** Request camera permission. */
    private final ActivityResultLauncher<String> requestCameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "需要相机权限才能拍照", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        // Create notification channel for meal reminders
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    "meal_reminder", "三餐提醒",
                    NotificationManager.IMPORTANCE_DEFAULT);
            channel.setDescription("定时提醒记录饮食");
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE))
                    .createNotificationChannel(channel);
        }

        viewModel = new ViewModelProvider(this).get(MainViewModel.class);

        initViews();
        setupRecyclerView();
        observeViewModel();

    }

    // ==================== Initialization ====================

    private void initViews() {
        tvTotalCalories = findViewById(R.id.tv_total_calories);
        tvProfileSummary = findViewById(R.id.tv_profile_summary);
        tvRecommendedCalories = findViewById(R.id.tv_recommended_calories);
        btnMealPlan = findViewById(R.id.btn_meal_plan);
        rvRecords = findViewById(R.id.rv_records);
        fabCamera = findViewById(R.id.fab_camera);
        fabGallery = findViewById(R.id.fab_gallery);
        fabManual = findViewById(R.id.fab_manual);

        // Toggle FAB menu
        FloatingActionButton fabMain = findViewById(R.id.fab_main);
        fabMain.setOnClickListener(v -> toggleFabMenu());

        fabCamera.setOnClickListener(v -> {
            toggleFabMenu();
            requestCameraAndTakePhoto();
        });

        fabGallery.setOnClickListener(v -> {
            toggleFabMenu();
            pickImageLauncher.launch("image/*");
        });

        fabManual.setOnClickListener(v -> {
            toggleFabMenu();
            showManualRecordDialog();
        });

        // Calendar date strip
        llDateStrip = findViewById(R.id.ll_date_strip);
        selectedDateStart = getStartOfToday();

        // Update profile card on startup
        updateProfileCard();
        buildDateStrip();
        updateUserInfo();
    }

    private void updateUserInfo() {
        String username = getSharedPreferences("auth", MODE_PRIVATE)
                .getString("currentUsername", "用户");
        TextView tvUsername = findViewById(R.id.tv_username);
        TextView tvAvatar = findViewById(R.id.tv_avatar);
        TextView tvGoal = findViewById(R.id.tv_user_goal);
        if (tvUsername != null) {
            tvUsername.setText(username);
            tvAvatar.setText(username.substring(0, 1).toUpperCase());
        }
        if (tvGoal != null) {
            Profile p = viewModel.getProfile();
            if (viewModel.hasProfile()) {
                tvGoal.setText(p.getGoal() + " · 推荐 " + p.getRecommendedCalories() + " 千卡/天");
            } else {
                tvGoal.setText("点击下方卡片设置档案");
            }
        }
    }

    /** Called from XML onClick for the profile card */
    public void onProfileCardClick(View view) {
        showProfileSetupDialog();
    }

    /** Called from XML onClick for the meal plan button */
    public void onMealPlanClick(View view) {
        viewModel.requestMealPlan();
    }

    /** Called from XML onClick for the weekly stats button */
    public void onWeeklyStatsClick(View view) {
        viewModel.openWeeklyStats();
    }

    /** Called from XML onClick for the chat button */
    public void onChatClick(View view) {
        startActivity(new Intent(this, ChatActivity.class));
    }

    private void setupRecyclerView() {
        adapter = new RecordAdapter();
        rvRecords.setLayoutManager(new LinearLayoutManager(this));
        rvRecords.setAdapter(adapter);

        // Click: show detail dialog
        adapter.setOnItemClickListener(this::showRecordDetailDialog);

        // Long click: delete with confirmation
        adapter.setOnItemLongClickListener(this::confirmDeleteRecord);

        // Swipe to delete
        ItemTouchHelper itemTouchHelper = new ItemTouchHelper(new ItemTouchHelper.SimpleCallback(
                0, ItemTouchHelper.LEFT | ItemTouchHelper.RIGHT) {
            @Override
            public boolean onMove(@NonNull RecyclerView recyclerView,
                                  @NonNull RecyclerView.ViewHolder viewHolder,
                                  @NonNull RecyclerView.ViewHolder target) {
                return false;
            }

            @Override
            public void onSwiped(@NonNull RecyclerView.ViewHolder viewHolder, int direction) {
                int position = viewHolder.getAdapterPosition();
                Record record = adapter.getRecordAt(position);
                confirmDeleteRecord(record);
                // Restore item visually (will be removed by LiveData if deleted)
                adapter.notifyItemChanged(position);
            }
        });
        itemTouchHelper.attachToRecyclerView(rvRecords);
    }

    private void observeViewModel() {
        // Observe all records — filter by selected date
        viewModel.getAllRecords().observe(this, records -> {
            List<Record> filtered = filterByDate(records, selectedDateStart);
            adapter.setRecords(filtered);
            if (filtered.isEmpty()) {
                findViewById(R.id.tv_empty_hint).setVisibility(View.VISIBLE);
                rvRecords.setVisibility(View.GONE);
            } else {
                findViewById(R.id.tv_empty_hint).setVisibility(View.GONE);
                rvRecords.setVisibility(View.VISIBLE);
            }
            // Update calorie total for selected date
            int total = 0;
            for (Record r : filtered) total += r.getCalories();
            String dateLabel = isToday(selectedDateStart) ? "今日" : dateFmt.format(new Date(selectedDateStart));
            tvTotalCalories.setText(String.format(Locale.getDefault(),
                    dateLabel + "摄入: %d 千卡", total));
        });

        // Observe loading state
        viewModel.getIsLoading().observe(this, isLoading -> {
            if (isLoading != null && isLoading) {
                findViewById(R.id.progress_bar).setVisibility(View.VISIBLE);
                findViewById(R.id.tv_loading).setVisibility(View.VISIBLE);
            } else {
                findViewById(R.id.progress_bar).setVisibility(View.GONE);
                findViewById(R.id.tv_loading).setVisibility(View.GONE);
            }
        });

        // Observe recognition result
        viewModel.getRecognitionResult().observe(this, nutritionInfo -> {
            if (nutritionInfo != null) {
                showRecognitionResultDialog(nutritionInfo);
                viewModel.clearRecognitionResult();
            }
        });

        // Observe error messages — show in dialog so user can read full text
        viewModel.getErrorMessage().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                new AlertDialog.Builder(this)
                        .setTitle("识别失败")
                        .setMessage(error)
                        .setPositiveButton("确定", (d, w) -> viewModel.clearError())
                        .setCancelable(false)
                        .show();
            }
        });

        // Observe meal plan results
        viewModel.getMealPlanResult().observe(this, mealPlan -> {
            if (mealPlan != null) {
                new MealPlanDialog(this, mealPlan, viewModel.getProfile()).show();
                viewModel.clearMealPlanResult();
            }
        });

        // Observe meal plan errors
        viewModel.getMealPlanError().observe(this, error -> {
            if (error != null && !error.isEmpty()) {
                new AlertDialog.Builder(this)
                        .setTitle("饮食推荐失败")
                        .setMessage(error)
                        .setPositiveButton("确定", (d, w) -> viewModel.clearMealPlanError())
                        .setCancelable(false)
                        .show();
            }
        });

        // Observe weekly stats trigger
        viewModel.getShowWeeklyStats().observe(this, show -> {
            if (show != null && show) {
                showWeeklyStatsDialog();
                viewModel.clearShowWeeklyStats();
            }
        });

        // Observe meal plan loading
        viewModel.getIsMealPlanLoading().observe(this, loading -> {
            if (loading != null && loading) {
                findViewById(R.id.progress_bar).setVisibility(View.VISIBLE);
                findViewById(R.id.tv_loading).setVisibility(View.VISIBLE);
                ((TextView) findViewById(R.id.tv_loading)).setText("正在生成饮食方案...");
            } else {
                findViewById(R.id.progress_bar).setVisibility(View.GONE);
                findViewById(R.id.tv_loading).setVisibility(View.GONE);
            }
        });
    }

    // ==================== Calendar ====================

    public void onPrevDayClick(View v) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDateStart);
        cal.add(Calendar.DAY_OF_MONTH, -1);
        selectDate(cal.getTimeInMillis());
    }

    public void onNextDayClick(View v) {
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDateStart);
        cal.add(Calendar.DAY_OF_MONTH, 1);
        long today = getStartOfToday();
        selectDate(Math.min(cal.getTimeInMillis(), today));
    }

    private void selectDate(long startOfDay) {
        selectedDateStart = startOfDay;
        viewModel.setRecordingDate(startOfDay);
        buildDateStrip();
        // Re-trigger the records observer
        List<Record> all = viewModel.getAllRecords().getValue();
        if (all != null) {
            List<Record> filtered = filterByDate(all, selectedDateStart);
            adapter.setRecords(filtered);
            int total = 0;
            for (Record r : filtered) total += r.getCalories();
            String label = isToday(selectedDateStart) ? "今日" : dateFmt.format(new Date(selectedDateStart));
            tvTotalCalories.setText(String.format(Locale.getDefault(),
                    label + "摄入: %d 千卡", total));
            if (filtered.isEmpty()) {
                findViewById(R.id.tv_empty_hint).setVisibility(View.VISIBLE);
                rvRecords.setVisibility(View.GONE);
            } else {
                findViewById(R.id.tv_empty_hint).setVisibility(View.GONE);
                rvRecords.setVisibility(View.VISIBLE);
            }
        }
    }

    private void buildDateStrip() {
        llDateStrip.removeAllViews();
        Calendar cal = Calendar.getInstance();
        cal.setTimeInMillis(selectedDateStart);
        cal.add(Calendar.DAY_OF_MONTH, -3); // show 3 days before

        for (int i = 0; i < 7; i++) {
            long dayStart = cal.getTimeInMillis();
            MaterialCardView card = new MaterialCardView(this);
            card.setRadius(dpToPx(8));
            card.setCardElevation(0);
            card.setStrokeWidth(isToday(dayStart) ? dpToPx(2) : 0);
            card.setStrokeColor(getColor(R.color.primary_green));
            card.setCardBackgroundColor(
                    dayStart == selectedDateStart
                            ? getColor(R.color.primary_green)
                            : getColor(android.R.color.white));

            LinearLayout inner = new LinearLayout(this);
            inner.setOrientation(LinearLayout.VERTICAL);
            inner.setGravity(android.view.Gravity.CENTER);
            inner.setPadding(dpToPx(10), dpToPx(6), dpToPx(10), dpToPx(6));

            TextView tvDay = new TextView(this);
            tvDay.setText(dayFmt.format(new Date(dayStart)));
            tvDay.setTextSize(11);
            tvDay.setTextColor(dayStart == selectedDateStart
                    ? 0xFFFFFFFF : getColor(R.color.text_secondary));

            TextView tvDate = new TextView(this);
            tvDate.setText(dateFmt.format(new Date(dayStart)));
            tvDate.setTextSize(13);
            tvDate.setTextColor(dayStart == selectedDateStart
                    ? 0xFFFFFFFF : getColor(R.color.text_primary));

            inner.addView(tvDay);
            inner.addView(tvDate);
            card.addView(inner);

            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.setMargins(dpToPx(3), 0, dpToPx(3), 0);
            card.setLayoutParams(lp);

            long finalDayStart = dayStart;
            card.setOnClickListener(v2 -> selectDate(finalDayStart));

            llDateStrip.addView(card);
            cal.add(Calendar.DAY_OF_MONTH, 1);
        }
    }

    private List<Record> filterByDate(List<Record> records, long startOfDay) {
        List<Record> result = new ArrayList<>();
        if (records == null) return result;
        long endOfDay = startOfDay + 24 * 60 * 60 * 1000 - 1;
        for (Record r : records) {
            if (r.getTimestamp() >= startOfDay && r.getTimestamp() <= endOfDay) {
                result.add(r);
            }
        }
        return result;
    }

    private long getStartOfToday() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private boolean isToday(long startOfDay) {
        return startOfDay == getStartOfToday();
    }

    private int dpToPx(int dp) {
        return (int) (dp * getResources().getDisplayMetrics().density + 0.5f);
    }

    // ==================== Camera & Permissions ====================

    private void requestCameraAndTakePhoto() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {
            launchCamera();
        } else {
            requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void launchCamera() {
        try {
            File photoFile = createTempImageFile();
            currentPhotoUri = FileProvider.getUriForFile(
                    this,
                    getPackageName() + ".fileprovider",
                    photoFile
            );
            takePhotoLauncher.launch(currentPhotoUri);
        } catch (IOException e) {
            Toast.makeText(this, "创建临时文件失败: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private File createTempImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault())
                .format(new Date());
        String fileName = "JPEG_" + timeStamp + "_";
        File cacheDir = getCacheDir();
        return File.createTempFile(fileName, ".jpg", cacheDir);
    }

    // ==================== FAB Menu ====================

    private void toggleFabMenu() {
        isFabOpen = !isFabOpen;
        if (isFabOpen) {
            fabCamera.setVisibility(View.VISIBLE);
            fabGallery.setVisibility(View.VISIBLE);
            fabManual.setVisibility(View.VISIBLE);
            fabCamera.animate().translationY(-getResources().getDimension(R.dimen.fab_offset_1));
            fabGallery.animate().translationY(-getResources().getDimension(R.dimen.fab_offset_2));
            fabManual.animate().translationY(-getResources().getDimension(R.dimen.fab_offset_3));
        } else {
            fabCamera.animate().translationY(0);
            fabGallery.animate().translationY(0);
            fabManual.animate().translationY(0);
            fabCamera.setVisibility(View.GONE);
            fabGallery.setVisibility(View.GONE);
            fabManual.setVisibility(View.GONE);
        }
    }

    // ==================== Dialogs ====================

    private void showProfileSetupDialog() {
        ProfileSetupDialog dialog = new ProfileSetupDialog(
                this, viewModel.getProfile(), profile -> {
            viewModel.saveProfile(profile);
            updateProfileCard();
            updateUserInfo();
            Toast.makeText(this, "档案已保存", Toast.LENGTH_SHORT).show();
        });
        dialog.show();
    }

    private void updateProfileCard() {
        Profile p = viewModel.getProfile();
        if (viewModel.hasProfile()) {
            String summary = (p.getGender().equals("女") ? "♀ " : "♂ ")
                    + p.getHeight() + "cm " + p.getWeight() + "kg " + p.getAge() + "岁";
            tvProfileSummary.setText(summary);
            tvRecommendedCalories.setText("🎯 " + p.getGoal() + " · 推荐 "
                    + p.getRecommendedCalories() + " 千卡/天");
            tvRecommendedCalories.setVisibility(View.VISIBLE);
            btnMealPlan.setVisibility(View.VISIBLE);
        } else {
            tvProfileSummary.setText("👤 点击设置个人档案");
            tvRecommendedCalories.setVisibility(View.GONE);
            btnMealPlan.setVisibility(View.GONE);
        }
    }

    private void showRecognitionResultDialog(NutritionInfo nutritionInfo) {
        RecognitionResultDialog dialog = new RecognitionResultDialog(
                this, nutritionInfo, record -> {
            viewModel.saveRecord(record);
            Toast.makeText(this, "记录已保存", Toast.LENGTH_SHORT).show();
        });
        dialog.show();
    }

    private void showManualRecordDialog() {
        ManualRecordDialog dialog = new ManualRecordDialog(this, record -> {
            viewModel.saveRecord(record);
            Toast.makeText(this, "手动记录已保存", Toast.LENGTH_SHORT).show();
        });
        dialog.show();
    }

    private void showRecordDetailDialog(Record record) {
        StringBuilder sb = new StringBuilder();
        sb.append("食物: ").append(record.getFoodName()).append("\n\n");
        sb.append("卡路里: ").append(record.getCalories())
                .append(" ").append(record.getUnit()).append("\n");
        if (record.getWeight() > 0) {
            sb.append("重量: ").append(record.getWeight()).append(" 克\n");
        }
        sb.append("餐别: ").append(record.getMealType()).append("\n");

        if (record.getAnalysis() != null && !record.getAnalysis().isEmpty()) {
            sb.append("\n📊 分析:\n").append(record.getAnalysis()).append("\n");
        }
        if (record.getAdvice() != null && !record.getAdvice().isEmpty()) {
            sb.append("\n💡 建议:\n").append(record.getAdvice());
        }

        new AlertDialog.Builder(this)
                .setTitle("饮食详情")
                .setMessage(sb.toString())
                .setPositiveButton("关闭", null)
                .show();
    }

    private void showWeeklyStatsDialog() {
        List<Record> all = viewModel.getAllRecords().getValue();
        final List<Record> records = (all != null) ? all : new ArrayList<>();

        new Thread(() -> {
            Calendar cal = Calendar.getInstance();
            cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
            long mon = cal.getTimeInMillis();
            cal.add(Calendar.DAY_OF_MONTH, 7);
            long sun = cal.getTimeInMillis() - 1;
            long uid = getSharedPreferences("auth", MODE_PRIVATE).getLong("currentUserId", -1);
            List<WeightRecord> wlist = com.example.smartnutrition.data.local.RecordDatabase
                    .getInstance(MainActivity.this).weightDao().getWeekWeightsSync(uid, mon, sun);
            final List<WeightRecord> weights = (wlist != null) ? wlist : new ArrayList<>();

            runOnUiThread(() -> {
                WeeklyStatsDialog dialog = new WeeklyStatsDialog(
                        MainActivity.this, MainActivity.this, records, weights,
                viewModel.getProfile(), new WeeklyStatsDialog.Callbacks() {
            @Override
            public void onWeightSaved(float weight) {
                viewModel.saveWeight(weight);
            }
            @Override
            public void onExerciseSaved(int calories) {
                viewModel.saveExercise(calories);
            }
            @Override
            public void onFrequentFood(String foodName, int calories) {
                viewModel.quickAddFood(foodName, calories);
                Toast.makeText(MainActivity.this, "已添加: " + foodName, Toast.LENGTH_SHORT).show();
            }
            @Override
            public void onAddFrequentFood() {
                showAddFrequentFoodDialog();
            }
            @Override
            public List<String> getFrequentFoods() {
                return viewModel.getFrequentFoods();
            }
            @Override
            public List<WeightRecord> getFreshWeights() {
                Calendar cal = Calendar.getInstance();
                cal.set(Calendar.DAY_OF_WEEK, Calendar.MONDAY);
                cal.set(Calendar.HOUR_OF_DAY, 0);
                cal.set(Calendar.MINUTE, 0); cal.set(Calendar.SECOND, 0); cal.set(Calendar.MILLISECOND, 0);
                long mon = cal.getTimeInMillis();
                cal.add(Calendar.DAY_OF_MONTH, 7);
                long sun = cal.getTimeInMillis() - 1;
                long uid = getSharedPreferences("auth", MODE_PRIVATE).getLong("currentUserId", -1);
                return com.example.smartnutrition.data.local.RecordDatabase
                        .getInstance(MainActivity.this).weightDao().getWeekWeightsSync(uid, mon, sun);
            }
        });
        dialog.show();
            });
        }).start();
    }

    private void showAddFrequentFoodDialog() {
        android.app.AlertDialog.Builder builder = new android.app.AlertDialog.Builder(this);
        builder.setTitle("添加常用食物");
        LinearLayout ll = new LinearLayout(this);
        ll.setOrientation(LinearLayout.VERTICAL);
        ll.setPadding(dpToPx(16), dpToPx(8), dpToPx(16), dpToPx(0));

        final EditText etName = new EditText(this);
        etName.setHint("食物名称");
        ll.addView(etName);

        final EditText etCal = new EditText(this);
        etCal.setHint("卡路里（千卡）");
        etCal.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        ll.addView(etCal);

        builder.setView(ll);
        builder.setPositiveButton("保存", (d, w) -> {
            String name = etName.getText().toString().trim();
            String cal = etCal.getText().toString().trim();
            if (!name.isEmpty() && !cal.isEmpty()) {
                viewModel.addFrequentFood(name, Integer.parseInt(cal));
                Toast.makeText(this, "已添加常用食物", Toast.LENGTH_SHORT).show();
            }
        });
        builder.setNegativeButton("取消", null);
        builder.show();
    }

    private void confirmDeleteRecord(Record record) {
        new AlertDialog.Builder(this)
                .setTitle("删除记录")
                .setMessage("确定要删除「" + record.getFoodName() + "」吗？")
                .setPositiveButton("删除", (dialog, which) -> viewModel.deleteRecord(record))
                .setNegativeButton("取消", null)
                .show();
    }

    // ==================== Menu ====================

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.action_manual) {
            showManualRecordDialog();
            return true;
        }
        if (id == R.id.action_logout) {
            new AlertDialog.Builder(this)
                    .setTitle("退出登录")
                    .setMessage("确定要退出登录吗？\n数据不会被删除。")
                    .setPositiveButton("退出", (d, w) -> LoginActivity.logout(this))
                    .setNegativeButton("取消", null)
                    .show();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}
