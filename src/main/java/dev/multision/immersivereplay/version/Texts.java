package dev.multision.immersivereplay.version;

import net.minecraft.network.chat.Component;

/** Chat text construction: {@code Component.literal} since Minecraft 1.19; older versions replace this file. */
public final class Texts {
    private Texts() {}

    public static Component literal(String text) {
        return Component.literal(text);
    }
}
