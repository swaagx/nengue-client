package com.nengue.agent.hook;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

public final class PlayerTransformer implements Opcodes {

    private volatile String targetInternalName;
    private volatile String targetMethod;

    public void setTarget(String internalName, String methodName) {
        this.targetInternalName = internalName;
        this.targetMethod = methodName;
    }

    public static String findUpdateMethod(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        String living = com.nengue.agent.game.ObfBytecode.findLivingUpdateMethod(bytes);
        if (living != null) {
            return living;
        }
        String named = namedLivingUpdate(bytes);
        if (named != null) {
            return named;
        }
        return findLargestVoidMethod(bytes);
    }

    public static boolean canHook(byte[] bytes) {
        return findUpdateMethod(bytes) != null;
    }

    public static int methodSize(byte[] bytes, String methodName) {
        if (bytes == null || methodName == null) {
            return 0;
        }
        final int[] size = {0};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!methodName.equals(name) || !"()V".equals(descriptor)) {
                        return null;
                    }
                    return countInstructions(size);
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return size[0];
    }

    public static String findLargestVoidMethod(byte[] bytes) {
        final String[] bestName = {null};
        final int[] bestSize = {0};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (!"()V".equals(descriptor) || (access & ACC_ABSTRACT) != 0) {
                        return null;
                    }
                    if (name.startsWith("<") || name.equals("toString") || name.equals("hashCode")
                            || name.equals("equals") || name.equals("clone")) {
                        return null;
                    }
                    return new MethodVisitor(ASM9) {
                        private int insns;

                        @Override
                        public void visitInsn(int opcode) {
                            insns++;
                        }

                        @Override
                        public void visitIntInsn(int opcode, int operand) {
                            insns++;
                        }

                        @Override
                        public void visitVarInsn(int opcode, int var) {
                            insns++;
                        }

                        @Override
                        public void visitMethodInsn(int opcode, String owner, String mname,
                                                    String mdesc, boolean itf) {
                            insns++;
                        }

                        @Override
                        public void visitEnd() {
                            if (insns > bestSize[0] && insns >= 20 && insns <= 8000) {
                                bestSize[0] = insns;
                                bestName[0] = name;
                            }
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return bestName[0];
    }

    private static String namedLivingUpdate(byte[] bytes) {
        final String[] found = {null};
        try {
            new ClassReader(bytes).accept(new ClassVisitor(ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String descriptor,
                                                 String signature, String[] exceptions) {
                    if (isKnownLivingUpdate(name, descriptor)) {
                        found[0] = name;
                    }
                    return null;
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        } catch (Throwable ignored) {
        }
        return found[0];
    }

    private static MethodVisitor countInstructions(final int[] size) {
        return new MethodVisitor(ASM9) {
            @Override
            public void visitInsn(int opcode) {
                size[0]++;
            }

            @Override
            public void visitIntInsn(int opcode, int operand) {
                size[0]++;
            }

            @Override
            public void visitVarInsn(int opcode, int var) {
                size[0]++;
            }

            @Override
            public void visitMethodInsn(int opcode, String owner, String mname,
                                        String mdesc, boolean itf) {
                size[0]++;
            }
        };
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
                if (!targetMethod.equals(name) || !"()V".equals(descriptor)
                        || (access & ACC_ABSTRACT) != 0) {
                    return mv;
                }
                hooked[0] = true;
                return new MethodVisitor(ASM9, mv) {
                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == RETURN) {
                            visitMethodInsn(INVOKESTATIC,
                                    "com/nengue/agent/hook/TickHook", "onPlayerUpdate", "()V", false);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, ClassReader.EXPAND_FRAMES);
        return hooked[0] ? writer.toByteArray() : null;
    }

    private static boolean isKnownLivingUpdate(String name, String descriptor) {
        if (!"()V".equals(descriptor)) {
            return false;
        }
        return name.equals("onLivingUpdate") || name.equals("func_70636_a") || name.equals("m_8119_");
    }
}
