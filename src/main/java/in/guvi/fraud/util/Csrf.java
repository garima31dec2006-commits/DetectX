package in.guvi.fraud.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Per-session synchronizer-token CSRF protection helper.
 */
public final class Csrf {
    public static final String SESSION_ATTR = "_csrfToken";
    public static final String PARAM_NAME = "_csrf";
    private static final SecureRandom RNG = new SecureRandom();

    private Csrf() {}

    /** Returns the session CSRF token, creating one if absent. */
    public static String token(HttpServletRequest req) {
        return token(req.getSession(true));
    }

    /** Returns the session CSRF token, creating one if absent. */
    public static String token(HttpSession session) {
        Object existing = session.getAttribute(SESSION_ATTR);
        if (existing instanceof String s && !s.isBlank()) {
            return s;
        }
        byte[] bytes = new byte[32];
        RNG.nextBytes(bytes);
        String created = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_ATTR, created);
        return created;
    }

    /** Constant-time check comparing submitted token to the session token. */
    public static boolean isValid(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(SESSION_ATTR);
        String submitted = req.getParameter(PARAM_NAME);
        if (!(expectedObj instanceof String expected) || expected.isBlank() || submitted == null || submitted.isBlank()) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                submitted.getBytes(StandardCharsets.UTF_8)
        );
    }
}
