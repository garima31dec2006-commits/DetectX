package in.guvi.fraud.util;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

import java.util.HashMap;
import java.util.Map;

/**
 * One-time flash message and form-input preservation across Post/Redirect/Get redirects.
 */
public final class Flash {
    private static final String FLASH_ATTR = "_flashMessages";

    private Flash() {}

    public static void success(HttpServletRequest req, String message) {
        put(req, "flashSuccess", message);
    }

    public static void error(HttpServletRequest req, String message) {
        put(req, "flashError", message);
    }

    public static void put(HttpServletRequest req, String key, Object value) {
        HttpSession session = req.getSession(true);
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) session.getAttribute(FLASH_ATTR);
        if (map == null) {
            map = new HashMap<>();
            session.setAttribute(FLASH_ATTR, map);
        }
        map.put(key, value);
    }

    /** Moves any flash attributes from the session onto the current request and clears them. */
    public static void consume(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return;
        }
        @SuppressWarnings("unchecked")
        Map<String, Object> map = (Map<String, Object>) session.getAttribute(FLASH_ATTR);
        if (map == null) {
            return;
        }
        for (Map.Entry<String, Object> entry : map.entrySet()) {
            req.setAttribute(entry.getKey(), entry.getValue());
        }
        session.removeAttribute(FLASH_ATTR);
    }
}
