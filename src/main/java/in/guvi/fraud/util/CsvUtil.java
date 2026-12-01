package in.guvi.fraud.util;

/**
 * RFC-4180 CSV escaping with spreadsheet formula-injection neutralization.
 */
public final class CsvUtil {
    private CsvUtil() {}

    public static String cell(Object value) {
        if (value == null) {
            return "\"\"";
        }
        String s = String.valueOf(value);
        if (!s.isEmpty()) {
            char first = s.charAt(0);
            if (first == '=' || first == '+' || first == '-' || first == '@' || first == '\t' || first == '\r') {
                s = "'" + s;
            }
        }
        String escaped = s.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
