package dev.multision.immersivereplay.version;

/** Minecraft before 1.19.4 has no packet bundles. */
public final class Bundles {
    private Bundles() {}

    public static boolean isDelimiter(Object packet) {
        return false;
    }

    public static boolean isBundle(Object packet) {
        return false;
    }
}
