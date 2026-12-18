package com.project.imagegeneration.data.api;

import android.content.Context;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;

import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.project.imagegeneration.R;

import java.io.IOException;
import java.net.SocketTimeoutException;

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
        if (t instanceof SocketTimeoutException) {
            return text(R.string.error_timeout);
        }
        if (t instanceof IOException) {
            return text(R.string.error_no_connection);
        }
        return text(R.string.error_bad_answer);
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
