package media.mint.app.util;

import android.content.Context;

import media.mint.app.data.api.ApiClient;
import media.mint.app.data.api.ApiErrors;
import media.mint.app.data.local.AppPreferences;
import media.mint.app.data.local.TokenStore;
import media.mint.app.data.repository.ImageRepositoryImpl;
import media.mint.app.data.repository.RemoteContentRepository;
import media.mint.app.data.repository.RemoteFeedRepository;
import media.mint.app.data.repository.RemoteLibraryRepository;
import media.mint.app.data.repository.SupabaseAuthRepository;
import media.mint.app.domain.repository.AuthRepository;
import media.mint.app.domain.repository.ContentRepository;
import media.mint.app.domain.repository.FeedRepository;
import media.mint.app.domain.repository.ImageRepository;
import media.mint.app.domain.repository.LibraryRepository;

/** The one place that decides which implementation is behind each repository. */
public final class ServiceLocator {

    private static Context context;
    private static AppPreferences preferences;
    private static AuthRepository auth;
    private static ContentRepository content;
    private static LibraryRepository library;
    private static ImageRepository images;
    private static FeedRepository feed;

    private ServiceLocator() {
    }

    public static void init(Context appContext) {
        context = appContext.getApplicationContext();
        preferences = new AppPreferences(context);
        TokenStore tokens = new TokenStore(context);
        ApiErrors.init(context);
        ApiClient.init(preferences, tokens);
        auth = new SupabaseAuthRepository(tokens);
        content = new RemoteContentRepository(context);
        library = new RemoteLibraryRepository(context, content);
        images = new ImageRepositoryImpl(preferences);
        feed = new RemoteFeedRepository();
    }

    public static Context context() {
        return context;
    }

    public static AppPreferences preferences() {
        return preferences;
    }

    public static AuthRepository auth() {
        return auth;
    }

    /** Ideas, styles, themes, prompt tips and prompt words, from the server's database */
    public static ContentRepository content() {
        return content;
    }

    public static LibraryRepository library() {
        return library;
    }

    public static ImageRepository images() {
        return images;
    }

    public static FeedRepository feed() {
        return feed;
    }
}
