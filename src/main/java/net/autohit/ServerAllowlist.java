package net.autohit;

import java.util.Locale;

/**
 * Decides whether the server the player is connected to is one the player allowed.
 * Everything is compared lower-case and without the default port, so
 * "Play.Example.com", "play.example.com" and "play.example.com:25565" are the same server.
 * An entry that starts with "*." matches every subdomain, e.g. "*.example.com".
 */
public final class ServerAllowlist {
    private ServerAllowlist() {}

    public static String normalize(String address) {
        if (address == null) {
            return "";
        }
        String s = address.trim().toLowerCase(Locale.ROOT);
        if (s.startsWith("minecraft://")) {
            s = s.substring("minecraft://".length());
        }
        while (s.endsWith("/")) {
            s = s.substring(0, s.length() - 1);
        }
        if (s.endsWith(":25565")) {
            s = s.substring(0, s.length() - ":25565".length());
        }
        return s;
    }

    public static boolean matches(String entry, String serverAddress) {
        String e = normalize(entry);
        String a = normalize(serverAddress);
        if (e.isEmpty() || a.isEmpty()) {
            return false;
        }
        if (e.equals(a)) {
            return true;
        }
        if (e.startsWith("*.")) {
            String suffix = e.substring(1);
            return a.endsWith(suffix) && a.length() > suffix.length();
        }
        return false;
    }

    public static boolean isAllowed(AutoHitConfig config, String serverAddress) {
        if (serverAddress == null) {
            return false;
        }
        for (String entry : config.allowedServers) {
            if (matches(entry, serverAddress)) {
                return true;
            }
        }
        return false;
    }
}
