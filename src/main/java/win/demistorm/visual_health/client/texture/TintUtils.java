package win.demistorm.visual_health.client.texture;

public final class TintUtils {

    private TintUtils() {
    }

    // Packs a color as NativeImage pixels (ABGR <=1.21.1)
    public static int argb(int a, int r, int g, int b) {
        //? if <=1.21.1 {
        /*return (a << 24) | (b << 16) | (g << 8) | r;
        *///?} else {
        return (a << 24) | (r << 16) | (g << 8) | b;
        //?}
    }

    public static int alpha(int color) {
        return (color >> 24) & 0xFF;
    }

    public static int red(int color) {
        //? if <=1.21.1 {
        /*return color & 0xFF;
        *///?} else {
        return (color >> 16) & 0xFF;
        //?}
    }

    public static int green(int color) {
        return (color >> 8) & 0xFF;
    }

    public static int blue(int color) {
        //? if <=1.21.1 {
        /*return (color >> 16) & 0xFF;
        *///?} else {
        return color & 0xFF;
        //?}
    }

    public static int blendColors(int color1, int color2, float ratio) {
        int r1 = red(color1);
        int g1 = green(color1);
        int b1 = blue(color1);
        int r2 = red(color2);
        int g2 = green(color2);
        int b2 = blue(color2);

        int r = Math.round(r1 * (1.0f - ratio) + r2 * ratio);
        int g = Math.round(g1 * (1.0f - ratio) + g2 * ratio);
        int b = Math.round(b1 * (1.0f - ratio) + b2 * ratio);

        return argb(0xFF, r, g, b);
    }
}
