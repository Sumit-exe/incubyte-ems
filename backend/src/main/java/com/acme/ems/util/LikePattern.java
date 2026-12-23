package com.acme.ems.util;

public final class LikePattern {

    /** A LIKE pattern that finds the term anywhere. In the term, % and _ match only themselves. */
    public static String containing(String term) {
        String escaped = term.strip().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
        return "%" + escaped + "%";
    }

    private LikePattern() {
    }
}
