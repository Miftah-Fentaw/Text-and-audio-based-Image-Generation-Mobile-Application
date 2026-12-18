package com.project.imagegeneration.data.auth;

import com.project.imagegeneration.data.model.SupabaseDtos;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

/** The few Supabase Auth requests the app makes. The anon key is added to each by SupabaseClient. */
public interface SupabaseService {

    @POST("auth/v1/token?grant_type=id_token")
    Call<SupabaseDtos.Session> signInWithIdToken(@Body SupabaseDtos.IdTokenGrant body);

    @POST("auth/v1/token?grant_type=refresh_token")
    Call<SupabaseDtos.Session> refresh(@Body SupabaseDtos.RefreshGrant body);

    @POST("auth/v1/logout")
    Call<Void> logout(@Header("Authorization") String bearer);
}
