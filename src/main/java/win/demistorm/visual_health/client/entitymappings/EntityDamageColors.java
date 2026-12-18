package win.demistorm.visual_health.client.entitymappings;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import static net.minecraft.world.entity.EntityType.*;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.texture.TintUtils;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

public class EntityDamageColors {

    public record DamageOverride(int tintColor, boolean isEmissive) {
    }

    private static final Map<EntityType<?>, DamageOverride> OVERRIDE_MAP = new HashMap<>();
    private static final Map<EntityType<?>, DamageOverride> USER_OVERRIDE_MAP = new HashMap<>();
    private static final Set<EntityType<?>> DISABLED_OVERRIDE_SET = new HashSet<>();

    private static final Map<String, Integer> PRESET_COLORS = Map.of(
            "RED", TintUtils.argb(0xFF, 0x9F, 0x00, 0x00),
            "BLACK", TintUtils.argb(0xFF, 0x00, 0x00, 0x00),
            "WHITE", TintUtils.argb(0xFF, 0xFF, 0xFF, 0xFF)
    );

    static {
        OC(CREEPER, "204020", false);
        OC(ENDERMAN, "D080FF", true);
        OC(ZOMBIE, "863B22", false);
        OC(SKELETON, "776E65", false);
        OC(STRAY, "776E65", false);
        OC(WITHER_SKELETON, "776E65", false);
        OC(WITHER, "776E65", false);
        OC(SKELETON_HORSE, "776E65", false);
        OC(SPIDER, "C4D3FF", false);
        OC(CAVE_SPIDER, "C4D3FF", false);
        OC(HUSK, "863B22", false);
        OC(ZOMBIE_HORSE, "863B22", false);
        //? if >=1.21.11 {
        OC(ZOMBIE_NAUTILUS, "863B22", false);
        //?}
        OC(ZOMBIE_VILLAGER, "863B22", false);
        OC(SQUID, "2323c1", false);
        OC(GLOW_SQUID, "00cdcd", false);
        OC(STRIDER, "e6e600", false);
        //? if >=1.21.11 {
        OC(CAMEL_HUSK, "863B22", false);
        OC(NAUTILUS, "2323c1", false);
        //?}
        OC(PUFFERFISH, "ffffb7", false);
        //? if >=1.21.11 {
        OC(ZOMBIE_NAUTILUS, "467f70", false);
        //?}
        OC(ZOMBIFIED_PIGLIN, "863B22", false);
        //? if >=1.20.5 {
        OC(BOGGED, "776E65", false);
        OC(BREEZE, "c2c2c2", false);
        //?}
        //? if >=1.21.4 {
        OC(CREAKING, "ff6b1a", false);
        //?}
        OC(GUARDIAN, "2323c1", false);
        OC(ELDER_GUARDIAN, "2323c1", false);
        OC(MAGMA_CUBE, "8d2f00", false);
        //? if >=1.21.11 {
        OC(PARCHED, "c2c2c2", false);
        //?}
        OC(SHULKER, "ae6984", false);
        OC(SLIME, "9db45f", false);
        OC(WARDEN, "008388", false);
        OC(ENDER_DRAGON, "D080FF", true);

        VisualHealth.LOGGER.info("Loaded {} entity damage overrides", OVERRIDE_MAP.size());
    }

