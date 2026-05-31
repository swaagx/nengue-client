package com.nengue.agent.game;

import com.nengue.agent.config.NengueConfig;
import com.nengue.agent.hook.ReachHookInstaller;
import com.nengue.agent.game.ObfCombat;

import java.lang.instrument.Instrumentation;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;

public final class MinecraftHook {

    private final Instrumentation inst;

    private Class<?> minecraftClass;
    private Object minecraft;
    private Object player;
    private Object playerController;
    private ClassLoader gameLoader;

    private Object movementInput;

    private Field motionX;
    private Field motionY;
    private Field motionZ;
    private Field hurtTime;
    private Field onGround;
    private Field rotationYaw;
    private Field moveForward;
    private Field moveStrafe;

    private Method attackEntity;
    private Method clickMouseMethod;
    private Method swingItemMethod;
    private Field blockReachDistance;
    private Method scheduleTask;
    private Method displayGuiScreen;
    private Field currentScreen;
    private Method drawRectMethod;
    private Object fontRenderer;
    private Field fontRendererField;
    private Field capAllowFlying;
    private Field capIsFlying;
    private Object capabilities;
    private Field deltaMovement;
    private Object lastPlayerRef;
    private String motionMode = "none";
    private String lastBindError = "";
    private boolean motionValidated;
    private int motionIndex = -1;
    private String objectMouseOverName;
    private String mopClassName;
    private String reachMethodName = "none";
    private String clickMethodName = "none";

    public MinecraftHook(Instrumentation inst) {
        this.inst = inst;
    }

    public String getMinecraftClassName() {
        return minecraftClass != null ? minecraftClass.getName() : "none";
    }

    public String getPlayerClassName() {
        return player != null ? player.getClass().getName() : "none";
    }

    public String getMotionMode() {
        return motionMode;
    }

    public String getLastError() {
        return lastBindError;
    }

    public boolean isPlayerReady() {
        return player != null;
    }

    public boolean isMotionReady() {
        return player != null && motionValidated && motionX != null;
    }

    public boolean isMotionValidated() {
        return motionValidated;
    }

    public int getMotionIndex() {
        return motionIndex;
    }

    public boolean isReachBound() {
        return playerController != null
                && (!"none".equals(ReachHookInstaller.getHookedMethod())
                || blockReachDistance != null);
    }

    public String getBindDiagnostics() {
        String reach = blockReachDistance != null ? blockReachDistance.getName() : "none";
        String attack = attackEntity != null ? attackEntity.getName() : "none";
        String mot = motionX != null ? motionX.getName() + "," + motionY.getName() + "," + motionZ.getName() : "none";
        return "reach_f=" + reach + " reach_hook=" + ReachHookInstaller.getHookedMethod()
                + " atk=" + attack + " mot=" + mot + " mot_idx=" + motionIndex
                + " mot_valid=" + motionValidated + " click=" + clickMethodName
                + " mop=" + (objectMouseOverName != null ? objectMouseOverName : "none");
    }

    public Object getPlayerController() {
        return playerController;
    }

    public boolean isCapabilitiesBound() {
        return capabilities != null && capAllowFlying != null && capIsFlying != null;
    }

    public String getControllerClassName() {
        return playerController != null ? playerController.getClass().getName() : "none";
    }

    public Class<?> getMinecraftClass() {
        return minecraftClass;
    }

