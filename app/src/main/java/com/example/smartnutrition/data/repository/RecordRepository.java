package com.example.smartnutrition.data.repository;

import android.app.Application;
import android.util.Base64;
import android.util.Log;

import androidx.lifecycle.LiveData;

import com.example.smartnutrition.BuildConfig;
import com.example.smartnutrition.data.local.Profile;
import com.example.smartnutrition.data.local.Record;
import com.example.smartnutrition.data.local.RecordDao;
import com.example.smartnutrition.data.local.RecordDatabase;
import com.example.smartnutrition.data.remote.FileUploadResponse;
import com.example.smartnutrition.data.remote.MealPlanRequest;
import com.example.smartnutrition.data.remote.MealPlanResponse;
import com.example.smartnutrition.data.remote.NutritionInfo;
import com.example.smartnutrition.data.remote.RecognitionRequest;
import com.example.smartnutrition.data.remote.RecognitionResponse;
import com.example.smartnutrition.data.remote.DifyApiService;
import com.google.gson.Gson;
import com.google.gson.JsonSyntaxException;

import java.io.IOException;
import java.util.Calendar;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.OkHttpClient;
import okhttp3.RequestBody;
import okhttp3.logging.HttpLoggingInterceptor;
import retrofit2.Response;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

/**
 * Repository bridging local Room DB and remote Dify API.
 *
 * Recognition flow:
 *   1. Primary:  send base64 string directly in inputs.food_image
 *      (for text-type workflow inputs — the original design)
 *   2. Fallback: upload file → run workflow with file_id
 *      (for file-type workflow inputs)
 */
public class RecordRepository {

    private static final String TAG = "RecordRepository";
    private static final int TIMEOUT_SECONDS = 60;

    private final RecordDao recordDao;
    private final DifyApiService difyApiService;
    private final DifyApiService mealPlanApiService;
    private final Gson gson;
    private final ExecutorService executor;
    private final OkHttpClient okHttpClient;
    private final String baseUrl;
    private final String apiKey;
    private final String mealPlanApiKey;

