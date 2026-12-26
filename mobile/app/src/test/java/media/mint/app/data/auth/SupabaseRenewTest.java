package media.mint.app.data.auth;

import media.mint.app.data.local.MemoryPreferences;
import media.mint.app.data.local.TokenStore;
import media.mint.app.data.model.SupabaseDtos;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;

import okhttp3.mockwebserver.Dispatcher;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.RecordedRequest;
import okhttp3.mockwebserver.SocketPolicy;
import retrofit2.Retrofit;
import retrofit2.converter.gson.GsonConverterFactory;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

/** When renewing a session ends it, and when it must not. */
public class SupabaseRenewTest {

    private static final String SESSION =
            "{\"access_token\":\"new\",\"refresh_token\":\"r2\",\"expires_in\":3600,\"expires_at\":1}";

    private final MockWebServer server = new MockWebServer();
    private final TokenStore tokens = new TokenStore(new MemoryPreferences());
    private SupabaseService supabase;

    @Before
    public void setUp() throws IOException {
        server.start();
        supabase = new Retrofit.Builder().baseUrl(server.url("/"))
                .addConverterFactory(GsonConverterFactory.create()).build().create(SupabaseService.class);
        tokens.save("old", "r1", System.currentTimeMillis() - 1, null);
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    private Renewal.Outcome renew() {
        return SupabaseClient.renew(tokens, "old", supabase).outcome;
    }

    /** OkHttp asks again by itself after some codes, such as 408. */
    private void alwaysAnswer(int code) {
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                return new MockResponse().setResponseCode(code);
            }
        });
    }

    @Test
    public void keepsTheNewSessionAndCountsItsTimeFromNow() {
        server.enqueue(new MockResponse().setBody(SESSION));
        assertEquals(Renewal.Outcome.RENEWED, renew());
        assertEquals("new", tokens.getToken());
        assertEquals("r2", tokens.getRefreshToken());
        // expires_at is long past here, as with a phone whose clock is ahead
        assertTrue(!tokens.expiresSoon());
    }

    @Test
    public void onlyAClearRefusalEndsTheSession() {
        for (int code : new int[]{401, 404, 408, 429, 500, 503}) {
            alwaysAnswer(code);
            assertEquals("HTTP " + code, Renewal.Outcome.UNAVAILABLE, renew());
            assertEquals("old", tokens.getToken());
        }
        alwaysAnswer(400);
        assertEquals(Renewal.Outcome.REFUSED, renew());
        assertNull(tokens.getToken());
    }

    @Test
    public void aDropOrASignInPageKeepsTheSession() {
        server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST));
        assertEquals(Renewal.Outcome.UNAVAILABLE, renew());
        server.enqueue(new MockResponse().setBody("<html>Welcome to our Wi-Fi</html>"));
        assertEquals(Renewal.Outcome.UNAVAILABLE, renew());
        assertEquals("r1", tokens.getRefreshToken());
    }

    @Test
    public void signingOutMeanwhileStaysSignedOut() {
        server.setDispatcher(new Dispatcher() {
            @Override
            public MockResponse dispatch(RecordedRequest request) {
                tokens.clear();
                return new MockResponse().setBody(SESSION);
            }
        });
        assertEquals(Renewal.Outcome.REPLACED, renew());
        assertNull(tokens.getToken());
    }

    @Test
    public void aTokenAnotherRequestGotIsShared() {
        tokens.save("newer", "r2", System.currentTimeMillis() + 3_600_000, null);
        Renewal renewal = SupabaseClient.renew(tokens, "old", supabase);
        assertEquals("newer", renewal.token);
        assertEquals(0, server.getRequestCount());
    }

    @Test
    public void usesTheAbsoluteTimeOnlyWithoutADuration() {
        SupabaseDtos.Session session = new SupabaseDtos.Session();
        session.expiresAt = 2_000_000_000L;
        assertEquals(2_000_000_000_000L, SupabaseClient.expiryOf(session));
    }
}
