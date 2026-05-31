package com.nengue.agent.gui;

import com.nengue.agent.NengueAgent;

import com.nengue.agent.game.MinecraftHook;

import java.net.URL;
import java.net.URLClassLoader;

public final class GameMenu {

    private GameMenu() {
    }

    public static void open(final MinecraftHook hook) {
        hook.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                openOnMain(hook);
            }
        });
    }

    public static void toggle(final MinecraftHook hook) {
        hook.runOnMainThread(new Runnable() {
            @Override
            public void run() {
                toggleOnMain(hook);
            }
        });
    }

    private static void openOnMain(MinecraftHook hook) {
        try {
            Object current = hook.getCurrentScreen();
            if (current != null && isOurMenu(current)) {
                return;
            }
            hook.displayGuiScreen(createMenu(hook));
        } catch (Throwable t) {
            System.out.println("[NENGUE CLIENT] menu open: " + t);
            t.printStackTrace(System.out);
        }
    }

    private static void toggleOnMain(MinecraftHook hook) {
        try {
            Object current = hook.getCurrentScreen();
            if (current != null && isOurMenu(current)) {
                hook.displayGuiScreen(null);
                return;
            }
            hook.displayGuiScreen(createMenu(hook));
        } catch (Throwable t) {
            System.out.println("[NENGUE CLIENT] menu toggle: " + t);
            t.printStackTrace(System.out);
        }
    }

    public static boolean isOurMenu(Object screen) {
        return screen != null && screen.getClass().getName().contains("InGameMenu");
    }

    private static Object createMenu(MinecraftHook hook) throws Exception {
        ClassLoader gameLoader = hook.getGameLoader();
        if (gameLoader == null) {
            throw new IllegalStateException("game classloader null");
        }
        URL url = NengueAgent.class.getProtectionDomain().getCodeSource().getLocation();
        URLClassLoader loader = new URLClassLoader(new URL[]{url}, gameLoader) {
            @Override
            protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
                if (name.startsWith("com.nengue.agent.")) {
                    synchronized (getClassLoadingLock(name)) {
                        Class<?> c = findLoadedClass(name);
                        if (c == null) {
                            c = findClass(name);
                        }
                        if (resolve) {
                            resolveClass(c);
                        }
                        return c;
                    }
                }
                return super.loadClass(name, resolve);
            }
        };
        Class<?> c = loader.loadClass("com.nengue.agent.gui.InGameMenu");
        return c.newInstance();
    }
}
