package com.vinixy.vista.core;

import java.util.regex.Pattern;

/** A version of the mod on its page: which file to fetch, and the checksum that this file must have. */
public record Update(String version, String file, String address, long bytes, String sha256) {
    /** Files from anywhere else are never fetched. */
    public static final String PAGE = "https://github.com/vinixy0132/Halation/releases/download/";
    public static final String LATEST = "https://api.github.com/repos/vinixy0132/Halation/releases/latest";
    private static final long MOST = 200L << 20;
    private static final Pattern VERSION = Pattern.compile("\\d{1,4}(\\.\\d{1,4}){1,3}");
    private static final Pattern DIGEST = Pattern.compile("sha256:[0-9a-f]{64}");

    /** What the file for one version of the game is called. */
    public static String file(String game, String version) {
        return "halation-mc" + game + "-" + version + ".jar";
    }

    /** The version that a tag such as v0.7.0 stands for, or null if it is not one. */
    public static String version(String tag) {
        String version = tag != null && tag.startsWith("v") ? tag.substring(1) : "";
        return VERSION.matcher(version).matches() ? version : null;
    }

    /** Anything that does not look like it should is left alone and gives null. */
    public static Update of(String version, String file, String address, long bytes, String digest, String page) {
        boolean fine = version != null && VERSION.matcher(version).matches() && address != null && address.startsWith(page)
                && !address.contains("..") && address.endsWith("/" + file) && bytes > 0 && bytes <= MOST && digest != null
                && DIGEST.matcher(digest).matches();
        return fine ? new Update(version, file, address, bytes, digest.substring(7)) : null;
    }

    public boolean newerThan(String installed) {
        if (!VERSION.matcher(installed).matches()) {
            return false;
        }
        String[] a = version.split("\\.");
        String[] b = installed.split("\\.");
        for (int i = 0; i < Math.max(a.length, b.length); i++) {
            int more = Integer.compare(i < a.length ? Integer.parseInt(a[i]) : 0, i < b.length ? Integer.parseInt(b[i]) : 0);
            if (more != 0) {
                return more > 0;
            }
        }
        return false;
    }
}
