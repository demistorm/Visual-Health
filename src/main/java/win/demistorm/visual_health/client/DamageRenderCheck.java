package win.demistorm.visual_health.client;

import net.minecraft.client.Minecraft;

import net.minecraft.world.entity.EntityType;
//? if >=26.2
//import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.ConfigHelper.PlayerDamage;
import win.demistorm.visual_health.client.compat.CorpseCompat;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;

import java.util.EnumSet;

public final class DamageRenderCheck {

    public enum DamageCheck {
        OVERRIDES,
        CONFIG,
        INVISIBLE
    }

    public static final DamageCheck[] ALL = DamageCheck.values();

    private static final int RENDER_DISTANCE = 96;

    private DamageRenderCheck() {}

    public static boolean shouldRender(LivingEntity entity, DamageCheck... checks) {
        EnumSet<DamageCheck> set = checks.length == 0
                ? EnumSet.noneOf(DamageCheck.class)
                : EnumSet.of(checks[0], checks);

        if (set.contains(DamageCheck.OVERRIDES) && EntityDamageColors.isDisabled(entity)) {
            return false;
        }

        if (set.contains(DamageCheck.CONFIG)) {
            if (entity instanceof Player) return playersTakeDamage();
            if (!configAllows(entity.getType(), entity instanceof AbstractVillager)) return false;
        }

        if (set.contains(DamageCheck.INVISIBLE) && entity.isInvisible()) {
            return false;
        }

        return true;
    }

    public static boolean playersTakeDamage() {
        return ConfigHelper.INSTANCE.playerDamage != PlayerDamage.OFF;
    }

    public static boolean configAllows(EntityType<?> type, boolean villager) {
        if (ConfigHelper.INSTANCE.playerDamage == PlayerDamage.ONLY) return false;
        boolean isMonster = type.getCategory() == MobCategory.MONSTER;
        if (!isMonster && !ConfigHelper.INSTANCE.damagePassiveMobs) return false;
        if (villager && !ConfigHelper.INSTANCE.damageVillagers) return false;
        return true;
    }

    public static boolean shouldRenderCorpseDamage() {
        if (!playersTakeDamage()) return false;
        return !EntityDamageColors.isDisabled(EntityType.PLAYER, CorpseCompat.activeCorpseUUID());
    }

    public static boolean isWithinRenderDistance(LivingEntity entity) {
        return entity.distanceToSqr(Minecraft.getInstance().gameRenderer.getMainCamera().position()) <= (double) (RENDER_DISTANCE * RENDER_DISTANCE);
    }
}
