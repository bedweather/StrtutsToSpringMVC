package com.converter.generator;

public final class NameUtil {

    private NameUtil() {
    }

    public static String capitalize(String s) {
        if (s == null || s.isEmpty()) {
            return s;
        }
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }

    /** Very small English pluralizer, sufficient for the sample "user" -> "users" resources. */
    public static String pluralize(String s) {
        if (s.endsWith("s") || s.endsWith("x") || s.endsWith("ch")) {
            return s + "es";
        }
        if (s.endsWith("y") && s.length() > 1 && "aeiou".indexOf(s.charAt(s.length() - 2)) < 0) {
            return s.substring(0, s.length() - 1) + "ies";
        }
        return s + "s";
    }
}
