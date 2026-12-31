package com.kittytalentscompat.util;

import org.objectweb.asm.ClassReader;

import java.io.IOException;
import java.io.InputStream;

/**
 * Makes sure everything a bridge talks to is still there, before it is switched on. Java only looks for a class when the
 * code first needs it, so a bridge to a mod that threw a class out starts up happily and then takes the whole server
 * down with it hours later, on the first cat kill (Iron's Spells 3.15) or the first dead mob (Champions 20).
 */
public final class BridgeCheck {
    private BridgeCheck() {}

    /** Throws NoClassDefFoundError if {@code bridge} names a class of another mod that isn't there. */
    public static void verify(String bridge) {
        ClassLoader loader = BridgeCheck.class.getClassLoader();
        String path = bridge.replace('.', '/') + ".class";
        try (InputStream in = loader.getResourceAsStream(path)) {
            if (in == null) return;
            ClassReader reader = new ClassReader(in);
            char[] buffer = new char[reader.getMaxStringLength()];
            for (int i = 1; i < reader.getItemCount(); i++) {
                int at = reader.getItem(i);
                if (at == 0 || reader.readByte(at - 1) != 7) continue; // 7 = a class
                String name = reader.readUTF8(at, buffer);
                if (name == null || name.startsWith("[") || name.startsWith("java") || name.startsWith("net/minecraft")
                        || name.startsWith("com/mojang") || name.startsWith("com/kittytalents")) continue;
                try {
                    Class.forName(name.replace('/', '.'), false, loader);
                } catch (ClassNotFoundException e) {
                    throw new NoClassDefFoundError(name + " (this version of the other mod no longer has it)");
                }
            }
        } catch (IOException e) {
            // Can't read our own class: let the bridge try.
        }
    }
}
