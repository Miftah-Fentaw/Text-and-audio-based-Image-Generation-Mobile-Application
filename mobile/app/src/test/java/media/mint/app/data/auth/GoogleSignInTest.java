package media.mint.app.data.auth;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GoogleSignInTest {

    @Test
    public void writesFingerprintsTheWayGoogleCloudShowsThem() {
        assertEquals("EA:E8:C0:05", GoogleSignIn.fingerprint(new byte[]{(byte) 0xEA, (byte) 0xE8, (byte) 0xC0, 0x05}));
        assertEquals("", GoogleSignIn.fingerprint(new byte[0]));
    }

    @Test
    public void recognizesTheGoogleCloudSetupError() {
        assertTrue(GoogleSignIn.isConsoleNotSetUp("[28444] Developer console is not set up correctly"));
        assertTrue(GoogleSignIn.isConsoleNotSetUp("Developer console is not set up correctly."));
        assertFalse(GoogleSignIn.isConsoleNotSetUp("During begin sign in, failure response from one tap: 16: Cancelled"));
        assertFalse(GoogleSignIn.isConsoleNotSetUp(null));
    }
}
