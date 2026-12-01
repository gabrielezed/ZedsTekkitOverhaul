package zed.tekkitoverhaul.agent;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Extends native movement queries and brackets the world entity update for deck transport. */
final class ExpeditionCollisionHook implements Opcodes {
    static final String TARGET = "xd";
    static final String SHA256 = "cac8b91ae589f9b335cfd6c8b5e7e69a93d301774aab022407362a2275842cfe";

    static byte[] patch(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] sites = {0, 0, 0};
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, name, desc, signature, exceptions);
                if (name.equals("n") && desc.equals("()V")) return entityUpdates(out, sites);
                if (!name.equals("a") || !desc.equals("(Lnn;Lwu;)Ljava/util/List;")) return out;
                return new MethodVisitor(ASM9, out) {
                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == ARETURN) {
                            sites[0]++;
                            super.visitVarInsn(ALOAD, 0);
                            super.visitVarInsn(ALOAD, 1);
                            super.visitVarInsn(ALOAD, 2);
                            super.visitMethodInsn(INVOKESTATIC, ZTOAgent.BRIDGE, "expeditionCollisions",
                                    "(Ljava/util/List;Ljava/lang/Object;Ljava/lang/Object;Ljava/lang/Object;)Ljava/util/List;", false);
                        }
                        super.visitInsn(opcode);
                    }
                };
            }
        }, 0);
        if (sites[0] != 1 || sites[1] != 1 || sites[2] != 1) {
            throw new IllegalStateException("Unexpected native expedition update sites");
        }
        return writer.toByteArray();
    }

    private static MethodVisitor entityUpdates(MethodVisitor out, int[] sites) {
        return new MethodVisitor(ASM9, out) {
            @Override
            public void visitCode() {
                super.visitCode();
                sites[1]++;
                notifyUpdate(ICONST_1);
            }

            @Override
            public void visitInsn(int opcode) {
                if (opcode == RETURN) {
                    sites[2]++;
                    notifyUpdate(ICONST_0);
                }
                super.visitInsn(opcode);
            }

            private void notifyUpdate(int phase) {
                super.visitVarInsn(ALOAD, 0);
                super.visitInsn(phase);
                super.visitMethodInsn(INVOKESTATIC, ZTOAgent.BRIDGE, "expeditionEntityUpdates", "(Ljava/lang/Object;Z)V", false);
            }
        };
    }
}
