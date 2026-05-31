package com.nengue.agent.util;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.util.HashSet;
import java.util.Set;

public final class AgentLog {

    private static PrintWriter out;
    private static final Set<String> logged = new HashSet<String>();

    private AgentLog() {
    }

    public static void init(String msg) {
        try {
            File f = logFile();
            f.getParentFile().mkdirs();
            out = new PrintWriter(new FileOutputStream(f, true));
            out.println("[" + System.currentTimeMillis() + "] " + msg);
            out.flush();
        } catch (Throwable ignored) {
        }
    }

    public static void info(String msg) {
        try {
            if (out == null) {
                init("info");
            }
            if (out != null) {
                out.println("[" + System.currentTimeMillis() + "] " + msg);
                out.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void errorOnce(String key, Throwable t) {
        if (logged.contains(key)) {
            return;
        }
        logged.add(key);
        try {
            if (out == null) {
                init("error");
            }
            if (out != null) {
                out.println("[" + System.currentTimeMillis() + "] ERR " + key + ": " + t);
                t.printStackTrace(out);
                out.flush();
            }
        } catch (Throwable ignored) {
        }
    }

    public static void error(Throwable t) {
        errorOnce(t.getClass().getName(), t);
    }

    public static File logFile() {
        File temp = new File(System.getProperty("java.io.tmpdir"), "NengueClient");
        return new File(temp, "agent.log");
    }
}
