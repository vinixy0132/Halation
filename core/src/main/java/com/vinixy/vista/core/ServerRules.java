package com.vinixy.vista.core;

import java.util.List;
import java.util.Locale;

/** Servers whose rules forbid something this client can do. There it stays off, so that nobody is banned for it. */
public final class ServerRules {
    private static final List<String> NO_FREE_LOOK = List.of("hypixel.net", "hypixel.io", "playhive.com", "mccisland.net");

    private ServerRules() {
    }

    /** address is what was typed in the server list, or null when playing alone. */
    public static boolean allowsFreeLook(String address) {
        if (address == null) {
            return true;
        }
        String host = address.strip().toLowerCase(Locale.ROOT);
        int port = host.lastIndexOf(':');
        if (port >= 0) {
            host = host.substring(0, port);
        }
        while (host.endsWith(".")) {
            host = host.substring(0, host.length() - 1);
        }
        for (String name : NO_FREE_LOOK) {
            if (host.equals(name) || host.endsWith("." + name)) {
                return false;
            }
        }
        return true;
    }
}
