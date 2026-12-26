package media.mint.app.data.api;

import media.mint.app.data.auth.Renewal;
import media.mint.app.data.local.MemoryPreferences;
import media.mint.app.data.local.TokenStore;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;
import static org.junit.Assert.fail;

/** What requests do with the session, against a server on this computer. */
public class SessionGuardTest {

    private static final long HOUR = 3_600_000;

    private final MockWebServer server = new MockWebServer();
    private final TokenStore tokens = new TokenStore(new MemoryPreferences());
    private Renewal next;
    private int renewals;
    private int ended;

    @Before
    public void setUp() throws IOException {
        server.start();
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    private int get() throws IOException {
        return get("/api/me");
    }

    private int get(String path) throws IOException {
        SessionGuard guard = new SessionGuard(tokens, stale -> {
            renewals++;
            if (next.outcome == Renewal.Outcome.RENEWED) {
                tokens.save(next.token, "r2", System.currentTimeMillis() + HOUR, null);
            }
            return next;
        }, () -> ended++);
        OkHttpClient client = new OkHttpClient.Builder().addInterceptor(guard).authenticator(guard).build();
        try (Response response = client.newCall(new Request.Builder().url(server.url(path)).build()).execute()) {
            return response.code();
        }
    }

    private void signedIn(long expiresIn) {
        tokens.save("old", "r1", System.currentTimeMillis() + expiresIn, null);
    }

    private String sent() throws InterruptedException {
        return server.takeRequest(1, TimeUnit.SECONDS).getHeader("Authorization");
    }

    @Test
    public void sendsAGoodTokenAsItIs() throws Exception {
        signedIn(HOUR);
        server.enqueue(new MockResponse());
        assertEquals(200, get());
        assertEquals("Bearer old", sent());
        assertEquals(0, renewals);
    }

    @Test
    public void whatEveryoneMayReadDoesNotDependOnTheSession() throws Exception {
        signedIn(-1000);
        next = Renewal.refused();
        server.enqueue(new MockResponse());
        assertEquals(200, get("/api/content"));
        assertNull(sent());
        assertEquals(0, renewals);
    }

    @Test
    public void renewsBeforeTheTokenRunsOut() throws Exception {
        signedIn(10_000);
        next = Renewal.renewed("new");
        server.enqueue(new MockResponse());
        assertEquals(200, get());
        assertEquals("Bearer new", sent());
    }

    @Test
    public void usesWhatIsLeftOfTheTokenWhenItCannotBeRenewed() throws Exception {
        signedIn(10_000);
        next = Renewal.unavailable(null);
        server.enqueue(new MockResponse());
        assertEquals(200, get());
        assertEquals("Bearer old", sent());
    }

    @Test
    public void repeatsARefusedRequestWithANewToken() throws Exception {
        signedIn(HOUR);
        next = Renewal.renewed("new");
        server.enqueue(new MockResponse().setResponseCode(401));
        server.enqueue(new MockResponse());
        assertEquals(200, get());
        assertEquals("Bearer old", sent());
        assertEquals("Bearer new", sent());
        assertEquals(0, ended);
    }

    @Test
    public void staysSignedInWhenTheSessionCannotBeRenewedNow() throws Exception {
        next = Renewal.unavailable(new IOException("no route"));
        for (long expiresIn : new long[]{-1000, HOUR}) {
            signedIn(expiresIn);
            server.enqueue(new MockResponse().setResponseCode(401));
            try {
                get();
                fail("The request can't go through");
            } catch (SessionException e) {
                assertFalse(e.isEnded());
            }
        }
        assertEquals("old", tokens.getToken());
        assertEquals(0, ended);
        // The token that had run out wasn't sent
        assertEquals(1, server.getRequestCount());
    }

    @Test
    public void endsTheSessionWhenItIsRefused() throws Exception {
        signedIn(HOUR);
        next = Renewal.refused();
        server.enqueue(new MockResponse().setResponseCode(401));
        try {
            get();
            fail("The request can't go through");
        } catch (SessionException e) {
            assertTrue(e.isEnded());
        }
        assertEquals(1, ended);
    }

    @Test
    public void endsTheSessionWhenAFreshTokenIsRefusedToo() throws Exception {
        signedIn(HOUR);
        next = Renewal.renewed("new");
        server.enqueue(new MockResponse().setResponseCode(401));
        server.enqueue(new MockResponse().setResponseCode(401));
        assertEquals(401, get());
        assertEquals(1, renewals);
        assertEquals(1, ended);
        assertNull(tokens.getToken());
    }

    @Test
    public void saysNothingAfterSigningOut() throws Exception {
        signedIn(HOUR);
        next = Renewal.replaced();
        server.enqueue(new MockResponse().setResponseCode(401));
        try {
            get();
            fail("The request can't go through");
        } catch (SessionException e) {
            assertTrue(e.isEnded());
        }
        assertEquals(0, ended);
    }
}
