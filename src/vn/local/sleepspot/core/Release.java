package vn.local.sleepspot.core;

import java.security.*;

/** Reads what a GitHub release says about itself. */
public final class Release {
    private Release() {}

    /** Whether version a is higher than b, number by number: 2.10 is newer than 2.9. */
    public static boolean newer(String a, String b) {
        String[] x = a.split("\\."), y = b.split("\\.");
        for (int i = 0; i < Math.max(x.length, y.length); i++) {
            int d = part(x, i) - part(y, i);
            if (d != 0) return d > 0;
        }
        return false;
    }
    private static int part(String[] v, int i) {
        String s = i < v.length ? v[i].replaceAll("\\D.*", "") : "";
        return s.isEmpty() || s.length() > 8 ? 0 : Integer.parseInt(s);
    }

    /** The version in ".../releases/tag/v2.4", where GitHub sends whoever asks for the latest release; "" if there is none. */
    public static String tag(String address) {
        int i = address == null ? -1 : address.indexOf("/releases/tag/");
        return i < 0 ? "" : address.substring(i + 14).replaceFirst("^v", "").replaceFirst("[/?#].*", "");
    }

    /** Release notes hold Vietnamese, then a line with ---, then English, which every other language gets. Markdown marks are taken out. */
    public static String notes(String body, String language) {
        String[] s = body.replace("\r", "").split("\n---+\n");
        return s[!language.equals("vi") && s.length > 1 ? 1 : 0].replaceAll("(?m)^#+ *", "").replaceAll("(?m)^[-*] ", "• ").replaceAll("\\*\\*|`", "").trim();
    }

    /** GitHub's "sha256:…" digest against the bytes that arrived. Releases without a digest pass; the signing key is checked anyway. */
    public static boolean intact(String digest, byte[] file) {
        return !digest.startsWith("sha256:") || digest.equalsIgnoreCase("sha256:" + sha256(file));
    }
    static String sha256(byte[] b) {
        try {
            StringBuilder s = new StringBuilder();
            for (byte x : MessageDigest.getInstance("SHA-256").digest(b)) s.append(String.format("%02x", x));
            return s.toString();
        } catch (NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
}
