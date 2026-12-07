package sk.annotation.library.jam.example.ex31;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public final class StatusLabels {
    private static final Map<String, String> DE = new HashMap<>();

    static {
        DE.put("NEW", "Neu");
        DE.put("SHIPPED", "Versandt");
    }

    private StatusLabels() {
    }

    // Unknown language or status falls back to the status code
    public static String translate(String status, Locale locale) {
        if (status == null) return null;
        if (locale != null && "de".equals(locale.getLanguage())) return DE.getOrDefault(status, status);
        return status;
    }
}
