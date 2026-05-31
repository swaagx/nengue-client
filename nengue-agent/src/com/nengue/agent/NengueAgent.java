package com.nengue.agent;

import com.nengue.agent.util.AgentLog;
import com.nengue.agent.util.AgentMarker;

import java.lang.instrument.Instrumentation;

public final class NengueAgent {

    private NengueAgent() {
    }

    public static void premain(String args, Instrumentation inst) {
        agentmain(args, inst);
    }

    public static void agentmain(String args, Instrumentation inst) {
        AgentMarker.markLoaded();
        System.out.println("[NENGUE CLIENT] Agent carregado!");

        final Instrumentation instrumentation = inst;
        Thread boot = new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    AgentLog.init("bootstrap");
                    NengueCore.start(instrumentation);
                } catch (Throwable t) {
                    AgentLog.error(t);
                    AgentMarker.markError(t);
                    t.printStackTrace(System.out);
                }
            }
        }, "Nengue-Bootstrap");
        boot.setDaemon(true);
        boot.start();
    }
}
