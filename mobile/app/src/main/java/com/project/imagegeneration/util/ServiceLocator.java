package com.project.imagegeneration.util;

import android.content.Context;

import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.api.ApiErrors;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.local.LocalAuthRepository;
import com.project.imagegeneration.data.local.LocalIdeaRepository;
import com.project.imagegeneration.data.local.LocalLibraryRepository;
import com.project.imagegeneration.data.local.TokenStore;
import com.project.imagegeneration.data.repository.ImageRepositoryImpl;
import com.project.imagegeneration.data.repository.RemoteAuthRepository;
import com.project.imagegeneration.domain.repository.AuthRepository;
import com.project.imagegeneration.domain.repository.IdeaRepository;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;

/** The one place that decides which implementation is behind each repository. */
public final class ServiceLocator {

    private static Context context;
    private static AppPreferences preferences;
    private static AuthRepository auth;
    private static IdeaRepository ideas;
    private static LibraryRepository library;
    private static ImageRepository images;

    private ServiceLocator() {
    }

    public static void init(Context appContext) {
        context = appContext.getApplicationContext();
        preferences = new AppPreferences(context);
        TokenStore tokens = new TokenStore(context);
        ApiErrors.init(context);
        ApiClient.init(preferences, tokens);
        // Set SERVER_ACCOUNTS in app/build.gradle.kts once the backend has the /api/auth endpoints
        auth = BuildConfig.SERVER_ACCOUNTS ? new RemoteAuthRepository(tokens) : new LocalAuthRepository(context);
        ideas = new LocalIdeaRepository(context);
        library = new LocalLibraryRepository(context, ideas);
        images = new ImageRepositoryImpl();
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

    public static IdeaRepository ideas() {
        return ideas;
    }

    public static LibraryRepository library() {
        return library;
    }

    public static ImageRepository images() {
        return images;
    }
}
