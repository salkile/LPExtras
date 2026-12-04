package dev.lpextras.util;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Conversão de durações no estilo "1d12h30m" / "2w" / "45s". */
public final class Durations {

    private static final Pattern PART = Pattern.compile("(\\d+)\\s*(mo|w|d|h|m|s)", Pattern.CASE_INSENSITIVE);

    private Durations() {}

    /**
     * @return a duração, ou null se o texto estiver vazio / "perm" / "permanente".
     * @throws IllegalArgumentException se o formato for inválido.
     */
    public static Duration parse(String raw) {
        if (raw == null) return null;
        String s = raw.trim().toLowerCase(Locale.ROOT);
        if (s.isEmpty() || s.equals("perm") || s.equals("permanente") || s.equals("0") || s.equals("-")) return null;
        Matcher m = PART.matcher(s);
        long seconds = 0;
        int consumed = 0;
        while (m.find()) {
            long v = Long.parseLong(m.group(1));
            switch (m.group(2).toLowerCase(Locale.ROOT)) {
                case "mo" -> seconds += v * 30L * 86400L;
                case "w" -> seconds += v * 7L * 86400L;
                case "d" -> seconds += v * 86400L;
                case "h" -> seconds += v * 3600L;
                case "m" -> seconds += v * 60L;
                case "s" -> seconds += v;
                default -> { }
            }
            consumed += m.group().replace(" ", "").length();
        }
        if (seconds <= 0 || consumed != s.replace(" ", "").length()) {
            throw new IllegalArgumentException("Duração inválida: " + raw + " (use ex.: 30m, 12h, 7d, 1w2d)");
        }
        return Duration.ofSeconds(seconds);
    }

    public static String format(Duration d) {
        if (d == null) return "permanente";
        long s = Math.max(0, d.getSeconds());
        long days = s / 86400; s %= 86400;
        long h = s / 3600; s %= 3600;
        long m = s / 60; s %= 60;
        StringBuilder sb = new StringBuilder();
        if (days > 0) sb.append(days).append("d ");
        if (h > 0) sb.append(h).append("h ");
        if (m > 0) sb.append(m).append("m ");
        if (sb.length() == 0 || (days == 0 && h == 0 && s > 0)) sb.append(s).append("s");
        return sb.toString().trim();
    }

    public static String until(Instant expiry) {
        if (expiry == null) return "permanente";
        return format(Duration.between(Instant.now(), expiry));
    }
}
