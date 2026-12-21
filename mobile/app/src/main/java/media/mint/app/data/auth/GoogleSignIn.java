package media.mint.app.data.auth;

import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.content.pm.Signature;
import android.content.pm.SigningInfo;
import android.net.Uri;
import android.os.Build;
import android.os.CancellationSignal;
import android.util.Base64;
import android.util.Log;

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
import media.mint.app.BuildConfig;
import media.mint.app.R;
import media.mint.app.domain.model.GoogleAccount;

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

    private static final String TAG = "GoogleSignIn";
    /** Google's error when no Android OAuth client matches this app's package and signing key. */
    static final String CONSOLE_NOT_SET_UP = "28444";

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
                            result.onError(describe(activity, e));
                        }
                    }
                });
    }

    /**
     * What to tell the user. Google's own reason is logged. Release builds just ask to try again;
     * debug builds name the reason, and for a Google Cloud setup problem say what to register.
     */
    private static String describe(Context context, GetCredentialException e) {
        String kind = e.getClass().getSimpleName();
        String reason = e.getMessage() != null && !e.getMessage().trim().isEmpty() ? e.getMessage().trim() : kind;
        Log.w(TAG, "Sign in with Google failed: " + kind + ": " + reason);
        if (!BuildConfig.DEBUG) {
            return context.getString(R.string.google_failed);
        }
        if (isConsoleNotSetUp(reason)) {
            String sha1 = signingSha1(context);
            Log.w(TAG, "Google Cloud needs an Android OAuth client for " + context.getPackageName() + " with SHA-1 " + sha1
                    + ", in the same project as the Web client ID.");
            return context.getString(R.string.google_console_not_set_up, context.getPackageName(), sha1);
        }
        return context.getString(R.string.google_failed_reason, reason);
    }

    /** Whether Google's message is the one for a missing or mismatched Android OAuth client. */
    static boolean isConsoleNotSetUp(String reason) {
        return reason != null && (reason.contains(CONSOLE_NOT_SET_UP) || reason.contains("Developer console is not set up"));
    }

    /**
     * The SHA-1 of the key this build is signed with, written as Google Cloud asks for it, or "?" if
     * it can't be read. Only shown to the developer; nothing is decided by it.
     */
    @SuppressLint("PackageManagerGetSignatures")
    @SuppressWarnings("deprecation")
    private static String signingSha1(Context context) {
        try {
            PackageManager packages = context.getPackageManager();
            Signature signature;
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                SigningInfo info = packages.getPackageInfo(context.getPackageName(),
                        PackageManager.GET_SIGNING_CERTIFICATES).signingInfo;
                if (info == null) {
                    return "?";
                }
                Signature[] signers = info.hasMultipleSigners()
                        ? info.getApkContentsSigners() : info.getSigningCertificateHistory();
                // The history ends with the key in use now
                signature = info.hasMultipleSigners() ? signers[0] : signers[signers.length - 1];
            } else {
                signature = packages.getPackageInfo(context.getPackageName(), PackageManager.GET_SIGNATURES).signatures[0];
            }
            return fingerprint(MessageDigest.getInstance("SHA-1").digest(signature.toByteArray()));
        } catch (PackageManager.NameNotFoundException | NoSuchAlgorithmException | RuntimeException e) {
            return "?";
        }
    }

    /** Bytes as upper-case hex pairs with colons, like {@code EA:E8:C0}. */
    static String fingerprint(byte[] bytes) {
        StringBuilder hex = new StringBuilder();
        for (byte b : bytes) {
            if (hex.length() > 0) {
                hex.append(':');
            }
            hex.append(String.format(Locale.ROOT, "%02X", b));
        }
        return hex.toString();
    }

    private static void read(Context context, Credential credential, String nonce, Result result) {
        if (!(credential instanceof CustomCredential)
                || !GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL.equals(credential.getType())) {
            Log.w(TAG, "Sign in with Google answered with another kind of credential: " + credential.getType());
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
            Log.w(TAG, "Sign in with Google answered with a token that couldn't be read", e);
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
