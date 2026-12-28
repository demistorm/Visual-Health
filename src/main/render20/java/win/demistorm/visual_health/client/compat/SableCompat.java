package win.demistorm.visual_health.client.compat;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import dev.leo.sableplayerragdoll.block.entity.RagdollPartBlockEntity;
import dev.leo.sableplayerragdoll.mob.block.entity.MobRagdollPartBlockEntity;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.damagestate.EntityHealthTracker;

import java.util.UUID;

public final class SableCompat {

    private SableCompat() {
    }

    public static void beginMob(MobRagdollPartBlockEntity blockEntity) {
        end();
        try {
            ResourceLocation typeId = blockEntity.entityType();
            EntityType<?> type = typeId == null ? null : BuiltInRegistries.ENTITY_TYPE.get(typeId);
            if (type == null) return;

            CompoundTag variantData = blockEntity.variantData();
            UUID uuid = blockEntity.sourceEntityId();
            if (uuid == null && variantData != null && variantData.hasUUID("UUID")) {
                uuid = variantData.getUUID("UUID");
            }
            if (uuid == null) return;

            int trackerId = EntityHealthTracker.entityId(uuid);
            if (trackerId < 0) trackerId = sableTrackerId(blockEntity.sourceEntityNetworkId(), uuid);
            if (trackerId < 0) return;

            updateSource(trackerId, type);
            RagdollCompat.beginMob(type, uuid, customName(variantData), trackerId);
        } catch (Exception | LinkageError e) {
            VisualHealth.LOGGER.error("Failed to read Sable ragdoll part: {}", e.getMessage(), e);
        }
    }

    public static void beginPlayer(RagdollPartBlockEntity blockEntity) {
        end();
        try {
            UUID uuid = blockEntity.skinProfile().getId();
            if (blockEntity.isCorpse()) {
                CorpseCompat.setCorpseContext(uuid);
                return;
            }

            ClientLevel level = Minecraft.getInstance().level;
            Player player = level == null ? null : level.getPlayerByUUID(uuid);
            if (player == null || player.isRemoved()) return;

            EntityHealthTracker.updateEntityDamageTier(player);
            RagdollCompat.beginPlayer(player);
        } catch (Exception | LinkageError e) {
            VisualHealth.LOGGER.error("Failed to read Sable ragdoll part: {}", e.getMessage(), e);
        }
    }

    public static void end() {
        RagdollCompat.end();
        CorpseCompat.clearCorpseContext();
    }

    private static int sableTrackerId(int networkId, UUID uuid) {
        ClientLevel level = Minecraft.getInstance().level;
        if (networkId < 0 || level == null) return -1;
        return level.getEntity(networkId) instanceof LivingEntity source && source.getUUID().equals(uuid) ? networkId : -1;
    }

    private static void updateSource(int trackerId, EntityType<?> type) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        if (level.getEntity(trackerId) instanceof LivingEntity source && source.isAlive() && source.getType() == type) {
            EntityHealthTracker.updateEntityDamageTier(source);
        }
    }

    private static String customName(CompoundTag variantData) {
        if (variantData == null || !variantData.contains("CustomName", 8)) return null;
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return null;

        String nameJson = variantData.getString("CustomName");
        if (nameJson.isBlank()) return null;
        try {
            Component name = Component.Serializer.fromJson(nameJson, level.registryAccess());
            return name != null ? name.getString() : null;
        } catch (Exception e) {
            return null;
        }
    }
}
