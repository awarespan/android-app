package com.awarespan.guardian.data.remote.dto;

import com.google.gson.annotations.SerializedName;

/** Request contract for operator verification on the canonical Spring Boot API. */
public class VerificationRequest {
    @SerializedName("label")
    public String label;

    @SerializedName("notes")
    public String notes;

    @SerializedName("confidence")
    public Double confidence;

    public VerificationRequest(String label, String notes, Double confidence) {
        this.label = label;
        this.notes = notes;
        this.confidence = confidence;
    }
}
