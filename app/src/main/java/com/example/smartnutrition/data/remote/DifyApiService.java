package com.example.smartnutrition.data.remote;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.POST;

/**
 * Retrofit interface for Dify workflow APIs.
 * The response wrapper format is the same for all workflows;
 * only the request body and API key differ.
 */
public interface DifyApiService {

    @Headers({"Content-Type: application/json"})
    @POST("workflows/run")
    Call<RecognitionResponse> runWorkflow(@Body RecognitionRequest request);

    @Headers({"Content-Type: application/json"})
    @POST("workflows/run")
    Call<RecognitionResponse> runWorkflow2(@Body MealPlanRequest request);
}
