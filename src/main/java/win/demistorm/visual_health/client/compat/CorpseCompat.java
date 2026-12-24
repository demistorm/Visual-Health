package win.demistorm.visual_health.client.compat;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
//? if <26.2 {
import net.minecraft.world.entity.EntityType;
//?} else {
/*import net.minecraft.world.entity.EntityTypes;
*///?}
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.damagestate.TintCalculator;
import win.demistorm.visual_health.client.entitymappings.DamageType;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.texture.SkinColorSampler;
import win.demistorm.visual_health.client.texture.TextureFilter;
import win.demistorm.visual_health.client.texture.TintUtils;
import win.demistorm.visual_health.client.texture.WoundTextureGenerator;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.UUID;

public final class CorpseCompat {

    private static final DamageType[] WEIGHTED_TYPES = {
            DamageType.SWORD, DamageType.SWORD, DamageType.SWORD,
            DamageType.SWORD, DamageType.SWORD, DamageType.SWORD,
            DamageType.AXE, DamageType.AXE,
            DamageType.GENERIC, DamageType.GENERIC
    };

    // Newer Corpse renders a DummyPlayer (older versions remder a CorpseEntity)
    private static final List<Class<?>> CORPSE_ENTITY_CLASSES = new ArrayList<>();

    static {
        for (String className : List.of(
                "de.maxhenkel.corpse.entities.DummyPlayer",
                "de.maxhenkel.corpse.entities.CorpseEntity")) {
            try {
                CORPSE_ENTITY_CLASSES.add(Class.forName(className));
            } catch (ClassNotFoundException ignored) {
            }
        }
        if (!CORPSE_ENTITY_CLASSES.isEmpty()) {
            VisualHealth.LOGGER.info("Corpse mod detected, corpse damage rendering enabled");
        }
    }

    private CorpseCompat() {
    }

    private static final ThreadLocal<UUID> CORPSE_UUID = new ThreadLocal<>();

    public static boolean isDummyPlayer(LivingEntity entity) {
        return isCorpseEntity(entity);
    }

    public static boolean isCorpseEntity(Entity entity) {
        for (Class<?> corpseClass : CORPSE_ENTITY_CLASSES) {
            if (corpseClass.isInstance(entity)) return true;
        }
        return false;
    }

    public static void setCorpseContext(UUID uuid) {
        CORPSE_UUID.set(uuid);
    }

    public static void clearCorpseContext() {
        CORPSE_UUID.remove();
    }

    public static boolean isCorpseActive() {
        return CORPSE_UUID.get() != null;
    }

    public static UUID activeCorpseUUID() {
        return CORPSE_UUID.get();
    }

    public static Identifier swapCorpseTexture(Identifier texture) {
        if (!isCorpseActive()) return null;
        if (!DamageRenderCheck.shouldRenderCorpseDamage()) return null;
        if (!isPlayerSkin(texture)) return null;
        if (TextureFilter.shouldSkipTexture(texture)) return null;
        if (!ConfigHelper.INSTANCE.drawOnOptifineEmissives && texture.getPath().endsWith("_e.png")) return null;

        try {
            UUID corpseUUID = CORPSE_UUID.get();
            Identifier replacement = generateCorpseTexture(corpseUUID, texture);

            if (replacement != null) {
                VisualHealth.LOGGER.debug("Corpse swap: {} -> {} for corpse {}", texture, replacement, corpseUUID);
                return replacement;
            }
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to swap corpse texture: {}", e.getMessage(), e);
        }

        return null;
    }

    private static boolean isPlayerSkin(Identifier texture) {
        return "minecraft".equals(texture.getNamespace()) && texture.getPath().startsWith("skins/");
    }

    private static int getTintForPlayerCorpse(DamageType damageType, Identifier skinTexture, UUID corpseUUID) {
        int weaponTint = getPlayerCorpseWeaponTint(skinTexture, corpseUUID);

        if (damageType == DamageType.GENERIC) {
            return TintUtils.blendColors(weaponTint, TintCalculator.BRUISE_BROWN, TintCalculator.BRUISE_BLEND_RATIO);
        }

        return weaponTint;
    }

    private static int getPlayerCorpseWeaponTint(Identifier skinTexture, UUID corpseUUID) {
        EntityDamageColors.DamageOverride override = EntityDamageColors.getOverride(EntityType.PLAYER, corpseUUID);
        if (override != null) {
            return override.tintColor();
        }

        if (ConfigHelper.INSTANCE.playerSampledDamage) {
            return SkinColorSampler.getSampledTint(skinTexture);
        }

        return switch (ConfigHelper.INSTANCE.damageColor) {
            case RED -> TintUtils.argb(0xFF, 0x9F, 0x00, 0x00);
            case BLACK -> 0xFF000000;
            case WHITE -> 0xFFFFFFFF;
        };
    }

    private static Identifier generateCorpseTexture(UUID corpseUUID, Identifier baseTexture) {
        DamageType[] damageTypes = generateCorpseDamageTypes(corpseUUID);

        return WoundTextureGenerator.builder()
                .category("corpse")
                .ownerId("corpse:" + corpseUUID)
                .damageTier(damageTypes.length)
                .texture(baseTexture)
                .composite()
                .damageTypes(damageTypes)
                .seed(corpseUUID.getLeastSignificantBits())
                .tint(type -> getTintForPlayerCorpse(type, baseTexture, corpseUUID))
                .opacityMultiplier(EntityDamageColors.opacityOf(EntityDamageColors.getOverride(EntityType.PLAYER, corpseUUID)))
                .generate();
    }

    private static DamageType[] generateCorpseDamageTypes(UUID corpseUUID) {
        int tierCount = ConfigHelper.INSTANCE.damageTierCount;
        DamageType[] types = new DamageType[tierCount];
        Random random = new Random(corpseUUID.getLeastSignificantBits());
        for (int i = 0; i < tierCount; i++) {
            types[i] = WEIGHTED_TYPES[random.nextInt(WEIGHTED_TYPES.length)];
        }
        return types;
    }
}
