package media.mint.app.data.api;

import media.mint.app.data.model.ApiDtos;

import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.DELETE;
import retrofit2.http.GET;
import retrofit2.http.Header;
import retrofit2.http.Multipart;
import retrofit2.http.PATCH;
import retrofit2.http.POST;
import retrofit2.http.PUT;
import retrofit2.http.Part;
import retrofit2.http.PartMap;
import retrofit2.http.Path;
import retrofit2.http.Query;
import retrofit2.http.Url;

/** Every request to the Mint server. docs/api.md describes them. All but health need a session. */
public interface ApiService {

    /** Pass "./" for the address of the server itself. */
    @GET
    Call<ApiDtos.Health> health(@Url String url);

    @GET("api/models")
    Call<ApiDtos.Models> getModels();

    /** Ideas, styles, themes, tips and prompt words. 304 with no body when the ETag still matches. */
    @GET("api/content")
    Call<ApiDtos.Content> getContent(@Header("If-None-Match") String etag);

    // Making images

    @POST("api/generate/text")
    Call<ApiDtos.Generation> generate(@Body ApiDtos.GenerationRequest request);

    @Multipart
    @POST("api/generate/audio")
    Call<ApiDtos.Generation> generateFromAudio(@Part MultipartBody.Part audioFile,
                                               @PartMap Map<String, RequestBody> options);

    @GET("api/generations/{id}")
    Call<ApiDtos.Generation> getGeneration(@Path("id") String id);

    @POST("api/generations/{id}/cancel")
    Call<ApiDtos.Generation> cancelGeneration(@Path("id") String id);

    @PATCH("api/generations/{id}")
    Call<ApiDtos.Generation> setVisibility(@Path("id") String id, @Body ApiDtos.Visibility body);

    @DELETE("api/generations/{id}")
    Call<Void> deleteGeneration(@Path("id") String id);

    // The user's library

    @GET("api/history")
    Call<ApiDtos.GenerationPage> getHistory(@Query("status") String status, @Query("limit") int limit,
                                            @Query("cursor") String cursor);

    @DELETE("api/history")
    Call<Void> clearHistory();

    @GET("api/favorites")
    Call<ApiDtos.Ids> getFavorites();

    @PUT("api/favorites/{id}")
    Call<ApiDtos.Favorite> addFavorite(@Path("id") String id);

    @DELETE("api/favorites/{id}")
    Call<ApiDtos.Favorite> removeFavorite(@Path("id") String id);

    @GET("api/saved-ideas")
    Call<ApiDtos.Ids> getSavedIdeas();

    @PUT("api/saved-ideas/{key}")
    Call<Void> saveIdea(@Path("key") String key);

    @DELETE("api/saved-ideas/{key}")
    Call<Void> forgetIdea(@Path("key") String key);

    // Explore

    @GET("api/feed")
    Call<ApiDtos.FeedPage> getFeed(@Query("sort") String sort, @Query("q") String query,
                                   @Query("user_id") String userId, @Query("limit") int limit,
                                   @Query("cursor") String cursor);

    @GET("api/feed/{id}")
    Call<ApiDtos.PublicImage> getPublicImage(@Path("id") String id);

    @POST("api/feed/{id}/report")
    Call<Void> report(@Path("id") String id, @Body ApiDtos.Report body);

    /** Takes a report back: the image shows in Explore for this user again. */
    @DELETE("api/feed/{id}/report")
    Call<Void> takeBackReport(@Path("id") String id);

    @GET("api/reports")
    Call<ApiDtos.ReportedList> getReported();

    /** Hearts other people gave the user's images, newest first. */
    @GET("api/me/activity")
    Call<ApiDtos.ActivityPage> getActivity(@Query("limit") int limit, @Query("cursor") String cursor);

    @GET("api/users/{id}")
    Call<ApiDtos.Profile> getProfile(@Path("id") String id);

    // The account

    @GET("api/me")
    Call<ApiDtos.Me> getMe();

    @PATCH("api/me")
    Call<ApiDtos.Me> updateMe(@Body ApiDtos.MeUpdate body);

    @DELETE("api/me")
    Call<Void> deleteMe();
}
