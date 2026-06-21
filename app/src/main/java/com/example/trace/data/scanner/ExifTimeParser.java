package com.example.trace.data.scanner;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Locale;

final class ExifTimeParser {

    private ExifTimeParser() {
    }

    static long parse(String raw) {
        if (raw == null || raw.isEmpty()) {
            return 0;
        }
        String time = raw.trim();
        String[] patterns = {
                "yyyy:MM:dd HH:mm:ss",
                "yyyy:MM:dd",
                "yyyy-MM-dd HH:mm:ss"
        };
        for (String pattern : patterns) {
            try {
                return new SimpleDateFormat(pattern, Locale.US).parse(time).getTime();
            } catch (ParseException ignored) {
            }
        }
        return 0;
    }
}
