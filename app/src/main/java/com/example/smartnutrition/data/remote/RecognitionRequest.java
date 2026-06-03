package com.example.smartnutrition.data.remote;

import com.google.gson.annotations.SerializedName;

/**
 * Request body sent to the Dify workflow run API.
 * Supports both file-upload (FileInput) and raw-base64 (String) modes.
 */
public class RecognitionRequest {

    @SerializedName("inputs")
    private Inputs inputs;

    @SerializedName("response_mode")
    private String responseMode;

    @SerializedName("user")
    private String user;

    // ---- Constructors ----

    /** Construct with a FileInput (proper Dify way for image-type inputs). */
    public RecognitionRequest(FileInput fileInput) {
        this.inputs = new Inputs(fileInput);
        this.responseMode = "blocking";
        this.user = "android_user";
    }

    /** Construct with a raw base64 string (for text-type inputs). */
    public static RecognitionRequest forBase64(String base64Image) {
        RecognitionRequest req = new RecognitionRequest();
        req.inputs = new Inputs(base64Image);
        req.responseMode = "blocking";
        req.user = "android_user";
        return req;
    }

    private RecognitionRequest() {}

    // ---- Getters ----

    public Inputs getInputs() { return inputs; }
    public String getResponseMode() { return responseMode; }
    public String getUser() { return user; }

    // ================================================================
    //  Inner classes
    // ================================================================

    /**
     * Holds a single key "food_image" whose value is either a
     * FileInput object (standard Dify way) or a plain base64 String.
     */
    public static class Inputs {
        @SerializedName("imageUrl")
        private Object foodImage;

        public Inputs(Object foodImage) {
            this.foodImage = foodImage;
        }

        public Object getFoodImage() { return foodImage; }
    }

    /**
     * Dify file-reference format for image/file-type workflow inputs.
     * Serializes to: {"transfer_method":"local_file","upload_file_id":"xxx","type":"image"}
     */
    public static class FileInput {
        @SerializedName("transfer_method")
        private String transferMethod;

        @SerializedName("upload_file_id")
        private String uploadFileId;

        @SerializedName("type")
        private String type;

        public FileInput(String uploadFileId) {
            this.transferMethod = "local_file";
            this.uploadFileId = uploadFileId;
            this.type = "image";
        }

        public String getTransferMethod() { return transferMethod; }
        public String getUploadFileId() { return uploadFileId; }
        public String getType() { return type; }
    }
}
