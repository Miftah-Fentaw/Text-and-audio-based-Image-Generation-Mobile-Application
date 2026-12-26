package media.mint.app.data.api;

import org.junit.After;
import org.junit.Before;
import org.junit.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.TimeUnit;

import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.mockwebserver.MockResponse;
import okhttp3.mockwebserver.MockWebServer;
import okhttp3.mockwebserver.SocketPolicy;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

/** Which requests are tried again, and how often. */
public class RetryInterceptorTest {

    private final MockWebServer server = new MockWebServer();
    private final List<Long> waits = new ArrayList<>();
    private boolean offline;

    @Before
    public void setUp() throws IOException {
        server.start();
    }

    @After
    public void tearDown() throws IOException {
        server.shutdown();
    }

    private int send(String method) throws IOException {
        OkHttpClient client = new OkHttpClient.Builder()
                .retryOnConnectionFailure(false)
                .readTimeout(200, TimeUnit.MILLISECONDS)
                .addInterceptor(new RetryInterceptor(() -> offline, waits::add))
                .build();
        RequestBody body = "GET".equals(method) ? null : RequestBody.create(new byte[0], null);
        // Not "localhost", which may also mean an IPv6 address that the test server doesn't listen on
        Request request = new Request.Builder().url(server.url("/").newBuilder().host("127.0.0.1").build())
                .method(method, body).build();
        try (Response response = client.newCall(request).execute()) {
            return response.code();
        }
    }

    private void failsWith(String method, int requests) {
        try {
            send(method);
            fail("Nothing answered");
        } catch (IOException expected) {
            assertEquals(requests, server.getRequestCount());
        }
    }

    private static MockResponse drop() {
        return new MockResponse().setSocketPolicy(SocketPolicy.DISCONNECT_AFTER_REQUEST);
    }

    @Test
    public void readingGetsThroughAShortDrop() throws IOException {
        server.enqueue(drop());
        server.enqueue(new MockResponse().setResponseCode(503));
        server.enqueue(new MockResponse());
        assertEquals(200, send("GET"));
        assertEquals(Arrays.asList(500L, 1500L), waits);
    }

    @Test
    public void givesUpAfterTwoMoreTries() throws IOException {
        for (int i = 0; i < 3; i++) {
            server.enqueue(new MockResponse().setResponseCode(503));
        }
        assertEquals(503, send("GET"));
        assertEquals(3, server.getRequestCount());
    }

    @Test
    public void changesAreNeverSentTwice() {
        server.enqueue(drop());
        failsWith("POST", 1);
    }

    @Test
    public void doesNotTryWithoutANetwork() {
        offline = true;
        server.enqueue(drop());
        failsWith("GET", 1);
    }

    @Test
    public void aTimeoutIsTriedOnceMore() {
        for (int i = 0; i < 3; i++) {
            server.enqueue(new MockResponse().setSocketPolicy(SocketPolicy.NO_RESPONSE));
        }
        failsWith("GET", 2);
    }

    @Test
    public void otherAnswersAreFinal() throws IOException {
        server.enqueue(new MockResponse().setResponseCode(500));
        assertEquals(500, send("GET"));
        assertEquals(1, server.getRequestCount());
    }
}
