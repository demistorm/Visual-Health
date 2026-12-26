package win.demistorm.visual_health.client.texture;

import net.minecraft.resources.Identifier;

public final class TextureFilter {

    private TextureFilter() {
    }

    // Textures that don't get wounds (applies to both backends)
    public static boolean shouldSkipTexture(Identifier texture) {
        String path = texture.getPath();

        TextureFilterOverrides.Verdict override = TextureFilterOverrides.lookup(texture.getNamespace(), path);
        if (override == TextureFilterOverrides.Verdict.STAMP) return false;
        if (override == TextureFilterOverrides.Verdict.SKIP) return true;

          // Armor was filtered  on 1.20.1/1.21.1. This will be renabled by config when armor damage is added later
//        if (path.contains("armor") && (path.contains("leather") || path.contains("chain") ||
//                path.contains("iron") || path.contains("gold") || path.contains("diamond") ||
//                path.contains("netherite"))) {
//            return true;
//        }
//
//        if (path.contains("/models/armor/")) return true;

        if (path.contains("/cape")) return true;
        if (path.endsWith("/cape.png")) return true;
        if (path.startsWith("capes/") || path.startsWith("elytra/")) return true;

        if (path.contains("glint")) return true;

        if (path.contains("/block/") || path.contains("/item/")) return true;

        if (path.contains("particle")) return true;

        if (path.contains("/environment/") || path.contains("/misc/")) return true;

        if (path.startsWith("textures/atlas/")) return true;

        if (path.startsWith("textures/cosmetics/")) return true;

        if (path.startsWith("masked_skins/")) return true;

        if (path.startsWith("default/")) return true;

        if (texture.getNamespace().equals("tacz")) return true;

        if (texture.getNamespace().equals("epicfight") && path.contains("/gui/")) return true;

        if (texture.getNamespace().equals("etf_skin")) return true;

        if (texture.getNamespace().equals("visualhealth")
                && (path.startsWith("dynamic/") || path.startsWith("damage/"))) {
            return true;
        }

        return false;
    }
}
