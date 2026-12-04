package com.project.imagegeneration;

import android.app.Application;

import com.project.imagegeneration.util.ServiceLocator;

public class MediaHubApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        ServiceLocator.init(this);
        ServiceLocator.preferences().applyDarkMode();
    }
}
