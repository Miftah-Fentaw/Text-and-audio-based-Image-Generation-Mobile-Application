package com.project.imagegeneration.data.api;

import com.project.imagegeneration.data.model.AuthDtos;
import com.project.imagegeneration.data.model.GenerationRequestDto;
import com.project.imagegeneration.data.model.GenerationResponseDto;
import com.project.imagegeneration.data.model.HealthDto;
import com.project.imagegeneration.data.model.HistoryResponseDto;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.HTTP;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.Part;
import retrofit2.http.PartMap;
import retrofit2.http.Path;
import retrofit2.http.Url;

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

    @POST("api/auth/register")
    Call<AuthDtos.Session> register(@Body AuthDtos.Register request);

    @POST("api/auth/login")
    Call<AuthDtos.Session> login(@Body AuthDtos.Login request);

    @GET("api/auth/me")
    Call<AuthDtos.UserDto> getMe();

    @PATCH("api/auth/me")
    Call<AuthDtos.UserDto> updateMe(@Body AuthDtos.ProfileUpdate request);

    @POST("api/auth/change-password")
    Call<Void> changePassword(@Body AuthDtos.PasswordChange request);

    @POST("api/auth/forgot-password")
    Call<Void> forgotPassword(@Body AuthDtos.PasswordReset request);

    @HTTP(method = "DELETE", path = "api/auth/me", hasBody = true)
    Call<Void> deleteMe(@Body AuthDtos.AccountDeletion request);
}
