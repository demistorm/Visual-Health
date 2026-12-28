package win.demistorm.visual_health.client.entitymappings;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import static net.minecraft.world.entity.EntityType.*;
import net.minecraft.world.entity.LivingEntity;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.texture.TintUtils;
import org.jetbrains.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

public class EntityDamageColors {

    public record DamageOverride(int tintColor, boolean isEmissive, float opacity) {
        DamageOverride(int tintColor, boolean isEmissive) {
            this(tintColor, isEmissive, 1.0f);
        }
    }

    static final DamageOverride DISABLED = new DamageOverride(0, false);

    private static final Map<EntityType<?>, DamageOverride> OVERRIDE_MAP = new HashMap<>();
    private static volatile OverrideResolver userOverrides = OverrideResolver.empty();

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

    public static boolean isDisabled(LivingEntity entity) {
        return userOverrides.resolve(entity) == DISABLED;
    }

    public static boolean isDisabled(EntityType<?> entityType, UUID uuid) {
        return userOverrides.resolve(entityType, uuid) == DISABLED;
    }

    public static boolean isDisabled(EntityType<?> entityType, UUID uuid, String name) {
        return userOverrides.resolve(entityType, uuid, name) == DISABLED;
    }

    public static DamageOverride getOverride(LivingEntity entity) {
        DamageOverride user = userOverrides.resolve(entity);
        if (user != null && user != DISABLED) return user;
        return OVERRIDE_MAP.get(entity.getType());
    }

    public static DamageOverride getOverride(EntityType<?> entityType, UUID uuid) {
        DamageOverride user = userOverrides.resolve(entityType, uuid);
        if (user != null && user != DISABLED) return user;
        return OVERRIDE_MAP.get(entityType);
    }

    public static DamageOverride getOverride(EntityType<?> entityType, UUID uuid, String name) {
        DamageOverride user = userOverrides.resolve(entityType, uuid, name);
        if (user != null && user != DISABLED) return user;
        return OVERRIDE_MAP.get(entityType);
    }

    public static DamageOverride getHardcodedOverride(String entityId) {
        EntityType<?> type = entityType(Identifier.tryParse(entityId));
        return type != null ? OVERRIDE_MAP.get(type) : null;
    }

    public static float opacityOf(@Nullable DamageOverride override) {
        return override != null ? override.opacity() : 1.0f;
    }

    public static String toHexString(DamageOverride override) {
        int tint = override.tintColor();
        return String.format("%06X", (TintUtils.red(tint) << 16) | (TintUtils.green(tint) << 8) | TintUtils.blue(tint));
    }

    public static String checkTarget(OverrideTarget target) {
        return addTarget(new OverrideResolver.Builder(), target, new DamageOverride(0, false));
    }

    public static void applyUserOverrides(Map<String, String> overrides) {
        OverrideResolver.Builder builder = new OverrideResolver.Builder();
        int applied = 0;
        int disabled = 0;
        for (Map.Entry<String, String> entry : overrides.entrySet()) {
            OverrideTarget target = OverrideTarget.parse(entry.getKey());
            if (!target.valid()) {
                VisualHealth.LOGGER.warn("{} in color overrides: '{}', skipping", target.error(), entry.getKey());
                continue;
            }
            OverrideValue value = OverrideValue.parse(entry.getValue());
            DamageOverride override = value.valid() ? parseOverride(value) : null;
            if (override == null) {
                VisualHealth.LOGGER.warn("Invalid color override '{}' for '{}', skipping", entry.getValue(), entry.getKey());
                continue;
            }
            String error = addTarget(builder, target, override);
            if (error != null) {
                VisualHealth.LOGGER.warn("{} in color overrides: '{}', skipping", error, entry.getKey());
                continue;
            }
            applied++;
            if (override == DISABLED) disabled++;
        }
        userOverrides = builder.build();
        VisualHealth.LOGGER.info("Applied {} color overrides, {} disabled entities", applied, disabled);
    }

    private static String addTarget(OverrideResolver.Builder builder, OverrideTarget target, DamageOverride override) {
        return switch (target.kind()) {
            case UUID -> addUuid(builder, target, override);
            case NAME -> addName(builder, target, override);
            case TAG -> addTag(builder, target, override);
            case TYPE -> addType(builder, target, override);
        };
    }

    private static String addUuid(OverrideResolver.Builder builder, OverrideTarget target, DamageOverride override) {
        builder.uuid(UUID.fromString(target.value()), override);
        return null;
    }

    private static String addName(OverrideResolver.Builder builder, OverrideTarget target, DamageOverride override) {
        if (target.glob()) {
            builder.nameGlob(target.pattern(), override);
        } else {
            builder.name(target.value(), override);
        }
        return null;
    }

    private static String addTag(OverrideResolver.Builder builder, OverrideTarget target, DamageOverride override) {
        Identifier id = Identifier.tryParse(target.value());
        if (id == null) return "Invalid tag";
        builder.tag(TagKey.create(Registries.ENTITY_TYPE, id), override);
        return null;
    }

    private static String addType(OverrideResolver.Builder builder, OverrideTarget target, DamageOverride override) {
        if (!target.glob()) {
            Identifier id = Identifier.tryParse(target.value());
            EntityType<?> type = entityType(id);
            if (type == null) return id == null ? "Invalid entity id" : "Unknown entity type";
            builder.type(type, override);
            return null;
        }
        Pattern pattern = target.pattern();
        int matches = 0;
        for (Identifier id : BuiltInRegistries.ENTITY_TYPE.keySet()) {
            if (!pattern.matcher(id.toString()).matches()) continue;
            EntityType<?> type = entityType(id);
            if (type == null) continue;
            builder.globType(type, override);
            matches++;
        }
        return matches == 0 ? "Matches no entity type" : null;
    }

    private static EntityType<?> entityType(Identifier id) {
        if (id == null) return null;
        //? if <1.21.11 {
        /*return BuiltInRegistries.ENTITY_TYPE.get(id);
        *///?} else {
        Optional<Holder.Reference<EntityType<?>>> holder = BuiltInRegistries.ENTITY_TYPE.get(id);
        return holder.map(Holder.Reference::value).orElse(null);
        //?}
    }

    private static DamageOverride parseOverride(OverrideValue value) {
        if (value.mode().equals("DISABLED")) return DISABLED;
        Integer preset = PRESET_COLORS.get(value.mode());
        if (preset != null) {
            return new DamageOverride(preset, false, value.opacity() / 100f);
        }
        if (value.hex() != null) {
            return parseHex(value.hex(), value.mode().equals("EMISSIVE"), value.opacity() / 100f);
        }
        return null;
    }

    private static DamageOverride parseHex(String hex, boolean emissive, float opacity) {
        if (hex.length() != 6) return null;
        try {
            int rgb = Integer.parseInt(hex, 16);
            int color = TintUtils.argb(0xFF, (rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
            return new DamageOverride(color, emissive, opacity);
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
