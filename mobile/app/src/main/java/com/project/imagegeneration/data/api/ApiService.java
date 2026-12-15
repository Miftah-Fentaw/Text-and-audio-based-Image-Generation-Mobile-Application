package com.project.imagegeneration.data.api;

import com.project.imagegeneration.data.model.AuthDtos;
import com.project.imagegeneration.data.model.GenerationRequestDto;
import com.project.imagegeneration.data.model.GenerationResponseDto;
import com.project.imagegeneration.data.model.HealthDto;
import com.project.imagegeneration.data.model.HistoryResponseDto;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.PartMap;
import retrofit2.http.Path;
import retrofit2.http.Url;

import java.util.Map;

/** Every request the app makes. docs/api.md describes them for the backend. */
public interface ApiService {

    /** Pass "./" for the address of the server itself. */
    @GET
    Call<HealthDto> health(@Url String url);

    // Images

    @POST("api/generate/text")
    Call<GenerationResponseDto> generate(@Body GenerationRequestDto request);

    @Multipart
    @POST("api/generate/audio")
    Call<GenerationResponseDto> generateFromAudio(@Part MultipartBody.Part audioFile,
                                                  @PartMap Map<String, RequestBody> options);

    @GET("api/generations/{id}")
    Call<GenerationResponseDto> getGeneration(@Path("id") String id);

    @POST("api/generations/{id}/cancel")
    Call<Void> cancelGeneration(@Path("id") String id);

    @DELETE("api/generations/{id}")
    Call<Void> deleteGeneration(@Path("id") String id);

    @GET("api/history")
    Call<HistoryResponseDto> getHistory();

    // Accounts, used when BuildConfig.SERVER_ACCOUNTS is true

    @POST("api/auth/google")
    Call<AuthDtos.Session> signInWithGoogle(@Body AuthDtos.GoogleSignIn request);

    @GET("api/auth/me")
    Call<AuthDtos.UserDto> getMe();

    @PATCH("api/auth/me")
    Call<AuthDtos.UserDto> updateMe(@Body AuthDtos.ProfileUpdate request);

    @DELETE("api/auth/me")
    Call<Void> deleteMe();
}
