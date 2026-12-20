package dev.multision.immersivereplay.version;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;

/** Minecraft before 1.19. */
public final class Texts {
    private Texts() {}

    public static Component literal(String text) {
        return new TextComponent(text);
    }
}