    public void forceBindMinecraft(Class<?> c) {
        if (c == null) {
            return;
        }
        if (c.getName().indexOf('$') >= 0) {
            return;
        }
        String lower = c.getName().toLowerCase();
        if (lower.contains("netty") || lower.contains("eventexecutor")) {
            return;
        }
        try {
            Object instance = getMinecraftInstance(c);
            if (instance != null) {
                bindMinecraft(c, instance);
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean hasMinecraft() {
        if (minecraft != null && !isMinecraftValidated()) {
            clearMinecraft();
        }
        if (minecraft == null) {
            discoverMinecraft();
        }
        return minecraft != null && isMinecraftValidated();
    }

    public void discoverFromInstrumentation(Instrumentation inst) {
        Class<?> mc = ClassScanner.findMinecraft(inst);
        if (mc == null) {
            return;
        }
        try {
            Object instance = getMinecraftInstance(mc);
            if (instance != null) {
                bindMinecraft(mc, instance);
            }
        } catch (Throwable ignored) {
        }
    }

    public boolean isMinecraftValidated() {
        if (minecraftClass == null || minecraft == null) {
            return false;
        }
        String name = minecraftClass.getName().toLowerCase();
        if (name.contains("netty") || name.contains("eventexecutor") || name.startsWith("io.")
                || name.startsWith("java.") || name.startsWith("sun.") || name.startsWith("com.nengue")
                || name.indexOf('$') >= 0) {
            return false;
        }
        if (name.contains("minecraft")) {
            return true;
        }
        try {
            if (hasMinecraftMarkerFields(minecraftClass)) {
                return true;
            }
        } catch (Throwable ignored) {
        }
        return getMinecraftInstance(minecraftClass) == minecraft;
    }

    public void clearMinecraft() {
        minecraft = null;
        minecraftClass = null;
        gameLoader = null;
        player = null;
        lastPlayerRef = null;
        displayGuiScreen = null;
        currentScreen = null;
        scheduleTask = null;
        resetBindings();
    }

    private static boolean hasMinecraftMarkerFields(Class<?> c) {
        boolean playerField = false;
        boolean screenOrController = false;
        try {
            for (Field f : c.getDeclaredFields()) {
                String n = f.getName();
                if (n.equals("thePlayer") || n.equals("field_71439_g") || n.equals("player")
                        || n.equals("localPlayer") || n.equals("clientPlayer")) {
                    playerField = true;
                }
                if (n.equals("currentScreen") || n.equals("field_71462_r")
                        || n.equals("playerController") || n.equals("field_71442_b")
                        || n.equals("gameRenderer") || n.equals("field_71460_t")) {
                    screenOrController = true;
                }
            }
        } catch (Throwable t) {
            return false;
        }
        try {
            for (Method m : c.getDeclaredMethods()) {
                String n = m.getName().toLowerCase();
                if (n.contains("displaygui") || n.equals("func_147108_a")) {
                    screenOrController = true;
                }
            }
        } catch (Throwable ignored) {
        }
        return playerField && screenOrController;
    }

    private boolean schedulerLogged;

    public void runOnMainThread(final Runnable task) {
        GameThread.run(this, task);
    }

    public boolean hasScheduler() {
        if (scheduleTask == null) {
            findScheduleTask();
        }
        return scheduleTask != null;
    }

    private void findScheduleTask() {
        if (minecraftClass == null) {
            return;
        }
        for (Class<?> cls = minecraftClass; cls != null; cls = cls.getSuperclass()) {
            for (Method m : cls.getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 1 && params[0] == Runnable.class) {
                    m.setAccessible(true);
                    scheduleTask = m;
                    System.out.println("[NENGUE CLIENT] Scheduler: " + m.getName());
                    return;
                }
            }
        }
        for (Method m : minecraftClass.getMethods()) {
            Class<?>[] params = m.getParameterTypes();
            if (params.length == 1 && params[0] == Runnable.class) {
                scheduleTask = m;
                scheduleTask.setAccessible(true);
                System.out.println("[NENGUE CLIENT] Scheduler: " + m.getName());
                return;
            }
        }
        for (Method m : minecraftClass.getMethods()) {
            if (m.getParameterTypes().length != 1 || m.getParameterTypes()[0] != Runnable.class) {
                continue;
            }
            String n = m.getName().toLowerCase();
            if (n.equals("execute") || n.equals("submit") || n.contains("schedule")) {
                m.setAccessible(true);
                scheduleTask = m;
                System.out.println("[NENGUE CLIENT] Scheduler: " + m.getName());
                return;
            }
        }
    }

    public boolean refresh() {
        if (minecraft == null) {
            discoverMinecraft();
        }
        if (minecraft == null) {
            lastBindError = "Minecraft nao encontrado";
            return false;
        }

        try {
            Object found = findPlayerObject();
            if (found == null) {
                lastBindError = "Jogador null - entre no mundo";
                return false;
            }
            if (found != lastPlayerRef) {
                resetBindings();
                lastPlayerRef = found;
            }
            player = found;
            bindPlayerFields(player.getClass());
            if (playerController == null) {
                playerController = findPlayerController();
            } else {
                Object ctrl = findPlayerController();
                if (ctrl != null) {
                    playerController = ctrl;
                }
            }
            bindController();
            bindCapabilities();
            scanBytecodeBindings();
            ReachHookInstaller.tryInstall(inst, this);
            java.util.List<Field> doubles = ObfEntityUtil.collectDoubleFields(player.getClass());
            motionIndex = ObfBytecode.resolveMotionIndex(player, doubles, motionX);
            motionValidated = motionX != null && motionY != null && motionZ != null && motionIndex >= 3;
            if (motionValidated) {
                motionValidated = ObfBytecode.writeProbe(motionY, player);
            }
            if (motionX == null && deltaMovement == null) {
                lastBindError = "motion_unbound";
            } else if (!motionValidated && motionX != null) {
                lastBindError = "motion_invalid";
            } else {
                lastBindError = "";
            }
            return true;
        } catch (Throwable t) {
            lastBindError = t.getMessage();
            return false;
        }
    }

    private void resetBindings() {
        motionX = motionY = motionZ = null;
        deltaMovement = null;
        hurtTime = onGround = rotationYaw = null;
        moveForward = moveStrafe = null;
        movementInput = null;
        capabilities = null;
        capAllowFlying = capIsFlying = null;
        attackEntity = null;
        clickMouseMethod = null;
        blockReachDistance = null;
        playerController = null;
        motionMode = "none";
        motionValidated = false;
        motionIndex = -1;
        objectMouseOverName = null;
        clickMethodName = "none";
    }

    private void scanBytecodeBindings() {
        if (minecraftClass == null) {
            return;
        }
        byte[] mcBytes = ObfBytecode.classBytes(inst, minecraftClass);
        if (clickMouseMethod == null && mcBytes != null) {
            String click = ObfBytecode.findClickMouse(mcBytes);
            if (click != null) {
                clickMouseMethod = ObfBytecode.resolveMethod(minecraftClass, click, "()V");
                clickMethodName = click;
            }
        }
        if (objectMouseOverName == null) {
            mopClassName = ObfBytecode.findMovingObjectPositionClass(inst);
            byte[] mopBytes = null;
            if (mopClassName != null) {
                try {
                    Class<?> mop = Class.forName(mopClassName, false, gameLoader);
                    mopBytes = ObfBytecode.classBytes(inst, mop);
                } catch (Throwable ignored) {
                }
            }
            if (mcBytes != null) {
                objectMouseOverName = ObfBytecode.findObjectMouseOverField(mcBytes, mopBytes);
            }
        }
        if (playerController != null && attackEntity == null) {
            byte[] ctrlBytes = ObfBytecode.classBytes(inst, playerController.getClass());
            String playerInternal = player != null
                    ? player.getClass().getName().replace('.', '/') : null;
            String atkName = ObfBytecode.findAttackEntityMethod(ctrlBytes, playerInternal);
            if (atkName != null) {
                for (Method m : playerController.getClass().getMethods()) {
                    if (!m.getName().equals(atkName) || m.getReturnType() != void.class) {
                        continue;
                    }
                    if (m.getParameterTypes().length == 2) {
                        m.setAccessible(true);
                        attackEntity = m;
                        break;
                    }
                }
            }
        }
        reachMethodName = ReachHookInstaller.getHookedMethod();
    }

    public Object getPlayer() {
        return player;
    }

    public Object getMinecraft() {
        return minecraft;
    }

    public ClassLoader getGameLoader() {
        return gameLoader;
    }

    public void setMotion(double mx, double my, double mz) throws Exception {
        if (!motionValidated || motionX == null) {
            return;
        }
        motionX.setDouble(player, mx);
        motionY.setDouble(player, my);
        motionZ.setDouble(player, mz);
    }

    private static void setVec3(Object vec, double x, double y, double z) throws Exception {
        for (Field f : vec.getClass().getDeclaredFields()) {
            f.setAccessible(true);
            if (f.getType() == double.class) {
                String n = f.getName().toLowerCase();
                if (n.equals("x") || n.contains("field_82479") || n.endsWith("_a")) {
                    f.setDouble(vec, x);
                } else if (n.equals("y") || n.contains("field_82480") || n.endsWith("_b")) {
                    f.setDouble(vec, y);
                } else if (n.equals("z") || n.contains("field_82481") || n.endsWith("_c")) {
                    f.setDouble(vec, z);
                }
            }
        }
    }

    public void applyFly(boolean enabled, boolean up, boolean down, double speed) throws Exception {
        if (!enabled || !motionValidated || motionY == null) {
            return;
        }
        if (up) {
            motionY.setDouble(player, speed);
        } else if (down) {
            motionY.setDouble(player, -speed);
        } else {
            double my = motionY.getDouble(player);
            if (my < 0.0D) {
                motionY.setDouble(player, 0.0D);
            }
        }
        setNoFall(true);
    }

    public void setMotionY(double my) throws Exception {
        if (motionValidated && motionY != null) {
            motionY.setDouble(player, my);
        }
    }

    public void setMotionXZ(double mx, double mz) throws Exception {
        if (motionValidated && motionX != null && motionZ != null) {
            motionX.setDouble(player, mx);
            motionZ.setDouble(player, mz);
        }
    }

    private void bindCapabilities() {
        // Intentionally unused — writing capabilities on obf clients corrupts render state.
    }

    public double getMotionX() throws Exception {
        if (motionX != null) {
            return motionX.getDouble(player);
        }
        return getVec3Coord('x');
    }

    public double getMotionY() throws Exception {
        if (motionY != null) {
            return motionY.getDouble(player);
        }
        return getVec3Coord('y');
    }

    public double getMotionZ() throws Exception {
        if (motionZ != null) {
            return motionZ.getDouble(player);
        }
        return getVec3Coord('z');
    }

    private double getVec3Coord(char axis) throws Exception {
        if (deltaMovement == null) {
            return 0.0D;
        }
        Object vec = deltaMovement.get(player);
        if (vec == null) {
            return 0.0D;
        }
        for (Field f : vec.getClass().getDeclaredFields()) {
            if (f.getType() != double.class) {
                continue;
            }
            f.setAccessible(true);
            String n = f.getName().toLowerCase();
            if (axis == 'x' && (n.equals("x") || n.contains("82479"))) {
                return f.getDouble(vec);
            }
            if (axis == 'y' && (n.equals("y") || n.contains("82480"))) {
                return f.getDouble(vec);
            }
            if (axis == 'z' && (n.equals("z") || n.contains("82481"))) {
                return f.getDouble(vec);
            }
        }
        return 0.0D;
    }

    public int getHurtTime() throws Exception {
        if (hurtTime == null) {
            return 0;
        }
        return hurtTime.getInt(player);
    }

    public boolean isOnGround() throws Exception {
        if (onGround == null) {
            return false;
        }
        return onGround.getBoolean(player);
    }

    public float getRotationYaw() throws Exception {
        if (rotationYaw == null) {
            return 0.0F;
        }
        return rotationYaw.getFloat(player);
    }

    public void setBlockReach(float reach) throws Exception {
        if (playerController == null) {
            return;
        }
        ObfBindings.setAllReachFloats(playerController, reach);
        if (blockReachDistance != null) {
            blockReachDistance.setFloat(playerController, reach);
        }
    }

    public Object getPointedEntity() {
        if (objectMouseOverName != null && minecraft != null) {
            Object ent = ObfBindings.getPointedEntityViaField(minecraft, minecraftClass, objectMouseOverName);
            if (ent != null) {
                return ent;
            }
        }
        return ObfBindings.getPointedEntity(minecraft, minecraftClass);
    }

    public void doAutoAttack() throws Exception {
        double reach = Math.min(NengueConfig.reach, 6.0);
        Object entity = ObfCombat.findAttackTarget(this, reach);
        if (entity != null && attackEntity != null && playerController != null && player != null) {
            attackEntity.invoke(playerController, player, entity);
            swingItem();
            return;
        }
        if (clickMouseMethod != null) {
            clickMouseMethod.invoke(minecraft);
            return;
        }
        leftClick();
    }

    public void swingItem() throws Exception {
        if (player == null) {
            return;
        }
        if (swingItemMethod == null) {
            swingItemMethod = findVoidMethod(player.getClass(), "swingItem", "func_71038_i");
        }
        if (swingItemMethod != null) {
            swingItemMethod.invoke(player);
        }
    }

    public void leftClick() throws Exception {
        if (minecraft == null) {
            return;
        }
        if (clickMouseMethod == null) {
            clickMouseMethod = findVoidMethod(minecraftClass, "clickMouse", "func_147116_af");
        }
        if (clickMouseMethod != null) {
            clickMouseMethod.invoke(minecraft);
            return;
        }
        attackPointedEntity();
    }

    public void attackPointedEntity() throws Exception {
        Object entity = getPointedEntity();
        if (entity != null) {
            attackEntity(entity);
        }
    }

    private static Method findVoidMethod(Class<?> start, String... names) {
        for (Class<?> c = start; c != null && !c.getName().startsWith("java."); c = c.getSuperclass()) {
            for (String name : names) {
                try {
                    Method m = c.getDeclaredMethod(name);
                    if (m.getReturnType() == void.class && m.getParameterTypes().length == 0) {
                        m.setAccessible(true);
                        return m;
                    }
                } catch (NoSuchMethodException ignored) {
                }
            }
        }
        return null;
    }

    public void setNoFall(boolean enabled) throws Exception {
        if (player == null) {
            return;
        }
        try {
            Field fall = findFloatFieldSafe(player.getClass(), "fallDistance", "field_70143_R");
            if (fall != null && enabled) {
                fall.setFloat(player, 0.0F);
            }
        } catch (Throwable ignored) {
        }
    }

    private static Field findFloatFieldSafe(Class<?> c, String... names) {
        try {
            return findFloatField(c, names);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    public void attackEntity(Object entity) throws Exception {
        if (attackEntity != null && playerController != null && player != null) {
            attackEntity.invoke(playerController, player, entity);
        }
    }

    public boolean isKeyDown(int key) {
        try {
            Class<?> kb = Class.forName("org.lwjgl.input.Keyboard", true, gameLoader);
            Method m = kb.getMethod("isKeyDown", int.class);
            return (Boolean) m.invoke(null, key);
        } catch (Throwable t) {
            return false;
        }
    }

    public boolean isMenuKeyDown() {
        // LWJGL2: F6=64, RSHIFT=54 (not 295)
        return isKeyDown(64) || isKeyDown(54);
    }

    public int getScaledWidth() {
        try {
            return invokeScaled("getScaledWidth");
        } catch (Throwable t) {
            return 0;
        }
    }

    public int getScaledHeight() {
        try {
            return invokeScaled("getScaledHeight");
        } catch (Throwable t) {
            return 0;
        }
    }

    private int invokeScaled(String methodName) throws Exception {
        Class<?> srClass = Class.forName("net.minecraft.client.gui.ScaledResolution", true, gameLoader);
        Object sr = srClass.getConstructor(minecraftClass).newInstance(minecraft);
        Method m = srClass.getMethod(methodName);
        return (Integer) m.invoke(sr);
    }

    public int getMouseX() {
        try {
            Class<?> mouse = Class.forName("org.lwjgl.input.Mouse", true, gameLoader);
            Method m = mouse.getMethod("getX");
            int raw = (Integer) m.invoke(null);
            return scaleMouse(raw);
        } catch (Throwable t) {
            return getMouseXGlfw();
        }
    }

    public int getMouseY() {
        try {
            Class<?> mouse = Class.forName("org.lwjgl.input.Mouse", true, gameLoader);
            Method m = mouse.getMethod("getY");
            int raw = (Integer) m.invoke(null);
            // LWJGL2 Mouse.getY() counts from the BOTTOM of the window — flip to top-origin
            int dh = getDisplayHeight();
            if (dh > 0) {
                raw = dh - 1 - raw;
            }
            return scaleMouseY(raw);
        } catch (Throwable t) {
            return getMouseYGlfw();
        }
    }

    private int scaleMouseY(int coord) {
        try {
            int dh = getDisplayHeight();
            int sh = getScaledHeight();
            if (dh <= 0 || sh <= 0) {
                return coord;
            }
            return coord * sh / dh;
        } catch (Throwable t) {
            return coord;
        }
    }

    private int getMouseXGlfw() {
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW", true, gameLoader);
            long window = getGlfwWindow();
            if (window == 0L) {
                return 0;
            }
            double[] x = new double[1];
            double[] y = new double[1];
            Method m = glfw.getMethod("glfwGetCursorPos", long.class, double[].class, double[].class);
            m.invoke(null, window, x, y);
            return scaleMouse((int) x[0]);
        } catch (Throwable t) {
            return 0;
        }
    }

    private int getMouseYGlfw() {
        try {
            Class<?> glfw = Class.forName("org.lwjgl.glfw.GLFW", true, gameLoader);
            long window = getGlfwWindow();
            if (window == 0L) {
                return 0;
            }
            double[] x = new double[1];
            double[] y = new double[1];
            Method m = glfw.getMethod("glfwGetCursorPos", long.class, double[].class, double[].class);
            m.invoke(null, window, x, y);
            int sh = getScaledHeight();
            int displayH = getDisplayHeight();
            if (displayH <= 0) {
                return scaleMouse((int) y[0]);
            }
            return sh - scaleMouse((int) y[0]) - 1;
        } catch (Throwable t) {
            return 0;
        }
    }

    private long getGlfwWindow() {
        try {
            for (Field f : minecraftClass.getDeclaredFields()) {
                if (f.getType() == long.class) {
                    f.setAccessible(true);
                    long val = f.getLong(minecraft);
                    if (val != 0L) {
                        return val;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return 0L;
    }

    private int getDisplayHeight() {
        try {
            Class<?> display = Class.forName("org.lwjgl.opengl.Display", true, gameLoader);
            Method m = display.getMethod("getHeight");
            return (Integer) m.invoke(null);
        } catch (Throwable t) {
            return 0;
        }
    }

    private int scaleMouse(int coord) {
        try {
            int dw = getDisplayWidth();
            int sw = getScaledWidth();
            if (dw <= 0 || sw <= 0) {
                return coord;
            }
            return coord * sw / dw;
        } catch (Throwable t) {
            return coord;
        }
    }

    private int getDisplayWidth() {
        try {
            Class<?> display = Class.forName("org.lwjgl.opengl.Display", true, gameLoader);
            Method m = display.getMethod("getWidth");
            return (Integer) m.invoke(null);
        } catch (Throwable t) {
            return 0;
        }
    }

    public void drawRect(int left, int top, int right, int bottom, int color) throws Exception {
        if (drawRectMethod == null) {
            drawRectMethod = findDrawRectMethod();
        }
        if (drawRectMethod != null) {
            try {
                drawRectMethod.invoke(null, left, top, right, bottom, color);
                return;
            } catch (Throwable ignored) {
                drawRectMethod = null; // reset — will retry next call
            }
        }
        // Fallback: raw OpenGL with 2D ortho setup (works on any client, any GL state)
        drawRectGL11(left, top, right, bottom, color);
    }

    private void drawRectGL11(int x1, int y1, int x2, int y2, int color) {
        try {
            ClassLoader cl = gameLoader != null ? gameLoader : ClassLoader.getSystemClassLoader();
            Class<?> GL11 = Class.forName("org.lwjgl.opengl.GL11", true, cl);

            int sw = getScaledWidth();
            int sh = getScaledHeight();
            if (sw <= 0) sw = 854;
            if (sh <= 0) sh = 480;

            float ca = ((color >> 24) & 0xFF) / 255.0f;
            float cr = ((color >> 16) & 0xFF) / 255.0f;
            float cg = ((color >> 8) & 0xFF) / 255.0f;
            float cb = (color & 0xFF) / 255.0f;

            // Save & set up 2D orthographic projection
            GL11.getMethod("glMatrixMode", int.class).invoke(null, 5889); // GL_PROJECTION
            GL11.getMethod("glPushMatrix").invoke(null);
            GL11.getMethod("glLoadIdentity").invoke(null);
            GL11.getMethod("glOrtho",
                    double.class, double.class, double.class, double.class, double.class, double.class)
                    .invoke(null, 0.0, (double) sw, (double) sh, 0.0, -1.0, 1.0);
            GL11.getMethod("glMatrixMode", int.class).invoke(null, 5888); // GL_MODELVIEW
            GL11.getMethod("glPushMatrix").invoke(null);
            GL11.getMethod("glLoadIdentity").invoke(null);

            GL11.getMethod("glDisable", int.class).invoke(null, 3553); // GL_TEXTURE_2D
            GL11.getMethod("glEnable", int.class).invoke(null, 3042);  // GL_BLEND
            GL11.getMethod("glBlendFunc", int.class, int.class).invoke(null, 770, 771); // SRC_ALPHA ONE_MINUS_SRC_ALPHA
            GL11.getMethod("glColor4f", float.class, float.class, float.class, float.class)
                    .invoke(null, cr, cg, cb, ca);

            GL11.getMethod("glBegin", int.class).invoke(null, 7); // GL_QUADS
            GL11.getMethod("glVertex2f", float.class, float.class).invoke(null, (float) x1, (float) y2);
            GL11.getMethod("glVertex2f", float.class, float.class).invoke(null, (float) x2, (float) y2);
            GL11.getMethod("glVertex2f", float.class, float.class).invoke(null, (float) x2, (float) y1);
            GL11.getMethod("glVertex2f", float.class, float.class).invoke(null, (float) x1, (float) y1);
            GL11.getMethod("glEnd").invoke(null);

            GL11.getMethod("glEnable", int.class).invoke(null, 3553);
            GL11.getMethod("glColor4f", float.class, float.class, float.class, float.class)
                    .invoke(null, 1f, 1f, 1f, 1f);

            // Restore matrices
            GL11.getMethod("glMatrixMode", int.class).invoke(null, 5889);
            GL11.getMethod("glPopMatrix").invoke(null);
            GL11.getMethod("glMatrixMode", int.class).invoke(null, 5888);
            GL11.getMethod("glPopMatrix").invoke(null);
        } catch (Throwable ignored) {
        }
    }

    private Method findDrawRectMethod() {
        Method found = scanDrawRect(inst);
        if (found != null) {
            System.out.println("[NENGUE CLIENT] drawRect: " + found.getDeclaringClass().getName() + "." + found.getName());
            return found;
        }
        String[] names = {
                "net.minecraft.client.gui.Gui",
                "net.minecraft.client.gui.AbstractGui"
        };
        for (String name : names) {
            try {
                Class<?> gui = Class.forName(name, true, gameLoader);
                for (Method m : gui.getMethods()) {
                    if (isDrawRectMethod(m)) {
                        m.setAccessible(true);
                        return m;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static Method scanDrawRect(Class<?> c) {
        try {
            for (Method m : c.getDeclaredMethods()) {
                if (isDrawRectMethod(m) && java.lang.reflect.Modifier.isStatic(m.getModifiers())) {
                    m.setAccessible(true);
                    return m;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Method scanDrawRect(Instrumentation inst) {
        if (inst == null) {
            return null;
        }
        Method best = null;
        for (Class<?> c : inst.getAllLoadedClasses()) {
            if (c == null || c.getName().indexOf('$') >= 0) {
                continue;
            }
            Method m = scanDrawRect(c);
            if (m == null) {
                continue;
            }
            String cn = c.getName();
            if (!cn.contains(".") && cn.length() <= 4) {
                return m;
            }
            if (best == null) {
                best = m;
            }
        }
        return best;
    }

    private static boolean isDrawRectMethod(Method m) {
        Class<?>[] p = m.getParameterTypes();
        return p.length == 5 && p[0] == int.class && p[1] == int.class && p[2] == int.class
                && p[3] == int.class && p[4] == int.class && m.getReturnType() == void.class;
    }

    public void drawString(String text, int x, int y, int color) throws Exception {
        Object font = getFontRenderer();
        if (font == null) {
            return;
        }
        for (Method m : font.getClass().getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length == 4 && p[0] == String.class && p[1] == int.class && p[2] == int.class && p[3] == int.class) {
                m.invoke(font, text, x, y, color);
                return;
            }
            if (p.length == 4 && p[0] == String.class && p[1] == float.class && p[2] == float.class && p[3] == int.class) {
                m.invoke(font, text, (float) x, (float) y, color);
                return;
            }
            if (m.getName().equals("drawStringWithShadow") && p.length == 4) {
                m.invoke(font, text, x, y, color);
                return;
            }
        }
    }

    private Object getFontRenderer() throws IllegalAccessException {
        if (fontRenderer != null) {
            return fontRenderer;
        }
        if (fontRendererField != null) {
            fontRenderer = fontRendererField.get(minecraft);
            if (fontRenderer != null) {
                return fontRenderer;
            }
        }
        for (Field f : minecraftClass.getDeclaredFields()) {
            if (java.lang.reflect.Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            try {
                f.setAccessible(true);
                Object val = f.get(minecraft);
                if (val != null && hasFontDrawMethod(val.getClass())) {
                    fontRendererField = f;
                    fontRenderer = val;
                    return val;
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean hasFontDrawMethod(Class<?> c) {
        for (Method m : c.getMethods()) {
            Class<?>[] p = m.getParameterTypes();
            if (p.length >= 4 && p[0] == String.class) {
                return true;
            }
        }
        return false;
    }

    public void sendChatMessage(String message) {
        // Primary: display locally via ingameGUI (no server send, always works in SP/MP)
        if (sendChatViaIngameGui(message)) {
            return;
        }
        // Fallback: send via player (works on SRG-named and deobf clients)
        try {
            Object p = player;
            if (p == null) {
                p = findPlayerObject();
            }
            if (p == null) {
                return;
            }

            for (Method m : p.getClass().getMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 1 && params[0] == String.class) {
                    String n = m.getName().toLowerCase();
                    // SRG func_71037_m = sendChatMessage in 1.8.9
                    if (n.contains("chat") || n.contains("message") || m.getName().equals("func_71037_m")) {
                        m.invoke(p, message);
                        return;
                    }
                }
            }

            for (Method m : p.getClass().getMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length != 1) {
                    continue;
                }
                String paramName = params[0].getName();
                if (paramName.contains("IChatComponent") || paramName.contains("Component") || paramName.contains("Text")) {
                    try {
                        Object component = params[0].getConstructor(String.class).newInstance(stripColorCodes(message));
                        m.invoke(p, component);
                        return;
                    } catch (Throwable ignored) {
                    }
                }
            }
        } catch (Throwable t) {
            System.out.println("[NENGUE CLIENT] chat: " + t.getMessage());
        }
    }

    /**
     * Displays a message in the local chat HUD without sending to server.
     * Uses mc.ingameGUI.getChatGUI().printChatMessage(IChatComponent).
     */
    private boolean sendChatViaIngameGui(String message) {
        if (minecraft == null || minecraftClass == null) {
            return false;
        }
        try {
            // Find ingameGUI field (field_71474_y or "ingameGUI")
            Object ingameGUI = ReflectFields.getFieldValue(minecraft, minecraftClass,
                    "ingameGUI", "field_71474_y", "inGameHud");
            if (ingameGUI == null) {
                return false;
            }
            // Find getChatGUI() — a no-arg method returning something with printChatMessage
            for (Method getChatMethod : ingameGUI.getClass().getMethods()) {
                if (getChatMethod.getParameterTypes().length != 0) continue;
                if (getChatMethod.getReturnType() == void.class) continue;
                try {
                    Object chatGui = getChatMethod.invoke(ingameGUI);
                    if (chatGui == null) continue;
                    // Find printChatMessage(IChatComponent) or addMessage(IChatComponent)
                    for (Method pm : chatGui.getClass().getMethods()) {
                        Class<?>[] p = pm.getParameterTypes();
                        if (p.length != 1 || p[0].isPrimitive()) continue;
                        String pn = pm.getName().toLowerCase();
                        if (!pn.contains("print") && !pn.contains("add") && !pn.contains("chat")) continue;
                        // Create ChatComponentText via reflection
                        Object comp = createChatComponent(p[0], message);
                        if (comp == null) continue;
                        pm.invoke(chatGui, comp);
                        return true;
                    }
                } catch (Throwable ignored) {
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private Object createChatComponent(Class<?> targetType, String text) {
        // Try known full class names for MC 1.8.9 chat components
        String[] candidates = {
                "net.minecraft.util.ChatComponentText",
                "net.minecraft.network.chat.TextComponent",
                "net.minecraft.network.chat.Component"
        };
        ClassLoader cl = gameLoader != null ? gameLoader : ClassLoader.getSystemClassLoader();
        for (String cn : candidates) {
            try {
                Class<?> cls = Class.forName(cn, true, cl);
                if (targetType.isAssignableFrom(cls)) {
                    return cls.getConstructor(String.class).newInstance(stripColorCodes(text));
                }
            } catch (Throwable ignored) {
            }
        }
        // Last resort: try to instantiate targetType directly if it has a String constructor
        try {
            return targetType.getConstructor(String.class).newInstance(stripColorCodes(text));
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static String stripColorCodes(String message) {
        return message.replaceAll("\u00A7.", "");
    }

    public Object getCurrentScreen() {
        if (minecraft == null) {
            return null;
        }
        try {
            if (currentScreen == null) {
                currentScreen = findScreenField();
            }
            if (currentScreen != null) {
                return currentScreen.get(minecraft);
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    public void displayGuiScreen(Object screen) {
        if (minecraft == null || minecraftClass == null) {
            return;
        }
        try {
            if (displayGuiScreen == null) {
                displayGuiScreen = findDisplayGuiScreenMethod();
            }
            if (displayGuiScreen != null) {
                displayGuiScreen.invoke(minecraft, screen);
            } else if (!schedulerLogged) {
                schedulerLogged = true;
                System.out.println("[NENGUE CLIENT] displayGuiScreen NAO encontrado!");
            }
        } catch (Throwable ignored) {
        }
    }

    private Field findScreenField() {
        for (Field f : minecraftClass.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            Class<?> type = f.getType();
            if (type.getName().toLowerCase().contains("guiscreen") || hasDrawScreenMethod(type)) {
                f.setAccessible(true);
                return f;
            }
        }
        return null;
    }

    private static boolean hasDrawScreenMethod(Class<?> type) {
        for (Method m : type.getMethods()) {
            if (m.getName().equals("drawScreen")) {
                return true;
            }
        }
        return false;
    }

    private Method findDisplayGuiScreenMethod() {
        for (Method m : minecraftClass.getMethods()) {
            if (m.getParameterTypes().length != 1) {
                continue;
            }
            String name = m.getName().toLowerCase();
            if (name.contains("displaygui") || name.equals("func_147108_a")) {
                m.setAccessible(true);
                return m;
            }
        }
        for (Method m : minecraftClass.getMethods()) {
            Class<?>[] params = m.getParameterTypes();
            if (params.length == 1 && hasDrawScreenMethod(params[0])) {
                m.setAccessible(true);
                return m;
            }
        }
        return null;
    }

    public boolean isMouseDown(int button) {
        try {
            Class<?> mouse = Class.forName("org.lwjgl.input.Mouse", true, gameLoader);
            Method m = mouse.getMethod("isButtonDown", int.class);
            return (Boolean) m.invoke(null, button);
        } catch (Throwable t) {
            return false;
        }
    }

    private void discoverMinecraft() {
        for (Class<?> c : inst.getAllLoadedClasses()) {
            if (c == null) {
                continue;
            }
            String name = c.getName();
            if (name.equals("net.minecraft.client.Minecraft") || name.equals("net.minecraft.client.MinecraftClient")) {
                Object instance = getMinecraftInstance(c);
                if (instance != null) {
                    bindMinecraft(c, instance);
                    return;
                }
            }
        }
    }

    private void bindMinecraft(Class<?> c, Object instance) {
        minecraftClass = c;
        minecraft = instance;
        gameLoader = c.getClassLoader();
        System.out.println("[NENGUE CLIENT] Minecraft: " + c.getName());
    }

    private Object getMinecraftInstance(Class<?> c) {
        try {
            Object self = getStaticSelfInstance(c);
            if (self != null) {
                return self;
            }
            for (Method m : c.getMethods()) {
                if (!Modifier.isStatic(m.getModifiers()) || m.getParameterTypes().length != 0) {
                    continue;
                }
                if (c.isAssignableFrom(m.getReturnType())) {
                    m.setAccessible(true);
                    Object r = m.invoke(null);
                    if (r != null) {
                        return r;
                    }
                }
                String mn = m.getName();
                if (mn.equals("getInstance") || mn.equals("getMinecraft")) {
                    m.setAccessible(true);
                    Object r = m.invoke(null);
                    if (r != null) {
                        return r;
                    }
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static boolean hasRunnableScheduler(Class<?> c) {
        for (Class<?> cls = c; cls != null; cls = cls.getSuperclass()) {
            for (Method m : cls.getDeclaredMethods()) {
                Class<?>[] params = m.getParameterTypes();
                if (params.length == 1 && params[0] == Runnable.class) {
                    return true;
                }
            }
        }
        return false;
    }

    private Object findPlayerObject() throws IllegalAccessException {
        Object named = ReflectFields.getField(minecraft, "thePlayer", "player", "field_71439_g", "localPlayer", "clientPlayer");
        if (named != null) {
            return named;
        }

        for (Class<?> cls = minecraftClass; cls != null; cls = cls.getSuperclass()) {
            for (String fn : ObfEntityUtil.listInstanceFields(cls)) {
                try {
                    Field f = cls.getDeclaredField(fn);
                    if (Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    f.setAccessible(true);
                    Object val = f.get(minecraft);
                    if (val != null && ObfEntityUtil.looksLikeEntity(val.getClass())) {
                        return val;
                    }
                } catch (Throwable ignored) {
                }
            }
            try {
                for (Field f : cls.getDeclaredFields()) {
                    if (Modifier.isStatic(f.getModifiers())) {
                        continue;
                    }
                    f.setAccessible(true);
                    Object val = f.get(minecraft);
                    if (val == null) {
                        continue;
                    }
                    if (ObfEntityUtil.looksLikeEntity(val.getClass())
                            || hasMotionFields(val.getClass()) || hasVec3Motion(val.getClass())) {
                        return val;
                    }
                }
            } catch (Throwable ignored) {
            }
        }
        return null;
    }

    private static boolean hasVec3Motion(Class<?> c) {
        return ReflectFields.findField(c, "deltaMovement", "field_182605_aN") != null
                || ReflectFields.findFieldByTypeHint(c, "Vec3") != null;
    }

    private Object findPlayerController() throws IllegalAccessException {
        Object ctrl = ObfBindings.findPlayerController(minecraft, minecraftClass);
        if (ctrl == null) {
            ctrl = ObfBindings.findControllerByReachField(minecraft, minecraftClass);
        }
        return ctrl;
    }

    private void bindPlayerFields(Class<?> playerClass) throws IllegalAccessException {
        if (motionX != null && validateMotionBinding()) {
            return;
        }
        motionX = motionY = motionZ = null;
        deltaMovement = null;
        motionMode = "none";
        try {
            motionX = findDoubleField(playerClass, "motionX", "field_70159_w", "motX");
            motionY = findDoubleField(playerClass, "motionY", "field_70181_x", "motY");
            motionZ = findDoubleField(playerClass, "motionZ", "field_70179_y", "motZ");
            motionMode = "motionXYZ";
        } catch (NoSuchFieldException e) {
            Field[] motion = new Field[3];
            ObfBindings.bindMotionFields(player, playerClass, motion);
            if (motion[0] != null && motion[1] != null && motion[2] != null) {
                motionX = motion[0];
                motionY = motion[1];
                motionZ = motion[2];
                motionMode = "obf_motion";
            } else {
                deltaMovement = ReflectFields.findField(playerClass, "deltaMovement", "field_182605_aN");
                if (deltaMovement == null) {
                    deltaMovement = ReflectFields.findFieldByTypeHint(playerClass, "Vec3");
                }
                if (deltaMovement != null) {
                    deltaMovement.setAccessible(true);
                    motionMode = "deltaMovement";
                }
            }
        }
        try {
            hurtTime = findIntField(playerClass, "hurtTime", "field_70737_aN", "hurtTime");
        } catch (NoSuchFieldException ignored) {
        }
        try {
            onGround = findBoolField(playerClass, "onGround", "field_70122_E", "onGround");
        } catch (NoSuchFieldException ignored) {
            onGround = ObfEntityUtil.findBoolField(playerClass, "onGround", "field_70122_E");
        }
        try {
            rotationYaw = findFloatField(playerClass, "rotationYaw", "field_70177_z", "yRot");
        } catch (NoSuchFieldException ignored) {
            rotationYaw = ObfEntityUtil.findFloatField(playerClass, 0);
        }
        bindMovementInput(playerClass);
    }

    private boolean validateMotionBinding() {
        if (motionX == null || player == null) {
            return false;
        }
        java.util.List<Field> doubles = ObfEntityUtil.collectDoubleFields(player.getClass());
        motionIndex = ObfBytecode.resolveMotionIndex(player, doubles, motionX);
        motionValidated = motionIndex >= 3 && ObfBytecode.writeProbe(motionY, player);
        return motionValidated;
    }

    private void bindMovementInput(Class<?> playerClass) throws IllegalAccessException {
        if (movementInput != null) {
            return;
        }
        for (Field f : playerClass.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                continue;
            }
            f.setAccessible(true);
            Object val = f.get(player);
            if (val == null) {
                continue;
            }
            try {
                moveForward = findFloatField(val.getClass(), "moveForward", "field_70701_bs");
                moveStrafe = findFloatField(val.getClass(), "moveStrafe", "field_70702_br");
                movementInput = val;
                return;
            } catch (NoSuchFieldException ignored) {
            }
        }
        moveForward = findFloatFieldSafeOrNull(playerClass, "moveForward", "field_70701_bs");
        moveStrafe = findFloatFieldSafeOrNull(playerClass, "moveStrafe", "field_70702_br");
    }

    private Field findFloatFieldSafeOrNull(Class<?> c, String... names) {
        try {
            return findFloatField(c, names);
        } catch (NoSuchFieldException e) {
            return null;
        }
    }

    public float getMoveForward() throws Exception {
        if (moveForward == null) {
            return 0.0F;
        }
        Object target = movementInput != null ? movementInput : player;
        return moveForward.getFloat(target);
    }

    public float getMoveStrafe() throws Exception {
        if (moveStrafe == null) {
            return 0.0F;
        }
        Object target = movementInput != null ? movementInput : player;
        return moveStrafe.getFloat(target);
    }

    private void bindController() {
        if (playerController == null) {
            return;
        }
        if (attackEntity == null) {
            attackEntity = ObfBindings.findAttackMethod(playerController, player);
        }
        if (blockReachDistance == null) {
            blockReachDistance = ObfBindings.findBlockReach(playerController);
        }
    }

    private static boolean looksLikeMinecraft(Class<?> c) {
        if (c == null || c.isInterface() || c.isPrimitive()) {
            return false;
        }
        String name = c.getName();
        if (name.startsWith("com.nengue") || name.startsWith("java.") || name.startsWith("sun.")) {
            return false;
        }
        try {
            Object self = getStaticSelfInstance(c);
            if (self == null) {
                return false;
            }
            for (Field f : c.getDeclaredFields()) {
                if (Modifier.isStatic(f.getModifiers())) {
                    continue;
                }
                f.setAccessible(true);
                Object val = f.get(self);
                if (val != null && hasMotionFields(val.getClass())) {
                    return true;
                }
            }
        } catch (Throwable ignored) {
        }
        return false;
    }

    private static Object getStaticSelfInstance(Class<?> c) throws IllegalAccessException {
        for (Field f : c.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers()) && f.getType() == c) {
                f.setAccessible(true);
                return f.get(null);
            }
        }
        return null;
    }

    private static boolean hasMotionFields(Class<?> c) {
        return findDoubleFieldSafe(c, "motionX", "field_70159_w", "motX")
                && findDoubleFieldSafe(c, "motionY", "field_70181_x", "motY")
                && findDoubleFieldSafe(c, "motionZ", "field_70179_w", "field_70179_y", "motZ");
    }

    private static boolean findDoubleFieldSafe(Class<?> c, String... names) {
        try {
            findDoubleField(c, names);
            return true;
        } catch (NoSuchFieldException e) {
            return false;
        }
    }

    private static Field findDoubleField(Class<?> c, String... names) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() != double.class) {
                    continue;
                }
                for (String n : names) {
                    if (f.getName().equalsIgnoreCase(n) || f.getName().toLowerCase().contains(n.toLowerCase())) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
        }
        throw new NoSuchFieldException();
    }

    private static Field findFloatField(Class<?> c, String... names) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() != float.class) {
                    continue;
                }
                for (String n : names) {
                    if (f.getName().equalsIgnoreCase(n) || f.getName().toLowerCase().contains(n.toLowerCase())) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
        }
        throw new NoSuchFieldException();
    }

    private static Field findFloatFieldObj(Class<?> c, String... names) throws NoSuchFieldException {
        for (Field f : c.getDeclaredFields()) {
            if (f.getType() == float.class) {
                for (String n : names) {
                    if (f.getName().equalsIgnoreCase(n)) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
        }
        throw new NoSuchFieldException();
    }

    private static Field findIntField(Class<?> c, String... names) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() != int.class) {
                    continue;
                }
                for (String n : names) {
                    if (f.getName().equalsIgnoreCase(n) || f.getName().toLowerCase().contains(n.toLowerCase())) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
        }
        throw new NoSuchFieldException();
    }

    private static Field findBoolField(Class<?> c, String... names) throws NoSuchFieldException {
        for (Class<?> k = c; k != null; k = k.getSuperclass()) {
            for (Field f : k.getDeclaredFields()) {
                if (f.getType() != boolean.class) {
                    continue;
                }
                for (String n : names) {
                    if (f.getName().equalsIgnoreCase(n)) {
                        f.setAccessible(true);
                        return f;
                    }
                }
            }
        }
        throw new NoSuchFieldException();
    }

    private static boolean methodLooksLikeAttack(Method m) {
        Class<?>[] p = m.getParameterTypes();
        if (p.length != 2) {
            return false;
        }
        String name = m.getName().toLowerCase();
        return name.contains("attack") && !Modifier.isStatic(m.getModifiers());
    }
}
