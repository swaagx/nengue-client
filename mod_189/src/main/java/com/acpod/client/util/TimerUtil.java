package com.acpod.client.util;

public final class TimerUtil {

    private long last = System.currentTimeMillis();

    public void reset() {
        last = System.currentTimeMillis();
    }

    public boolean passed(long ms) {
        return System.currentTimeMillis() - last >= ms;
    }

    public long getElapsed() {
        return System.currentTimeMillis() - last;
    }
}
