package win.demistorm.visual_health.client.compat;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
//? if >=26.2
//import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.damagestate.TintCalculator;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.texture.TextureFilter;
import win.demistorm.visual_health.client.texture.WoundTextureGenerator;

import java.util.UUID;

public final class RagdollCompat {

    private RagdollCompat() {
    }

    public record Source(EntityType<?> type, UUID uuid, String name, int trackerId, LivingEntity entity) {
    }

    private static final ThreadLocal<Source> SOURCE = new ThreadLocal<>();

    public static void beginMob(EntityType<?> type, UUID uuid, String name, int trackerId) {
        SOURCE.set(new Source(type, uuid, name, trackerId, null));
    }

    public static void beginPlayer(Player player) {
        SOURCE.set(new Source(EntityType.PLAYER, player.getUUID(), null, player.getId(), player));
    }

    public static void end() {
        SOURCE.remove();
    }

    public static boolean isActive() {
        return SOURCE.get() != null;
    }

    public static Identifier swapTexture(Identifier texture) {
        Source source = SOURCE.get();
        if (source == null) return null;

        try {
            return composite(source, texture);
        } catch (Exception e) {
            VisualHealth.LOGGER.error("Failed to swap ragdoll texture {}: {}", texture, e.getMessage(), e);
            return null;
        }
    }

    private static Identifier composite(Source source, Identifier texture) {
        if (TextureFilter.shouldSkipTexture(texture)) return null;
        if (!ConfigHelper.INSTANCE.drawOnOptifineEmissives && texture.getPath().endsWith("_e.png")) return null;

        LivingEntity entity = source.entity();
        if (entity != null) {
            if (!DamageRenderCheck.shouldRender(entity, DamageRenderCheck.DamageCheck.OVERRIDES, DamageRenderCheck.DamageCheck.CONFIG)) return null;
        } else {
            if (EntityDamageColors.isDisabled(source.type(), source.uuid(), source.name())) return null;
            if (!DamageRenderCheck.configAllows(source.type(), isVillager(source.type()))) return null;
        }

        int tier = EntityHealthTracker.getDamageTier(source.trackerId());
        if (tier == 0) return null;

        EntityDamageColors.DamageOverride override = entity != null
                ? EntityDamageColors.getOverride(entity)
                : EntityDamageColors.getOverride(source.type(), source.uuid(), source.name());
        int weaponTint = entity != null
                ? TintCalculator.getWeaponTint(entity)
                : TintCalculator.getWeaponTint(override);

        return WoundTextureGenerator.builder()
                .category("composite")
                .ownerId("e" + source.trackerId())
                .damageTier(tier)
                .damageTypes(WoundTextureGenerator.buildDamageTypesFromTracker(source.trackerId(), tier))
                .seed(source.uuid().getLeastSignificantBits())
                .texture(texture)
                .composite()
                .tint(type -> TintCalculator.getTintForDamageType(type, weaponTint))
                .opacityMultiplier(EntityDamageColors.opacityOf(override))
                .generate();
    }

    private static boolean isVillager(EntityType<?> type) {
        return type == EntityType.VILLAGER || type == EntityType.WANDERING_TRADER;
    }
}
