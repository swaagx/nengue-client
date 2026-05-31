package com.nengue.agent.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;

public final class AgentMarker {

    private AgentMarker() {
    }

    public static void markLoaded() {
        writeMark("ok");
    }

    public static void markError(Throwable t) {
        writeMark("error:" + (t != null ? t.toString() : "?"));
    }

    private static void writeMark(String status) {
        long time = System.currentTimeMillis();
        writeOne(new File(System.getProperty("java.io.tmpdir"), "NengueClient"), time, status);
        String home = System.getProperty("user.home");
        if (home != null) {
            writeOne(new File(home, ".minecraft"), time, status);
        }
        String appData = System.getenv("APPDATA");
        if (appData != null) {
            writeOne(new File(appData, ".minecraft"), time, status);
        }
    }

    private static void writeOne(File dir, long time, String status) {
        try {
            dir.mkdirs();
            File f = new File(dir, "injected.mark");
            PrintWriter w = new PrintWriter(new OutputStreamWriter(new FileOutputStream(f), StandardCharsets.UTF_8));
            w.println(time);
            w.println(status);
            w.println("tmpdir=" + System.getProperty("java.io.tmpdir"));
            w.println("home=" + System.getProperty("user.home"));
            w.flush();
            w.close();
        } catch (Throwable ignored) {
        }
    }
}
