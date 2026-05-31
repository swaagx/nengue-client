package com.nengue.agent.modules;

import com.nengue.agent.config.NengueConfig;
import com.nengue.agent.game.MinecraftHook;
import com.nengue.agent.game.ObfCombat;
import com.nengue.agent.util.AgentStatus;
import com.nengue.agent.util.WinKeys;

import java.util.Random;

public final class ModuleRunner {

    private static final int LWJGL_SPACE = 57;
    private static final int LWJGL_SHIFT = 42;
    private static final int GLFW_SPACE = 32;
    private static final int GLFW_SHIFT = 340;

    private final MinecraftHook hook;
    private final Random random = new Random();
    private long lastClick;
    private boolean lmbWasDown;

    public ModuleRunner(MinecraftHook hook) {
        this.hook = hook;
    }

    public void tickCombat() {
        try {
            NengueConfig.reloadIfModified();
            if (NengueConfig.reachEnabled) {
                hook.setBlockReach((float) Math.min(NengueConfig.reach, 6.0));
            }
            applyAutoClick();
        } catch (Throwable t) {
            AgentStatus.setError(t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    public void tickMovement() {
        try {
            NengueConfig.reloadIfModified();
            if (!hook.isMotionReady()) {
                return;
            }
            applyVelocity();
            applySpeed();
            applyFly();
        } catch (Throwable t) {
            AgentStatus.setError(t.getClass().getSimpleName() + ": " + t.getMessage());
        }
    }

    public void tick() {
        tickCombat();
        tickMovement();
        AgentStatus.moduleOk(hook);
    }

    private void applyVelocity() throws Exception {
        if (!NengueConfig.velocityEnabled || hook.getHurtTime() <= 0) {
            return;
        }
        double h = NengueConfig.velocityHorizontal / 100.0D;
        double v = NengueConfig.velocityVertical / 100.0D;
        double mx = hook.getMotionX();
        double my = hook.getMotionY();
        double mz = hook.getMotionZ();

        if (h <= 0.0D) {
            mx = 0.0D;
            mz = 0.0D;
        } else if (h < 1.0D) {
            mx *= h;
            mz *= h;
        }

        if (v <= 0.0D) {
            if (my > 0.0D) {
                my = 0.0D;
            }
        } else if (v < 1.0D) {
            my *= v;
        }

        hook.setMotionY(my);
        hook.setMotionXZ(mx, mz);
    }

    private void applySpeed() throws Exception {
        if (!NengueConfig.speedEnabled || !hook.isOnGround()) {
            return;
        }
        float forward = hook.getMoveForward();
        float strafe = hook.getMoveStrafe();
        if (forward == 0.0F && strafe == 0.0F) {
            return;
        }

        float yaw = hook.getRotationYaw();
        double yawRad = Math.toRadians(yaw);
        double f = forward;
        double s = strafe;
        if (f != 0.0D) {
            if (s > 0.0D) {
                yawRad -= Math.toRadians(f > 0.0D ? 45.0D : -45.0D);
            } else if (s < 0.0D) {
                yawRad += Math.toRadians(f > 0.0D ? 45.0D : -45.0D);
            }
            s = 0.0D;
            f = f > 0.0D ? 1.0D : -1.0D;
        }

        double base = 0.2873D * NengueConfig.speedMult;
        hook.setMotionXZ(
                f * base * -Math.sin(yawRad) + s * base * Math.cos(yawRad),
                f * base * Math.cos(yawRad) + s * base * Math.sin(yawRad)
        );
    }

    private void applyFly() throws Exception {
        hook.applyFly(
                NengueConfig.flyEnabled,
                isUp(),
                isDown(),
                NengueConfig.flySpeed
        );
    }

    private boolean isUp() {
        return hook.isKeyDown(LWJGL_SPACE) || hook.isKeyDown(GLFW_SPACE)
                || WinKeys.isDown(WinKeys.VK_SPACE);
    }

    private boolean isDown() {
        return hook.isKeyDown(LWJGL_SHIFT) || hook.isKeyDown(GLFW_SHIFT)
                || WinKeys.isDown(WinKeys.VK_SHIFT);
    }

    private void applyAutoClick() throws Exception {
        if (!NengueConfig.autoClickEnabled) {
            return;
        }
        boolean down = hook.isMouseDown(0) || WinKeys.isDown(WinKeys.VK_LBUTTON);
        if (!down) {
            lmbWasDown = false;
            return;
        }

        int min = NengueConfig.autoClickMin;
        int max = NengueConfig.autoClickMax;
        if (min > max) {
            int t = min;
            min = max;
            max = t;
        }

        long delay = (long) (1000.0 / (min + random.nextInt(Math.max(1, max - min + 1))));
        if (System.currentTimeMillis() - lastClick < delay) {
            return;
        }

        hook.doAutoAttack();
        lastClick = System.currentTimeMillis();
        lmbWasDown = down;
    }
}
