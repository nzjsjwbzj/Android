package com.example.smartnutrition.data.remote;

import com.google.gson.annotations.SerializedName;

/**
 * Full Dify workflow-run API response.
 */
public class RecognitionResponse {

    @SerializedName("data")
    private Data data;

    public Data getData() { return data; }

    public static class Data {
        @SerializedName("id")
        private String id;

        @SerializedName("workflow_id")
        private String workflowId;

        /** "succeeded", "failed", "running", "stopped" */
        @SerializedName("status")
        private String status;

        /** Error message when status != "succeeded" */
        @SerializedName("error")
        private String error;

        @SerializedName("outputs")
        private Outputs outputs;

        public String getId() { return id; }
        public String getWorkflowId() { return workflowId; }
        public String getStatus() { return status; }
        public String getError() { return error; }
        public Outputs getOutputs() { return outputs; }
    }

    public static class Outputs {
        /**
         * JSON string like:
         * {"food_name":"...","calories":650,"unit":"千卡","analysis":"...","advice":"..."}
         * Note: the actual output variable name depends on the workflow's end node config.
         */
        @SerializedName("result")
        private String result;

        /** Fallback: some workflows use "text" as the default output name. */
        @SerializedName("text")
        private String text;

        /** Fallback: some workflows use "output" */
        @SerializedName("output")
        private String output;

        public String getResult() { return result; }
        public String getText() { return text; }
        public String getOutput() { return output; }

        /**
         * Try all known output field names and return the first non-null value.
         */
        public String getFirstOutput() {
            if (result != null && !result.isEmpty()) return result;
            if (text != null && !text.isEmpty()) return text;
            if (output != null && !output.isEmpty()) return output;
            return null;
        }
    }
}
