package zed.tekkitoverhaul.agent;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** Transfers the custody receipt to the replacement local player before native spawn/save work. */
final class ThiefRespawnHook implements Opcodes {
    static final String TARGET = "net/minecraft/client/Minecraft";
    static final String SHA256 = "088e52f78525720ff67219e537b63b17f7a885bfd6f7db637d453e87cb5aacc2";

    static byte[] patch(byte[] bytes) {
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(reader, ClassWriter.COMPUTE_MAXS);
        int[] sites = {0};
        reader.accept(new ClassVisitor(ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String descriptor, String signature, String[] exceptions) {
                MethodVisitor visitor = super.visitMethod(access, name, descriptor, signature, exceptions);
                if (!"a".equals(name) || !"(ZIZ)V".equals(descriptor)) return visitor;
                return new MethodVisitor(ASM9, visitor) {
                    @Override
                    public void visitFieldInsn(int opcode, String owner, String name, String desc) {
                        super.visitFieldInsn(opcode, owner, name, desc);
                        if (opcode != PUTFIELD || !TARGET.equals(owner) || !"h".equals(name) || !"Lvq;".equals(desc)) return;
                        super.visitVarInsn(ALOAD, 9); // Native local holding the previous player.
                        super.visitVarInsn(ALOAD, 0);
                        super.visitFieldInsn(GETFIELD, owner, name, desc);
                        super.visitMethodInsn(INVOKESTATIC, ZTOAgent.BRIDGE, "copyThiefReceipt",
                                "(Ljava/lang/Object;Ljava/lang/Object;)V", false);
                        sites[0]++;
                    }
                };
            }
        }, 0);
        if (sites[0] != 1) throw new IllegalArgumentException("unexpected local player replacement");
        return writer.toByteArray();
    }
}
