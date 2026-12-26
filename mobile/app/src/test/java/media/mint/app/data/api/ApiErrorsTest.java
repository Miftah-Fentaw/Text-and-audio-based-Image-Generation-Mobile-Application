package media.mint.app.data.api;

import media.mint.app.R;

import org.junit.Test;

import java.io.IOException;
import java.net.ConnectException;
import java.net.SocketTimeoutException;

import static org.junit.Assert.assertEquals;

/** Which sentence the user gets when a request fails. */
public class ApiErrorsTest {

    @Test
    public void saysWhatIsWrongWithTheConnection() {
        IOException refused = new ConnectException();
        assertEquals(R.string.error_offline, ApiErrors.messageFor(refused, true, false));
        assertEquals(R.string.error_no_internet, ApiErrors.messageFor(refused, false, true));
        assertEquals(R.string.error_no_connection, ApiErrors.messageFor(refused, false, false));
        assertEquals(R.string.error_timeout, ApiErrors.messageFor(new SocketTimeoutException(), false, false));
        assertEquals(R.string.error_bad_answer, ApiErrors.messageFor(new IllegalStateException(), true, false));
    }

    @Test
    public void tellsAnEndedSessionFromOneThatCannotBeChecked() {
        assertEquals(R.string.error_session, ApiErrors.messageFor(SessionException.ended(), true, false));
        SessionException unavailable = SessionException.unavailable(null);
        assertEquals(R.string.error_offline, ApiErrors.messageFor(unavailable, true, false));
        assertEquals(R.string.error_session_check, ApiErrors.messageFor(unavailable, false, false));
    }
}
