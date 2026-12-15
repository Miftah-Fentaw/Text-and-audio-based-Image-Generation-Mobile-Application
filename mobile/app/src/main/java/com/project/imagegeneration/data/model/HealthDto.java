package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;

/** Answer of GET /, the health check of the backend. */
public class HealthDto {

    @SerializedName("status")
    public String status;

    @SerializedName("message")
    public String message;

    @SerializedName("database")
    public String database;
}
