package win.demistorm.visual_health.client.damagestate;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.client.entitymappings.DamageType;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.texture.SkinColorSampler;
import win.demistorm.visual_health.client.texture.TintUtils;

public final class TintCalculator {

    private TintCalculator() {
    }

    public static final int BRUISE_BROWN = TintUtils.argb(0xFF, 0x50, 0x3F, 0x36);
    public static final float BRUISE_BLEND_RATIO = 0.35f;
    public static final int FALLBACK_BRUISE_COLOR = TintUtils.argb(0xFF, 0x50, 0x3F, 0x36);

    public static int getTintForDamageType(DamageType damageType, LivingEntity entity) {
        return getTintForDamageType(damageType, getWeaponTint(entity));
    }

    public static int getTintForDamageType(DamageType damageType, int weaponTint) {
        if (damageType == DamageType.GENERIC) {
            return TintUtils.blendColors(weaponTint, BRUISE_BROWN, BRUISE_BLEND_RATIO);
        }

        return weaponTint;
    }

    public static int getWeaponTint(LivingEntity entity) {
        EntityDamageColors.DamageOverride override = EntityDamageColors.getOverride(entity);
        if (override != null) {
            return override.tintColor();
        }

        if (entity instanceof Player && ConfigHelper.INSTANCE.playerSampledDamage) {
            return SkinColorSampler.getSampledTint(entity);
        }

        return configTint();
    }

    public static int getWeaponTint(EntityDamageColors.DamageOverride override) {
        if (override != null) {
            return override.tintColor();
        }

        return configTint();
    }

    public static int configTint() {
        return switch (ConfigHelper.INSTANCE.damageColor) {
            case RED -> TintUtils.argb(0xFF, 0x9F, 0x00, 0x00);
            case BLACK -> 0xFF000000;
            case WHITE -> 0xFFFFFFFF;
        };
    }
}