    public RecordRepository(Application application) {
        RecordDatabase db = RecordDatabase.getInstance(application);
        recordDao = db.recordDao();
        gson = new Gson();
        executor = Executors.newSingleThreadExecutor();

        apiKey = BuildConfig.DIFY_API_KEY;
        mealPlanApiKey = BuildConfig.DIFY_MEAL_PLAN_API_KEY;

        // Normalize URL: user can configure "http://ip" or "http://ip/v1"
        String url = BuildConfig.DIFY_API_URL;
        url = url.replaceAll("/v1/?$", "");
        if (!url.endsWith("/")) {
            url += "/";
        }
        url += "v1/";
        baseUrl = url;

        Log.d(TAG, "Dify baseUrl = " + baseUrl);

        HttpLoggingInterceptor logging = new HttpLoggingInterceptor(
                msg -> Log.d(TAG, "HTTP: " + msg));
        logging.setLevel(HttpLoggingInterceptor.Level.BODY);

        okHttpClient = new OkHttpClient.Builder()
                .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                .addInterceptor(logging)
                .build();

        // Retrofit for food recognition (apiKey)
        OkHttpClient foodClient = okHttpClient.newBuilder()
                .addInterceptor(chain -> {
                    okhttp3.Request request = chain.request().newBuilder()
                            .addHeader("Authorization", "Bearer " + apiKey)
                            .build();
                    return chain.proceed(request);
                })
                .build();

        Retrofit foodRetrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(foodClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        difyApiService = foodRetrofit.create(DifyApiService.class);

        // Retrofit for meal plan (mealPlanApiKey)
        OkHttpClient mealPlanClient = okHttpClient.newBuilder()
                .addInterceptor(chain -> {
                    okhttp3.Request request = chain.request().newBuilder()
                            .addHeader("Authorization", "Bearer " + mealPlanApiKey)
                            .build();
                    return chain.proceed(request);
                })
                .build();

        Retrofit mealPlanRetrofit = new Retrofit.Builder()
                .baseUrl(baseUrl)
                .client(mealPlanClient)
                .addConverterFactory(GsonConverterFactory.create())
                .build();

        mealPlanApiService = mealPlanRetrofit.create(DifyApiService.class);
    }

    // ==================== Local DB ====================

    public LiveData<List<Record>> getAllByUser(long userId) {
        return recordDao.getAllByUser(userId);
    }

    public void insertRecord(Record record) {
        executor.execute(() -> recordDao.insert(record));
    }

    public void insertRecordLocal(Record record) {
        executor.execute(() -> recordDao.insert(record));
    }

    public void deleteRecord(Record record) {
        executor.execute(() -> recordDao.delete(record));
    }

    // ==================== Remote API ====================

    public interface RecognitionCallback {
        void onSuccess(NutritionInfo nutritionInfo);
        void onError(String errorMessage);
    }

    /**
     * Recognize food from JPEG image bytes.
     *
     * Tries file-upload first (for file-type inputs like "imageUrl"),
     * then falls back to base64 (for text-type inputs).
     */
    public void recognizeFood(byte[] imageBytes, RecognitionCallback callback) {
        executor.execute(() -> {
            String fileError = "未尝试";
            String base64Error = "未尝试";

            // === Attempt 1: file upload (for file-type inputs) ===
            Log.d(TAG, "Trying file-upload mode...");
            String fileId = uploadFileToDify(imageBytes);
            if (fileId != null) {
                Log.d(TAG, "File uploaded, id=" + fileId);
                RecognitionRequest fileReq = new RecognitionRequest(
                        new RecognitionRequest.FileInput(fileId));
                Log.d(TAG, "File-input request: " + gson.toJson(fileReq));
                WorkflowResult r1 = callWorkflowSync(fileReq);
                if (r1.info != null) {
                    callback.onSuccess(r1.info);
                    return;
                }
                fileError = "文件已上传(id=" + fileId + ")\n工作流返回: " + r1.error;
                Log.w(TAG, "File mode failed: " + r1.error);
            } else {
                fileError = "文件上传失败(网络错误或服务器拒绝)";
                Log.w(TAG, "File upload failed");
            }

            // === Attempt 2: base64 direct (fallback) ===
            String base64 = Base64.encodeToString(imageBytes, Base64.NO_WRAP);
            Log.d(TAG, "Trying base64 mode, length=" + base64.length());
            RecognitionRequest base64Req = RecognitionRequest.forBase64(base64);
            Log.d(TAG, "Base64 request: " + gson.toJson(base64Req));
            WorkflowResult r2 = callWorkflowSync(base64Req);
            if (r2.info != null) {
                callback.onSuccess(r2.info);
                return;
            }
            base64Error = r2.error;

            callback.onError("识别失败。\n\n【方式1 文件上传】\n" + fileError
                    + "\n\n【方式2 base64】\n" + base64Error
                    + "\n\n请检查 Dify 工作流中 imageUrl 变量的类型配置");
        });
    }

    /** Result holder for synchronous workflow call. */
    private static class WorkflowResult {
        NutritionInfo info;
        String error;
        WorkflowResult(NutritionInfo info, String error) {
            this.info = info;
            this.error = error;
        }
    }

    /**
     * Execute a workflow-run request SYNCHRONOUSLY.
     * Must be called from a background thread.
     */
    private WorkflowResult callWorkflowSync(RecognitionRequest request) {
        try {
            Response<RecognitionResponse> response = difyApiService.runWorkflow(request).execute();

            String errorBody = "";
            try {
                if (response.errorBody() != null) {
                    errorBody = response.errorBody().string();
                }
            } catch (IOException ignored) {}

            Log.d(TAG, "Workflow HTTP " + response.code() + " errorBody=" + errorBody);

            if (!response.isSuccessful()) {
                return new WorkflowResult(null, "HTTP " + response.code() + "\n" + errorBody);
            }

            RecognitionResponse body = response.body();
            String fullBody = gson.toJson(body);
            Log.d(TAG, "Workflow success body: " + fullBody);

            if (body == null || body.getData() == null) {
                return new WorkflowResult(null, "API 返回为空\n完整返回: " + fullBody);
            }

            // Check workflow execution status
            RecognitionResponse.Data data = body.getData();
            String status = data.getStatus();
            String wfError = data.getError();
            Log.d(TAG, "Workflow status=" + status + " error=" + wfError);

            if (!"succeeded".equals(status)) {
                return new WorkflowResult(null,
                        "工作流未成功 (status=" + status + ")\n"
                        + (wfError != null ? "错误: " + wfError + "\n" : "")
                        + "完整返回: " + fullBody);
            }

            // Try all known output field names
            if (data.getOutputs() == null) {
                return new WorkflowResult(null,
                        "outputs 为空\n完整返回: " + fullBody);
            }

            String resultJson = data.getOutputs().getFirstOutput();
            if (resultJson == null) {
                return new WorkflowResult(null,
                        "工作流执行成功，但 outputs 中没有找到 result/text/output 字段\n"
                        + "outputs: " + gson.toJson(data.getOutputs()) + "\n"
                        + "请在 Dify 工作流结束节点中设置输出变量名");
            }

            Log.d(TAG, "Result JSON: " + resultJson);
            NutritionInfo info = gson.fromJson(resultJson, NutritionInfo.class);
            if (info == null || info.getFoodName() == null) {
                return new WorkflowResult(null,
                        "JSON 解析成功，但缺少 food_name 字段\n"
                        + "原始输出: " + resultJson);
            }

            return new WorkflowResult(info, null);

        } catch (IOException e) {
            Log.e(TAG, "Workflow network error", e);
            return new WorkflowResult(null, "网络请求失败: " + e.getMessage());
        } catch (JsonSyntaxException e) {
            Log.e(TAG, "JSON parse error", e);
            return new WorkflowResult(null, "JSON 解析失败: " + e.getMessage());
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error", e);
            return new WorkflowResult(null, "未知错误: " + e.getMessage());
        }
    }

    // ---- File upload ----

    private String uploadFileToDify(byte[] imageBytes) {
        try {
            String fileName = "food_" + System.currentTimeMillis() + ".jpg";
            RequestBody fileBody = RequestBody.create(
                    MediaType.parse("image/jpeg"), imageBytes);
            MultipartBody.Part filePart = MultipartBody.Part.createFormData(
                    "file", fileName, fileBody);

            okhttp3.Request request = new okhttp3.Request.Builder()
                    .url(baseUrl + "files/upload")
                    .addHeader("Authorization", "Bearer " + apiKey)
                    .post(new MultipartBody.Builder()
                            .setType(MultipartBody.FORM)
                            .addPart(filePart)
                            .addFormDataPart("user", "android_user")
                            .build())
                    .build();

            okhttp3.Response response = okHttpClient.newCall(request).execute();
            String body = response.body() != null ? response.body().string() : "";
            Log.d(TAG, "File upload: HTTP " + response.code() + " body=" + body);

            if (response.isSuccessful()) {
                FileUploadResponse uploadResp = gson.fromJson(body, FileUploadResponse.class);
                if (uploadResp != null && uploadResp.getId() != null) {
                    return uploadResp.getId();
                }
            } else {
                Log.e(TAG, "File upload non-success: " + body);
            }
        } catch (IOException e) {
            Log.e(TAG, "File upload error", e);
        }
        return null;
    }

    // ==================== Meal Plan API ====================

    public interface MealPlanCallback {
        void onSuccess(MealPlanResponse mealPlan);
        void onError(String errorMessage);
    }

    /**
     * Request an AI-generated meal plan based on user profile.
     */
    public void requestMealPlan(Profile profile, MealPlanCallback callback) {
        if (mealPlanApiKey == null || mealPlanApiKey.isEmpty()) {
            callback.onError("未配置饮食推荐工作流 API 密钥\n请在 local.properties 中设置 difyMealPlanApiKey");
            return;
        }

        executor.execute(() -> {
            MealPlanRequest req = new MealPlanRequest(profile);
            String reqJson = gson.toJson(req);
            Log.d(TAG, "MealPlan request: " + reqJson);
            String rawBody = "";

            try {
                // Use a fresh OkHttpClient WITHOUT body-level logging
                // (logging interceptor at BODY level can consume the response stream)
                OkHttpClient plainClient = new OkHttpClient.Builder()
                        .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .writeTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                        .build();

                okhttp3.RequestBody body = okhttp3.RequestBody.create(
                        MediaType.parse("application/json"), reqJson);
                okhttp3.Request httpReq = new okhttp3.Request.Builder()
                        .url(baseUrl + "workflows/run")
                        .addHeader("Authorization", "Bearer " + mealPlanApiKey)
                        .addHeader("Content-Type", "application/json")
                        .post(body)
                        .build();

                okhttp3.Response httpResp = plainClient.newCall(httpReq).execute();
                rawBody = httpResp.body() != null ? httpResp.body().string() : "";
                Log.d(TAG, "MealPlan HTTP " + httpResp.code()
                        + " bodyLen=" + rawBody.length());

                if (!httpResp.isSuccessful()) {
                    callback.onError("HTTP " + httpResp.code() + "\n" + rawBody);
                    return;
                }

                // Parse manually via JsonObject — more robust than mapped classes
                com.google.gson.JsonObject root = gson.fromJson(rawBody,
                        com.google.gson.JsonObject.class);
                com.google.gson.JsonObject dataObj = root.getAsJsonObject("data");
                if (dataObj == null) {
                    callback.onError("返回中无 data 字段\n原始返回: " + rawBody);
                    return;
                }

                String status = dataObj.get("status") != null
                        ? dataObj.get("status").getAsString() : "unknown";
                if (!"succeeded".equals(status)) {
                    String err = dataObj.get("error") != null
                            ? dataObj.get("error").getAsString() : "";
                    callback.onError("工作流未成功 (status=" + status + ")\n"
                            + err + "\n原始返回: " + rawBody);
                    return;
                }

                com.google.gson.JsonObject outputs = dataObj.getAsJsonObject("outputs");
                if (outputs == null || outputs.entrySet().isEmpty()) {
                    callback.onError("outputs 为空\n原始返回: " + rawBody);
                    return;
                }

                // Get the first output value (whatever its key name is)
                String firstKey = outputs.entrySet().iterator().next().getKey();
                String resultJson = outputs.get(firstKey).getAsString();
                Log.d(TAG, "MealPlan output key=" + firstKey + " value=" + resultJson);

                // Now parse that string as MealPlanResponse
                // The LLM might output Markdown, not JSON — handle both
                MealPlanResponse mealPlan;
                try {
                    mealPlan = gson.fromJson(resultJson, MealPlanResponse.class);
                } catch (JsonSyntaxException e) {
                    // AI may have returned Markdown instead of JSON
                    callback.onError("AI 返回的不是 JSON 格式，可能是 Markdown 文本。\n"
                            + "请在 Dify 工作流 LLM 节点的提示词中要求输出纯 JSON。\n\n"
                            + "实际输出:\n" + resultJson.substring(0,
                                    Math.min(500, resultJson.length())) + "...");
                    return;
                }

                if (mealPlan == null || mealPlan.getBreakfast() == null) {
                    callback.onError("AI输出缺少必要字段 (breakfast等)\n\nAI输出:\n"
                            + resultJson.substring(0,
                                    Math.min(800, resultJson.length())));
                    return;
                }

                callback.onSuccess(mealPlan);

            } catch (JsonSyntaxException e) {
                Log.e(TAG, "MealPlan JSON error", e);
                callback.onError("JSON 解析失败: " + e.getMessage()
                        + "\n\n原始返回:\n" + rawBody);
            } catch (IOException e) {
                Log.e(TAG, "MealPlan network error", e);
                callback.onError("网络请求失败: " + e.getMessage());
            } catch (Exception e) {
                Log.e(TAG, "MealPlan error", e);
                callback.onError(e.getClass().getSimpleName() + ": " + e.getMessage()
                        + "\n\n原始返回:\n" + rawBody);
            }
        });
    }

    // ==================== Helpers ====================

    private long[] getTodayRange() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        long start = cal.getTimeInMillis();
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        long end = cal.getTimeInMillis();
        return new long[]{start, end};
    }
}
