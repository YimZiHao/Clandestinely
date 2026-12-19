package com.example.clandestinely.auth;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import org.json.JSONArray;
import org.json.JSONObject;
import org.junit.Test;

import java.io.FileInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import java.security.MessageDigest;
import java.security.cert.Certificate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Guards Google sign-in for every teammate's debug build.
 *
 * Google sign-in only works when the SHA-1 of the key that signed the app is registered in
 * Firebase. Since PR "fix google sign in for everyone", debug builds are signed with the shared
 * app/debug.keystore, and its SHA-1 is registered. This test fails if either side changes:
 * - someone replaces or deletes app/debug.keystore, or
 * - someone downloads a new google-services.json after the SHA-1 was removed in the console.
 *
 * If it fails: add the SHA-1 it prints in Firebase → Project settings → Your apps → Android →
 * Add fingerprint, download google-services.json again and replace app/google-services.json.
 * (Unit tests run in the app module folder, so the paths are relative to app/.)
 */
public class GoogleSignInSetupTest {

    private static final String KEYSTORE = "debug.keystore";
    private static final String GOOGLE_SERVICES = "google-services.json";
    private static final String PACKAGE = "com.example.clandestinely";

    @Test
    public void sharedDebugKeyIsRegisteredInFirebase() throws Exception {
        String sha1 = debugKeySha1();
        List<String> registered = registeredSha1s();
        assertTrue("The shared debug key's SHA-1 " + sha1 + " is not in google-services.json (registered: "
                        + registered + "). Google sign-in will fail. See this test's comment for the fix.",
                registered.contains(sha1));
    }

    @Test
    public void webClientIdIsPresent() throws Exception {
        // Credential Manager's Google sign-in needs the web client (client_type 3).
        boolean found = false;
        JSONArray clients = oauthClients();
        for (int i = 0; i < clients.length(); i++) {   // index loop: Android's JSONArray isn't Iterable
            if (clients.getJSONObject(i).optInt("client_type") == 3) found = true;
        }
        assertTrue("google-services.json has no web OAuth client (client_type 3)", found);
    }

    private static String debugKeySha1() throws Exception {
        KeyStore store = null;
        for (String type : new String[] {"PKCS12", "JKS"}) {
            try (InputStream in = new FileInputStream(KEYSTORE)) {
                KeyStore ks = KeyStore.getInstance(type);
                ks.load(in, "android".toCharArray());   // standard debug keystore password
                store = ks;
                break;
            } catch (Exception ignored) {
                // try the other format
            }
        }
        assertNotNull("Could not open app/" + KEYSTORE + " (missing, or not the standard debug password)", store);
        Certificate cert = store.getCertificate("androiddebugkey");
        assertNotNull("app/" + KEYSTORE + " has no 'androiddebugkey' entry", cert);
        byte[] digest = MessageDigest.getInstance("SHA-1").digest(cert.getEncoded());
        StringBuilder hex = new StringBuilder();
        for (byte b : digest) hex.append(String.format(Locale.ROOT, "%02x", b));
        return hex.toString();
    }

    private static List<String> registeredSha1s() throws Exception {
        List<String> hashes = new ArrayList<>();
        JSONArray clients = oauthClients();
        for (int i = 0; i < clients.length(); i++) {
            JSONObject android = clients.getJSONObject(i).optJSONObject("android_info");
            if (android != null) hashes.add(android.optString("certificate_hash").toLowerCase(Locale.ROOT));
        }
        return hashes;
    }

    private static JSONArray oauthClients() throws Exception {
        String json;
        try (InputStream in = new FileInputStream(GOOGLE_SERVICES)) {
            json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
        JSONArray clients = new JSONObject(json).getJSONArray("client");
        for (int i = 0; i < clients.length(); i++) {
            JSONObject c = clients.getJSONObject(i);
            String pkg = c.getJSONObject("client_info").getJSONObject("android_client_info").getString("package_name");
            if (PACKAGE.equals(pkg)) return c.getJSONArray("oauth_client");
        }
        throw new AssertionError("google-services.json has no Android app " + PACKAGE);
    }
}