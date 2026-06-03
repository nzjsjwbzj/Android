package com.example.smartnutrition.data.remote;

import com.google.gson.annotations.SerializedName;

/**
 * Response from Dify file upload API (POST /v1/files/upload).
 */
public class FileUploadResponse {

    @SerializedName("id")
    private String id;

    @SerializedName("name")
    private String name;

    @SerializedName("size")
    private long size;

    @SerializedName("extension")
    private String extension;

    @SerializedName("mime_type")
    private String mimeType;

    @SerializedName("created_by")
    private String createdBy;

    @SerializedName("created_at")
    private long createdAt;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public String getExtension() { return extension; }
    public void setExtension(String extension) { this.extension = extension; }

    public String getMimeType() { return mimeType; }
    public void setMimeType(String mimeType) { this.mimeType = mimeType; }

    public String getCreatedBy() { return createdBy; }
    public void setCreatedBy(String createdBy) { this.createdBy = createdBy; }

    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
}
