package zed.tekkitoverhaul.agent;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Appends ship collision boxes to the native movement query after terrain and entity collection. */
final class ExpeditionCollisionHook implements Opcodes {
    static final String TARGET = "xd";
    static final String SHA256 = "cac8b91ae589f9b335cfd6c8b5e7e69a93d301774aab022407362a2275842cfe";

    static byte[] patch(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] returns = {0};
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, name, desc, signature, exceptions);
                if (!name.equals("a") || !desc.equals("(Lnn;Lwu;)Ljava/util/List;")) return out;
                return new MethodVisitor(ASM9, out) {
                    @Override
                    public void visitInsn(int opcode) {
                        if (opcode == ARETURN) {
                            returns[0]++;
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
        if (returns[0] != 1) throw new IllegalStateException("Unexpected native collision return sites");
        return writer.toByteArray();
    }
}