    private static void OC(EntityType<?> entityType, String colorHex, boolean isEmissive) {
        int rgb = Integer.parseInt(colorHex, 16);
        int color = TintUtils.argb(0xFF, (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        OVERRIDE_MAP.put(entityType, new DamageOverride(color, isEmissive));
    }

    public static boolean isDisabled(EntityType<?> entityType) {
        return DISABLED_OVERRIDE_SET.contains(entityType);
    }

    public static DamageOverride getOverride(EntityType<?> entityType) {
        DamageOverride user = USER_OVERRIDE_MAP.get(entityType);
        if (user != null) return user;
        return OVERRIDE_MAP.get(entityType);
    }

    public static DamageOverride getHardcodedOverride(String entityId) {
        try {
            Identifier id = Identifier.tryParse(entityId);
            if (id == null) return null;
            //? if <1.21.11 {
            /*EntityType<?> legacyType = BuiltInRegistries.ENTITY_TYPE.get(id);
            if (legacyType == null) return null;
            return OVERRIDE_MAP.get(legacyType);
            *///?} else {
            Optional<Holder.Reference<EntityType<?>>> holder = BuiltInRegistries.ENTITY_TYPE.get(id);
            if (holder.isEmpty()) return null;
            return OVERRIDE_MAP.get(holder.get().value());
            //?}
        } catch (Exception e) {
            return null;
        }
    }

    public static String toHexString(DamageOverride override) {
        int tint = override.tintColor();
        return String.format("%06X", (TintUtils.red(tint) << 16) | (TintUtils.green(tint) << 8) | TintUtils.blue(tint));
    }

    public static boolean isValidEntityId(String id) {
        try {
            Identifier rl = Identifier.tryParse(id);
            return BuiltInRegistries.ENTITY_TYPE.containsKey(rl);
        } catch (Exception e) {
            return false;
        }
    }

    public static String normalizeEntityId(String id) {
        return Objects.requireNonNull(Identifier.tryParse(id)).toString();
    }

    public static void applyUserOverrides(Map<String, String> overrides) {
        USER_OVERRIDE_MAP.clear();
        DISABLED_OVERRIDE_SET.clear();
        for (Map.Entry<String, String> entry : overrides.entrySet()) {
            EntityType<?> entityType;
            //? if <1.21.11 {
            /*try {
                entityType = BuiltInRegistries.ENTITY_TYPE.get(Identifier.tryParse(entry.getKey()));
            } catch (Exception e) {
                VisualHealth.LOGGER.warn("Invalid entity type '{}' in color overrides, skipping", entry.getKey());
                continue;
            }
            if (entityType == null) {
                VisualHealth.LOGGER.warn("Unknown entity type '{}' in color overrides, skipping", entry.getKey());
                continue;
            }
            *///?} else {
            try {
                Optional<Holder.Reference<EntityType<?>>> holder = BuiltInRegistries.ENTITY_TYPE.get(Identifier.tryParse(entry.getKey()));
                if (holder.isEmpty()) {
                    VisualHealth.LOGGER.warn("Unknown entity type '{}' in color overrides, skipping", entry.getKey());
                    continue;
                }
                entityType = holder.get().value();
            } catch (Exception e) {
                VisualHealth.LOGGER.warn("Invalid entity type '{}' in color overrides, skipping", entry.getKey());
                continue;
            }
            //?}
            String value = entry.getValue();
            if ("DISABLED".equals(value)) {
                DISABLED_OVERRIDE_SET.add(entityType);
                continue;
            }
            DamageOverride override = parseOverride(value);
            if (override != null) {
                USER_OVERRIDE_MAP.put(entityType, override);
            } else {
                VisualHealth.LOGGER.warn("Invalid color override '{}' for entity '{}', skipping", value, entry.getKey());
            }
        }
        VisualHealth.LOGGER.info("Applied {} color overrides, {} disabled entities", USER_OVERRIDE_MAP.size(), DISABLED_OVERRIDE_SET.size());
    }

    public static DamageOverride parseOverride(String value) {
        Integer preset = PRESET_COLORS.get(value);
        if (preset != null) {
            return new DamageOverride(preset, false);
        }
        if (value.startsWith("CUSTOM:")) {
            return parseHex(value.substring(7), false);
        }
        if (value.startsWith("EMISSIVE:")) {
            return parseHex(value.substring(9), true);
        }
        return null;
    }

    private static DamageOverride parseHex(String hex, boolean emissive) {
        if (hex.length() != 6) return null;
        try {
            int rgb = Integer.parseInt(hex, 16);
            int color = TintUtils.argb(0xFF, (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            return new DamageOverride(color, emissive);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
