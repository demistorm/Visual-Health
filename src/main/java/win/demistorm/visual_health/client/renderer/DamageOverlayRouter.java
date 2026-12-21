package win.demistorm.visual_health.client.renderer;

import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import win.demistorm.visual_health.client.DamageRenderCheck;
import win.demistorm.visual_health.client.compat.PhysicsModBridge;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;
import win.demistorm.visual_health.client.entitymappings.DamageType;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.texture.SkinTextureReader;
import win.demistorm.visual_health.client.texture.TextureFilter;
import win.demistorm.visual_health.client.texture.TextureLocator;
import win.demistorm.visual_health.client.texture.WoundTextureGenerator;

// Decides which damage overlay an entity recieves
public final class DamageOverlayRouter {

    public enum Kind {
        EMISSIVE,
        FALLBACK,
        DRAGON
    }

    public record Route(LivingEntity entity, int damageTier, Identifier baseTexture, Kind kind) {
        public boolean emissive() {
            return kind != Kind.FALLBACK;
        }

        public Identifier woundTexture() {
            WoundTextureGenerator.Builder builder = WoundTextureGenerator.builder()
                    .entity(entity)
                    .damageTier(damageTier)
                    .texture(baseTexture)
                    .transparent();
            Identifier texture = switch (kind) {
                case EMISSIVE -> builder.category("weapons").stampFilter(type -> type != DamageType.GENERIC).generate();
                case FALLBACK -> builder.category("fallback").generate();
                case DRAGON -> builder.category("weapons").stampFilter(type -> type != DamageType.GENERIC)
                        .densityMultiplier(1.0f / 3.0f).generate();
            };
            return texture != null ? texture : FALLBACK_TEXTURE;
        }
    }

    private DamageOverlayRouter() {
    }

    public static final Identifier DRAGON_TEXTURE = Identifier.withDefaultNamespace("textures/entity/enderdragon/dragon.png");

    private static final Identifier FALLBACK_TEXTURE = Identifier.fromNamespaceAndPath("visualhealth", "damage/generic/generic1.png");

    public static Route route(LivingEntity entity) {
        if (!DamageRenderCheck.isWithinRenderDistance(entity)) return null;
        if (!DamageRenderCheck.shouldRender(entity, DamageRenderCheck.ALL)) return null;
        if (PhysicsModBridge.getCapturingEntity() != null) return null;

        EntityDamageColors.DamageOverride override = EntityDamageColors.getOverride(entity.getType());

        int damageTier = EntityHealthTracker.getDamageTier(entity.getId());
        if (damageTier == 0) return null;

        boolean emissive = override != null && override.isEmissive();
        if (emissive && !EntityHealthTracker.hasWeaponTiers(entity.getId(), damageTier)) return null;

        Identifier baseTexture = TextureLocator.getEntityTexture(entity);
        if (baseTexture == null) return null;

        if (emissive) return new Route(entity, damageTier, baseTexture, Kind.EMISSIVE);
        if (SkinTextureReader.canRead(baseTexture) && !TextureFilter.shouldSkipTexture(baseTexture)) return null;
        return new Route(entity, damageTier, baseTexture, Kind.FALLBACK);
    }

    public static Route routeDragon(EnderDragon dragon, boolean dying) {
        if (dying) return null;
        if (!DamageRenderCheck.isWithinRenderDistance(dragon)) return null;
        if (!DamageRenderCheck.shouldRender(dragon, DamageRenderCheck.ALL)) return null;

        int damageTier = EntityHealthTracker.getDamageTier(dragon.getId());
        if (damageTier == 0) return null;
        if (!EntityHealthTracker.hasWeaponTiers(dragon.getId(), damageTier)) return null;

        return new Route(dragon, damageTier, DRAGON_TEXTURE, Kind.DRAGON);
    }
}
