package com.project.imagegeneration.data.api;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

/** Tells the screens when the server ended the session, so the user can log in again. */
public final class SessionEvents {

    private static final MutableLiveData<Boolean> expired = new MutableLiveData<>(false);

    private SessionEvents() {
    }

    public static LiveData<Boolean> expired() {
        return expired;
    }

    /** Any thread. */
    static void expire() {
        expired.postValue(true);
    }

    /** Call once the user has been sent to log in. */
    public static void handled() {
        expired.setValue(false);
    }
}
