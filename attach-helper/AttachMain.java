import com.sun.tools.attach.VirtualMachine;

public final class AttachMain {

    public static void main(String[] args) {
        if (args.length < 2) {
            System.err.println("Uso: AttachMain <pid> <agent.jar>");
            System.exit(1);
        }
        try {
            VirtualMachine vm = VirtualMachine.attach(args[0]);
            vm.loadAgent(args[1]);
            vm.detach();
            System.out.println("AGENT_LOADED_OK");
            System.exit(0);
        } catch (Throwable t) {
            System.err.println("ERRO: " + t.getMessage());
            t.printStackTrace(System.err);
            System.exit(2);
        }
    }
}
