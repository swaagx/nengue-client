package com.nengue.agent.config;

import java.io.BufferedReader;
import java.io.Closeable;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.util.Properties;

public final class NengueConfig {

    public static boolean reachEnabled = true;
    public static double reach = 6.0;

    public static boolean velocityEnabled = true;
    public static double velocityHorizontal = 100.0;
    public static double velocityVertical = 100.0;

    public static boolean speedEnabled = false;
    public static double speedMult = 1.6;

    public static boolean flyEnabled = false;
    public static double flySpeed = 0.6;

    public static boolean autoClickEnabled = false;
    public static int autoClickMin = 10;
    public static int autoClickMax = 14;

    private static File primaryFile;
    private static File backupFile;
    private static long lastModified = -1L;

    private NengueConfig() {
    }

    public static void initFiles() {
        if (primaryFile != null) {
            return;
        }
        String appData = System.getenv("APPDATA");
        File dir = appData != null ? new File(appData, ".minecraft") : new File(".");
        if (!dir.exists()) {
            dir.mkdirs();
        }
        primaryFile = new File(dir, "nengueclient.cfg");
        backupFile = new File(new File(System.getProperty("java.io.tmpdir"), "NengueClient"), "live.cfg");
        File backupDir = backupFile.getParentFile();
        if (backupDir != null && !backupDir.exists()) {
            backupDir.mkdirs();
        }
    }

    /** Painel externo grava live.cfg — sempre prioriza esse arquivo. */
    private static File activeFile() {
        initFiles();
        if (backupFile.exists()) {
            return backupFile;
        }
        return primaryFile;
    }

    public static void reloadIfModified() {
        initFiles();
        long liveMod = backupFile.exists() ? backupFile.lastModified() : -1L;
        long priMod = primaryFile.exists() ? primaryFile.lastModified() : -1L;
        long newest = Math.max(liveMod, priMod);
        if (newest < 0L) {
            return;
        }
        if (newest == lastModified) {
            return;
        }
        lastModified = newest;
        if (backupFile.exists() && liveMod >= priMod) {
            loadPlain(backupFile);
        } else if (primaryFile.exists()) {
            loadPlain(primaryFile);
        }
    }

    public static void load() {
        initFiles();
        reloadIfModified();
        if (lastModified < 0L) {
            save();
        }
    }

    private static void loadPlain(File f) {
        BufferedReader br = null;
        try {
            br = new BufferedReader(new InputStreamReader(new FileInputStream(f), StandardCharsets.UTF_8));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String val = line.substring(eq + 1).trim();
                applyKey(key, val);
            }
            clamp();
        } catch (Throwable ignored) {
        } finally {
            close(br);
        }
    }

    private static void applyKey(String key, String val) {
        if ("reach.enabled".equals(key)) {
            reachEnabled = "true".equalsIgnoreCase(val);
        } else if ("reach.value".equals(key)) {
            reach = parseDouble(val, reach);
        } else if ("velocity.enabled".equals(key)) {
            velocityEnabled = "true".equalsIgnoreCase(val);
        } else if ("velocity.horizontal".equals(key)) {
            velocityHorizontal = parseDouble(val, velocityHorizontal);
        } else if ("velocity.vertical".equals(key)) {
            velocityVertical = parseDouble(val, velocityVertical);
        } else if ("speed.enabled".equals(key)) {
            speedEnabled = "true".equalsIgnoreCase(val);
        } else if ("speed.mult".equals(key)) {
            speedMult = parseDouble(val, speedMult);
        } else if ("fly.enabled".equals(key)) {
            flyEnabled = "true".equalsIgnoreCase(val);
        } else if ("fly.speed".equals(key)) {
            flySpeed = parseDouble(val, flySpeed);
        } else if ("autoclick.enabled".equals(key)) {
            autoClickEnabled = "true".equalsIgnoreCase(val);
        } else if ("autoclick.min".equals(key)) {
            autoClickMin = (int) parseDouble(val, autoClickMin);
        } else if ("autoclick.max".equals(key)) {
            autoClickMax = (int) parseDouble(val, autoClickMax);
        }
    }

    public static void save() {
        initFiles();
        writePlain(primaryFile);
        writePlain(backupFile);
        lastModified = Math.max(
                primaryFile.exists() ? primaryFile.lastModified() : 0L,
                backupFile.exists() ? backupFile.lastModified() : 0L);
    }

    private static void writePlain(File f) {
        PrintWriter w = null;
        try {
            w = new PrintWriter(f, "UTF-8");
            w.println("# NENGUE CLIENT");
            w.println("reach.enabled=" + reachEnabled);
            w.println("reach.value=" + reach);
            w.println("velocity.enabled=" + velocityEnabled);
            w.println("velocity.horizontal=" + velocityHorizontal);
            w.println("velocity.vertical=" + velocityVertical);
            w.println("speed.enabled=" + speedEnabled);
            w.println("speed.mult=" + speedMult);
            w.println("fly.enabled=" + flyEnabled);
            w.println("fly.speed=" + flySpeed);
            w.println("autoclick.enabled=" + autoClickEnabled);
            w.println("autoclick.min=" + autoClickMin);
            w.println("autoclick.max=" + autoClickMax);
        } catch (Throwable ignored) {
        } finally {
            if (w != null) {
                w.close();
            }
        }
    }

    private static double parseDouble(String s, double def) {
        try {
            return Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static void clamp() {
        reach = Math.max(3.0, Math.min(6.0, reach));
        velocityHorizontal = Math.max(0.0, Math.min(100.0, velocityHorizontal));
        velocityVertical = Math.max(0.0, Math.min(100.0, velocityVertical));
        speedMult = Math.max(1.0, Math.min(3.0, speedMult));
        flySpeed = Math.max(0.2, Math.min(2.0, flySpeed));
        autoClickMin = Math.max(1, Math.min(20, autoClickMin));
        autoClickMax = Math.max(autoClickMin, Math.min(25, autoClickMax));
    }

    private static void close(Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (Throwable ignored) {
            }
        }
    }
}
