package media.mint.app.data.api;

import androidx.annotation.NonNull;

import java.io.IOException;
import java.io.InterruptedIOException;
import java.net.SocketTimeoutException;
import java.util.function.BooleanSupplier;

import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;

/**
 * Gets a request through a short drop. Only GET requests are repeated: they change nothing, while
 * sending anything else twice could make two images. Without a network there's no point in trying,
 * so it fails at once.
 */
final class RetryInterceptor implements Interceptor {

    private static final long[] WAITS_MS = {500, 1500};
    /** A timeout has taken long enough already */
    private static final int RETRIES_AFTER_TIMEOUT = 1;

    interface Sleeper {
        void sleep(long millis) throws InterruptedException;
    }

    private final BooleanSupplier offline;
    private final Sleeper sleeper;

    RetryInterceptor(BooleanSupplier offline, Sleeper sleeper) {
        this.offline = offline;
        this.sleeper = sleeper;
    }

    @NonNull
    @Override
    public Response intercept(@NonNull Chain chain) throws IOException {
        Request request = chain.request();
        if (!"GET".equals(request.method())) {
            return chain.proceed(request);
        }
        for (int retries = 0; ; retries++) {
            try {
                Response response = chain.proceed(request);
                if (!isPassing(response.code()) || retries == WAITS_MS.length || chain.call().isCanceled()) {
                    return response;
                }
                response.close();
            } catch (IOException e) {
                int allowed = e instanceof SocketTimeoutException ? RETRIES_AFTER_TIMEOUT : WAITS_MS.length;
                if (e instanceof SessionException || retries >= allowed || chain.call().isCanceled()
                        || offline.getAsBoolean()) {
                    throw e;
                }
            }
            try {
                sleeper.sleep(WAITS_MS[retries]);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new InterruptedIOException("Stopped while waiting to try again");
            }
        }
    }

    /** The server is restarting or briefly overloaded. */
    static boolean isPassing(int code) {
        return code == 502 || code == 503 || code == 504;
    }
}
