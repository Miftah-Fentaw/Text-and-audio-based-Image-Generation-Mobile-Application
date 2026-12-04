package com.project.imagegeneration.data.api;

import com.project.imagegeneration.data.model.GenerationResponseDto;
import com.project.imagegeneration.data.model.HistoryResponseDto;
import com.project.imagegeneration.data.model.TextPromptDto;

import okhttp3.MultipartBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.Path;

public interface ApiService {

    @POST("api/generate/text")
    Call<GenerationResponseDto> generateFromText(@Body TextPromptDto request);

    @Multipart
    @POST("api/generate/audio")
    Call<GenerationResponseDto> generateFromAudio(@Part MultipartBody.Part audioFile);

    @GET("api/generations/{id}")
    Call<GenerationResponseDto> getGeneration(@Path("id") String id);

    @GET("api/history")
    Call<HistoryResponseDto> getHistory();
}
