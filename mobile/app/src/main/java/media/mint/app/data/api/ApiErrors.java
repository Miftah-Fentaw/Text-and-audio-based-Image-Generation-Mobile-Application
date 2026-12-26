package media.mint.app.data.api;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import media.mint.app.R;

import java.io.IOException;
import java.io.InterruptedIOException;

import okhttp3.ResponseBody;
import retrofit2.Response;

/** Turns failed requests into sentences for the user. */
public final class ApiErrors {

    private static Context context;

    private ApiErrors() {
    }

    public static void init(Context appContext) {
        context = appContext.getApplicationContext();
    }

    public static String text(@StringRes int message) {
        return context.getString(message);
    }

    public static String format(@StringRes int message, Object... args) {
        return context.getString(message, args);
    }

    public static String describe(Throwable t) {
        return text(messageFor(t, Connectivity.hasNoNetwork(), Connectivity.hasNoInternet()));
    }

    /**
     * @param noNetwork  the phone has no connection
     * @param noInternet it has one, but without internet behind it
     */
    @StringRes
    static int messageFor(Throwable t, boolean noNetwork, boolean noInternet) {
        if (!(t instanceof IOException)) {
            return R.string.error_bad_answer;
        }
        if (t instanceof SessionException && ((SessionException) t).isEnded()) {
            return R.string.error_session;
        }
        if (noNetwork) {
            return R.string.error_offline;
        }
        if (noInternet) {
            return R.string.error_no_internet;
        }
        if (t instanceof SessionException) {
            return R.string.error_session_check;
        }
        // A limit on the whole call ends it with this parent of SocketTimeoutException
        if (t instanceof InterruptedIOException) {
            return R.string.error_timeout;
        }
        return R.string.error_no_connection;
    }

    public static String describe(Response<?> response) {
        String detail = readDetail(response.errorBody());
        if (detail != null) {
            return detail;
        }
        switch (response.code()) {
            case 401:
                return text(R.string.error_session);
            case 404:
            case 405:
                return text(R.string.error_not_on_server);
            case 502:
            case 503:
            case 504:
                return text(R.string.error_server_busy);
            case 413:
                return text(R.string.error_too_large);
            case 429:
                return text(R.string.error_too_many);
            default:
                return context.getString(R.string.error_server_code, response.code());
        }
    }

    /** FastAPI puts a readable message in "detail" when an endpoint raises an HTTPException. */
    @Nullable
    private static String readDetail(@Nullable ResponseBody body) {
        if (body == null) {
            return null;
        }
        try {
            JsonElement json = JsonParser.parseString(body.string());
            JsonElement detail = json.isJsonObject() ? json.getAsJsonObject().get("detail") : null;
            // A field the server didn't accept comes as a list: [{"msg": "...", ...}]
            if (detail != null && detail.isJsonArray() && detail.getAsJsonArray().size() > 0
                    && detail.getAsJsonArray().get(0).isJsonObject()) {
                detail = detail.getAsJsonArray().get(0).getAsJsonObject().get("msg");
            }
            if (detail == null || !detail.isJsonPrimitive()) {
                return null;
            }
            // Pydantic puts this in front of the server's own sentences
            return detail.getAsString().replaceFirst("^Value error, ", "");
        } catch (IOException | JsonParseException | IllegalStateException e) {
            return null;
        }
    }
}
