package com.acpod.client.util;

import java.util.LinkedList;

public final class CpsTracker {

    private static final LinkedList<Long> LEFT_CLICKS = new LinkedList<Long>();
    private static final LinkedList<Long> RIGHT_CLICKS = new LinkedList<Long>();
    private static long windowMs = 1000L;

    private CpsTracker() {
    }

    public static void setWindowMs(long window) {
        windowMs = Math.max(250L, Math.min(3000L, window));
    }

    public static long getWindowMs() {
        return windowMs;
    }

    public static void recordLeftClick() {
        record(LEFT_CLICKS);
    }

    public static void recordRightClick() {
        record(RIGHT_CLICKS);
    }

    public static int getLeftCps() {
        return count(LEFT_CLICKS);
    }

    public static int getRightCps() {
        return count(RIGHT_CLICKS);
    }

    private static void record(LinkedList<Long> list) {
        long now = System.currentTimeMillis();
        synchronized (list) {
            list.add(now);
            trim(list, now);
        }
    }

    private static int count(LinkedList<Long> list) {
        long now = System.currentTimeMillis();
        synchronized (list) {
            trim(list, now);
            return list.size();
        }
    }

    private static void trim(LinkedList<Long> list, long now) {
        while (!list.isEmpty() && now - list.peek() > windowMs) {
            list.poll();
        }
    }
}
