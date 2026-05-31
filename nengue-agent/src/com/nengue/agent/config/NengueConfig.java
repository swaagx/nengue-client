package com.nengue.agent.config;

import java.io.*;
import java.util.Properties;

public final class NengueConfig {

    public static boolean reachEnabled = true;
    public static double reach = 6.0;

    public static boolean velocityEnabled = true;
    public static double velocityHorizontal = 0.0;
    public static double velocityVertical = 0.0;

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

    private static File newestFile() {
        initFiles();
        if (backupFile.exists() && primaryFile.exists()) {
            return backupFile.lastModified() >= primaryFile.lastModified() ? backupFile : primaryFile;
        }
        if (backupFile.exists()) {
            return backupFile;
        }
        return primaryFile;
    }

    public static void reloadIfModified() {
        initFiles();
        File f = newestFile();
        if (!f.exists()) {
            save();
            return;
        }
        long mod = f.lastModified();
        if (mod == lastModified) {
            return;
        }
        lastModified = mod;
        loadInternal(f);
    }

    public static void load() {
        initFiles();
        File f = newestFile();
        if (!f.exists()) {
            save();
            return;
        }
        lastModified = f.lastModified();
        loadInternal(f);
    }

    private static void loadInternal(File f) {
        Properties p = new Properties();
        FileInputStream in = null;
        try {
            in = new FileInputStream(f);
            p.load(in);
            reachEnabled = bool(p, "reach.enabled", reachEnabled);
            reach = dbl(p, "reach.value", reach);
            velocityEnabled = bool(p, "velocity.enabled", velocityEnabled);
            velocityHorizontal = dbl(p, "velocity.horizontal", velocityHorizontal);
            velocityVertical = dbl(p, "velocity.vertical", velocityVertical);
            speedEnabled = bool(p, "speed.enabled", speedEnabled);
            speedMult = dbl(p, "speed.mult", speedMult);
            flyEnabled = bool(p, "fly.enabled", flyEnabled);
            flySpeed = dbl(p, "fly.speed", flySpeed);
            autoClickEnabled = bool(p, "autoclick.enabled", autoClickEnabled);
            autoClickMin = (int) dbl(p, "autoclick.min", autoClickMin);
            autoClickMax = (int) dbl(p, "autoclick.max", autoClickMax);
            clamp();
        } catch (IOException ignored) {
        } finally {
            close(in);
        }
    }

    public static void save() {
        initFiles();
        writeFile(primaryFile);
        writeFile(backupFile);
        lastModified = Math.max(primaryFile.lastModified(), backupFile.lastModified());
    }

    private static void writeFile(File f) {
        Properties p = new Properties();
        p.setProperty("reach.enabled", String.valueOf(reachEnabled));
        p.setProperty("reach.value", String.valueOf(reach));
        p.setProperty("velocity.enabled", String.valueOf(velocityEnabled));
        p.setProperty("velocity.horizontal", String.valueOf(velocityHorizontal));
        p.setProperty("velocity.vertical", String.valueOf(velocityVertical));
        p.setProperty("speed.enabled", String.valueOf(speedEnabled));
        p.setProperty("speed.mult", String.valueOf(speedMult));
        p.setProperty("fly.enabled", String.valueOf(flyEnabled));
        p.setProperty("fly.speed", String.valueOf(flySpeed));
        p.setProperty("autoclick.enabled", String.valueOf(autoClickEnabled));
        p.setProperty("autoclick.min", String.valueOf(autoClickMin));
        p.setProperty("autoclick.max", String.valueOf(autoClickMax));
        FileOutputStream out = null;
        try {
            out = new FileOutputStream(f);
            p.store(out, "NENGUE CLIENT");
        } catch (IOException ignored) {
        } finally {
            close(out);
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

    private static boolean bool(Properties p, String k, boolean def) {
        return "true".equalsIgnoreCase(p.getProperty(k, String.valueOf(def)));
    }

    private static double dbl(Properties p, String k, double def) {
        try {
            return Double.parseDouble(p.getProperty(k, String.valueOf(def)));
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static void close(Closeable c) {
        if (c != null) {
            try {
                c.close();
            } catch (IOException ignored) {
            }
        }
    }
}
