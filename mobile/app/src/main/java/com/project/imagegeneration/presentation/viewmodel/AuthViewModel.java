package com.project.imagegeneration.presentation.viewmodel;

import androidx.annotation.Nullable;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.project.imagegeneration.domain.model.GoogleAccount;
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

    /** While Google's sheet is open. */
    public void startSigningIn() {
        state.setValue(UiState.loading());
    }

    public void signInWithGoogle(GoogleAccount account) {
        state.setValue(UiState.loading());
        auth.signInWithGoogle(account, callback);
    }

    /** Debug builds only. */
    public void signInAsTestUser() {
        state.setValue(UiState.loading());
        auth.signInAsTestUser(callback);
    }

    public void updateName(String name) {
        state.setValue(UiState.loading());
        auth.updateName(name, callback);
    }

    /** Succeeds with no user once the account is gone. */
    public void deleteAccount() {
        state.setValue(UiState.loading());
        auth.deleteAccount(callback);
    }

    public void showError(String message) {
        state.setValue(UiState.error(message));
    }

    /** Call after an error has been shown, so it is not shown again. */
    public void reset() {
        state.setValue(UiState.idle());
    }
}
