package com.nengue.agent.hook;

import com.nengue.agent.config.NengueConfig;

public final class ReachHook {

    private ReachHook() {
    }

    public static float overrideReach(float original) {
        if (NengueConfig.reachEnabled) {
            return (float) Math.min(NengueConfig.reach, 6.0);
        }
        return original;
    }
}
