package com.project.imagegeneration.data.api;

import org.junit.Test;

import java.util.Arrays;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

/** How debug builds find the computer that runs the server. */
public class DevServerTest {

    @Test
    public void readsTheAddressesOnceEachWithoutBlanks() {
        assertEquals(Arrays.asList("http://192.168.2.1:8000/", "http://10.0.2.2:8000/"),
                DevServer.parse("http://192.168.2.1:8000/, ,http://10.0.2.2:8000/,http://192.168.2.1:8000/"));
        assertTrue(DevServer.parse("").isEmpty());
    }

    @Test
    public void knowsTheServerByItsHealthCheck() {
        assertTrue(DevServer.isServer("{\"status\":\"online\",\"database\":\"connected\",\"models\":1}"));
        assertFalse(DevServer.isServer("{\"status\":\"offline\"}"));
        assertFalse(DevServer.isServer("<html>Router login</html>"));
        assertFalse(DevServer.isServer("[\"online\"]"));
        assertFalse(DevServer.isServer(null));
    }
}
