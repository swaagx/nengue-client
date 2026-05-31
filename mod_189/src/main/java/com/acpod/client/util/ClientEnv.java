package com.acpod.client.util;

public final class ClientEnv {

    private static Boolean lunar;

    private ClientEnv() {
    }

    public static boolean isLunarClient() {
        if (lunar == null) {
            lunar = detectLunar();
        }
        return lunar.booleanValue();
    }

    public static String clientLabel() {
        return isLunarClient() ? "Lunar Forge 1.8.9" : "Forge 1.8.9";
    }

    private static boolean detectLunar() {
        String cp = System.getProperty("java.class.path", "").toLowerCase();
        if (cp.contains("lunar.jar") || cp.contains("genesis-") || cp.contains("ichor")) {
            return true;
        }
        try {
            Class.forName("com.moonsworth.lunar.genesis.Genesis");
            return true;
        } catch (ClassNotFoundException ignored) {
        }
        try {
            Class.forName("com.moonsworth.lunar.LunarClient");
            return true;
        } catch (ClassNotFoundException ignored) {
        }
        return false;
    }
}
