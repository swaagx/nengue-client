package com.nengue.agent.hook;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class ReachTransformer implements Opcodes {

    private volatile String targetInternalName;
    private volatile String targetMethod;

    public void setTarget(String internalName, String methodName) {
        this.targetInternalName = internalName;
        this.targetMethod = methodName;
    }

    public void clearTarget() {
        targetInternalName = null;
        targetMethod = null;
    }

    public String getTargetMethod() {
        return targetMethod != null ? targetMethod : "none";
    }

    public byte[] transform(String className, byte[] bytes) {
        if (bytes == null || targetInternalName == null || targetMethod == null) {
            return null;
        }
        if (!className.replace('.', '/').equals(targetInternalName)) {
            return null;
        }
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(ClassWriter.COMPUTE_FRAMES) {
            @Override
            protected String getCommonSuperClass(String type1, String type2) {
                return "java/lang/Object";
            }
        };
        final boolean[] hooked = {false};
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor,
                                             String signature, String[] exceptions) {
                MethodVisitor mv = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!targetMethod.equals(name) || !"()F".equals(descriptor)
                        || (access & ACC_ABSTRACT) != 0) {
                    return mv;
                }
                hooked[0] = true;
                return new MethodVisitor(ASM9, mv) {
                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode >= IRETURN && opcode <= RETURN) {
                            if (opcode == FRETURN) {
                                visitMethodInsn(INVOKESTATIC,
                                        "com/nengue/agent/hook/ReachHook", "overrideReach", "(F)F", false);
                            }
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, ClassReader.EXPAND_FRAMES);
        return hooked[0] ? writer.toByteArray() : null;
    }
}
