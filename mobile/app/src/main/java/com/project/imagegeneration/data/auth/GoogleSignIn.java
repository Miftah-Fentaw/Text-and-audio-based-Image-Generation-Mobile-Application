package com.project.imagegeneration.data.auth;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;
import android.os.CancellationSignal;
import android.util.Base64;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.credentials.ClearCredentialStateRequest;
import androidx.credentials.Credential;
import androidx.credentials.CredentialManager;
import androidx.credentials.CredentialManagerCallback;
import androidx.credentials.CustomCredential;
import androidx.credentials.GetCredentialRequest;
import androidx.credentials.GetCredentialResponse;
import androidx.credentials.exceptions.ClearCredentialException;
import androidx.credentials.exceptions.GetCredentialCancellationException;
import androidx.credentials.exceptions.GetCredentialException;
import androidx.credentials.exceptions.NoCredentialException;

import com.google.android.libraries.identity.googleid.GetSignInWithGoogleOption;
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential;
import com.project.imagegeneration.BuildConfig;
import com.project.imagegeneration.R;
import com.project.imagegeneration.domain.model.GoogleAccount;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Locale;

/**
 * Sign in with Google, through Android's Credential Manager. Google shows its own sheet to pick an
 * account and hands back an ID token, which Supabase checks with Google. A fresh nonce goes with
 * each sign in: Google gets its SHA-256 hash, Supabase the nonce itself.
 */
public final class GoogleSignIn {

    public interface Result {
        void onAccount(GoogleAccount account);

        /** The user closed Google's sheet. Nothing needs to be said. */
        void onCancelled();

        void onError(String message);
    }

    private GoogleSignIn() {
    }

    /** Whether this build has the Web client ID that Sign in with Google needs. */
    public static boolean isSetUp() {
        return !BuildConfig.GOOGLE_WEB_CLIENT_ID.trim().isEmpty();
    }

    public static void signIn(Activity activity, CancellationSignal cancel, Result result) {
        if (!isSetUp()) {
            result.onError(activity.getString(R.string.google_not_set_up));
            return;
        }
        String nonce = newNonce();
        GetSignInWithGoogleOption option = new GetSignInWithGoogleOption.Builder(BuildConfig.GOOGLE_WEB_CLIENT_ID.trim())
                .setNonce(sha256(nonce))
                .build();
        GetCredentialRequest request = new GetCredentialRequest.Builder()
                .addCredentialOption(option)
                .build();
        CredentialManager.create(activity).getCredentialAsync(activity, request, cancel,
                ContextCompat.getMainExecutor(activity),
                new CredentialManagerCallback<GetCredentialResponse, GetCredentialException>() {
                    @Override
                    public void onResult(GetCredentialResponse response) {
                        read(activity, response.getCredential(), nonce, result);
                    }

                    @Override
                    public void onError(@NonNull GetCredentialException e) {
                        if (e instanceof GetCredentialCancellationException) {
                            result.onCancelled();
                        } else if (e instanceof NoCredentialException) {
                            result.onError(activity.getString(R.string.google_no_account));
                        } else {
                            result.onError(activity.getString(R.string.google_failed));
                        }
                    }
                });
    }

    private static void read(Context context, Credential credential, String nonce, Result result) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            result.onError(context.getString(R.string.google_failed));
            return;
        }
        try {
            GoogleIdTokenCredential google = GoogleIdTokenCredential.createFrom(credential.getData());
            String name = google.getDisplayName() != null ? google.getDisplayName() : google.getId();
            Uri photo = google.getProfilePictureUri();
            result.onAccount(new GoogleAccount(google.getIdToken(), nonce, google.getId(), name,
                    photo != null ? photo.toString() : null));
        } catch (Exception e) {
            // The answer was not a Google ID token after all
            result.onError(context.getString(R.string.google_failed));
        }
    }

    private static String newNonce() {
        byte[] bytes = new byte[24];
        new SecureRandom().nextBytes(bytes);
        return Base64.encodeToString(bytes, Base64.URL_SAFE | Base64.NO_PADDING | Base64.NO_WRAP);
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder();
            for (byte b : digest) {
                hex.append(String.format(Locale.ROOT, "%02x", b));
            }
            return hex.toString();
        } catch (NoSuchAlgorithmException e) {
            // Every Android has SHA-256
            throw new IllegalStateException(e);
        }
    }

    /** Lets Google offer the account picker again next time, instead of signing in by itself. */
    public static void signOut(Context context) {
        CredentialManager.create(context).clearCredentialStateAsync(new ClearCredentialStateRequest(), null,
                ContextCompat.getMainExecutor(context),
                new CredentialManagerCallback<Void, ClearCredentialException>() {
                    @Override
                    public void onResult(Void unused) {
                    }

                    @Override
                    public void onError(@NonNull ClearCredentialException e) {
                    }
                });
    }
}
