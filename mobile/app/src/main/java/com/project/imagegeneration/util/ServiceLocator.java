package com.project.imagegeneration.util;

import android.content.Context;

import com.project.imagegeneration.data.api.ApiClient;
import com.project.imagegeneration.data.local.AppPreferences;
import com.project.imagegeneration.data.local.LocalAuthRepository;
import com.project.imagegeneration.data.local.LocalIdeaRepository;
import com.project.imagegeneration.data.local.LocalLibraryRepository;
import com.project.imagegeneration.data.repository.ImageRepositoryImpl;
import com.project.imagegeneration.domain.repository.AuthRepository;
import com.project.imagegeneration.domain.repository.IdeaRepository;
import com.project.imagegeneration.domain.repository.ImageRepository;
import com.project.imagegeneration.domain.repository.LibraryRepository;

/** The one place that decides which implementation is behind each repository. */
public final class ServiceLocator {

    private static AppPreferences preferences;
    private static AuthRepository auth;
    private static IdeaRepository ideas;
    private static LibraryRepository library;
    private static ImageRepository images;

    private ServiceLocator() {
    }

    public static void init(Context context) {
        preferences = new AppPreferences(context);
        auth = new LocalAuthRepository(context);
        ideas = new LocalIdeaRepository(context);
        library = new LocalLibraryRepository(context, ideas);
        images = new ImageRepositoryImpl(ApiClient.getApiService());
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
