package com.project.imagegeneration.presentation.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.domain.model.User;
import com.project.imagegeneration.domain.repository.AuthRepository;
import com.project.imagegeneration.presentation.state.UiState;
import com.project.imagegeneration.util.ServiceLocator;

public class AuthViewModel extends ViewModel {

    private final AuthRepository auth = ServiceLocator.auth();
    private final MutableLiveData<UiState<User>> state = new MutableLiveData<>(UiState.idle());

    private final AuthRepository.Callback callback = new AuthRepository.Callback() {
        @Override
        public void onSuccess(@Nullable User user) {
            state.setValue(UiState.success(user));
        }

        @Override
        public void onError(String errorMessage) {
            state.setValue(UiState.error(errorMessage));
        }
    };

    public LiveData<UiState<User>> getState() {
        return state;
    }

    public void signUp(String name, String email, String password) {
        state.setValue(UiState.loading());
        auth.signUp(name, email, password, callback);
    }

    public void signIn(String email, String password) {
        state.setValue(UiState.loading());
        auth.signIn(email, password, callback);
    }

    public void resetPassword(String email, @Nullable String newPassword) {
        state.setValue(UiState.loading());
        auth.resetPassword(email, newPassword, callback);
    }

    public void updateProfile(String name, String currentPassword, String newPassword) {
        state.setValue(UiState.loading());
        auth.updateProfile(name, currentPassword, newPassword, callback);
    }

    /** Succeeds with no user once the account is gone. */
    public void deleteAccount(String password) {
        state.setValue(UiState.loading());
        auth.deleteAccount(password, callback);
    }

    /** Call after an error has been shown, so it is not shown again. */
    public void reset() {
        state.setValue(UiState.idle());
    }
}
