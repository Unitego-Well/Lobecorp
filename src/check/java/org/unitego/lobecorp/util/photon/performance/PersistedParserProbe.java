package org.unitego.lobecorp.util.photon.performance;

import com.lowdragmc.lowdraglib2.utils.PersistedParser;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.util.HashMap;

/// 每次试验独立加载解析器和内部类。只在试验副本里计数，冷对照在编码读取前移除对应 ClassValue 条目。
public class PersistedParserProbe {
	public static Class<?> define(Class<?> counter, boolean coldEncode) throws IOException, IllegalAccessException {
		var parser = Type.getInternalName(PersistedParser.class);
		var target = Type.getInternalName(PersistedParserProbe.class) + (coldEncode ? "$Cold" : "$Warm");
		var names = new HashMap<String, String>();
		for (var type : PersistedParser.class.getNestMembers()) {
			var name = Type.getInternalName(type);
			names.put(name, target + name.substring(parser.length()));
		}

		var remapper = new SimpleRemapper(Opcodes.ASM9, names);
		var lookup = MethodHandles.lookup();
		for (var inner : names.keySet()) {
			if (!inner.equals(parser)) {
				lookup.defineClass(transform(inner, remapper, counter, coldEncode));
			}
		}
		return lookup.defineClass(transform(parser, remapper, counter, coldEncode));
	}

	private static byte[] transform(String name, SimpleRemapper remapper, Class<?> counter, boolean coldEncode) throws IOException {
		try (var input = PersistedParser.class.getResourceAsStream("/" + name + ".class")) {
			if (input == null) {
				throw new IOException("Missing LDLib2 bytecode " + name);
			}

			var writer = new ClassWriter(ClassWriter.COMPUTE_MAXS);
			new ClassReader(input).accept(new ClassVisitor(Opcodes.ASM9, new ClassRemapper(writer, remapper)) {
				@Override
				public MethodVisitor visitMethod(int access, String method, String descriptor, String signature, String[] exceptions) {
					var delegate = super.visitMethod(access, method, descriptor, signature, exceptions);
					return new ProbeVisitor(delegate, coldEncode && method.equals("serializeInternal"), Type.getInternalName(counter));
				}
			}, 0);
			return writer.toByteArray();
		}
	}

	private static class ProbeVisitor extends MethodVisitor {
		private final boolean evict;
		private final String counter;

		private ProbeVisitor(MethodVisitor delegate, boolean evict, String counter) {
			super(Opcodes.ASM9, delegate);
			this.evict = evict;
			this.counter = counter;
		}

		@Override
		public void visitMethodInsn(int opcode, String owner, String name, String descriptor, boolean isInterface) {
			if (evict && owner.equals("java/lang/ClassValue") && name.equals("get")) {
				super.visitInsn(Opcodes.DUP2);
				super.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, "remove", "(Ljava/lang/Class;)V", false);
			}

			if (owner.equals("java/lang/Class") && (name.equals("getDeclaredMethods") || name.equals("getDeclaredFields"))) {
				var hook = name.equals("getDeclaredMethods") ? "rawMethods" : "rawFields";
				super.visitMethodInsn(Opcodes.INVOKESTATIC, counter, hook, "(Ljava/lang/Class;)" + descriptor.substring(2), false);
				return;
			}
			super.visitMethodInsn(opcode, owner, name, descriptor, isInterface);
		}
	}
}
