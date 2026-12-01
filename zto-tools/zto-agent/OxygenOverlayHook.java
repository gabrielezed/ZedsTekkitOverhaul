package zed.tekkitoverhaul.agent;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Supplies display values to the same inventory and hotbar bar used by IC2 electrical tools. */
final class OxygenOverlayHook implements Opcodes {
    static final String TARGET = "tw";
    static final String SHA256 = "6c97b4d7d6c7737ec09a0f37bb4feea348bf328cd1b53292cec617b329788fff";

    static byte[] patch(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] count = new int[3];
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                MethodVisitor out = super.visitMethod(access, name, desc, signature, exceptions);
                if (!name.equals("b") || !desc.equals("(Lnl;Laaw;Laan;II)V")) return out;
                return new MethodVisitor(ASM9, out) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String method, String descriptor, boolean itf) {
                        int field = -1;
                        if (opcode == INVOKEVIRTUAL && owner.equals("aan")) {
                            if (method.equals("g") && descriptor.equals("()Z")) field = 0;
                            if (method.equals("h") && descriptor.equals("()I")) field = 1;
                            if (method.equals("j") && descriptor.equals("()I")) field = 2;
                        }
                        if (field >= 0) super.visitInsn(DUP);
                        super.visitMethodInsn(opcode, owner, method, descriptor, itf);
                        if (field >= 0) {
                            count[field]++;
                            super.visitInsn(ICONST_0 + field);
                            super.visitMethodInsn(INVOKESTATIC, ZTOAgent.BRIDGE, "oxygenOverlayValue",
                                    "(Ljava/lang/Object;II)I", false);
                        }
                    }
                };
            }
        }, 0);
        if (count[0] != 1 || count[1] != 2 || count[2] != 2) {
            throw new IllegalStateException("Unexpected native oxygen overlay call sites");
        }
        return writer.toByteArray();
    }
}
