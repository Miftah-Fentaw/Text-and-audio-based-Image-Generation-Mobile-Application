package com.project.imagegeneration.data.model;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class HistoryResponseDto {

    @SerializedName("items")
    private List<GenerationResponseDto> items;

    public List<GenerationResponseDto> getItems() {
        return items;
    }
}
