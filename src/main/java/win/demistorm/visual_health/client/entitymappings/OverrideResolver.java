package win.demistorm.visual_health.client.entitymappings;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors.DamageOverride;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;
import java.util.regex.Pattern;

final class OverrideResolver {

    private static final OverrideResolver EMPTY = new OverrideResolver(Map.of(), Map.of(), List.of(), Map.of(), List.of(), Map.of());

    private final Map<UUID, DamageOverride> uuids;
    private final Map<String, DamageOverride> names;
    private final List<NameGlob> nameGlobs;
    private final Map<EntityType<?>, DamageOverride> types;
    private final List<TagRule> tags;
    private final Map<EntityType<?>, DamageOverride> globTypes;
    private final boolean hasNames;

    private OverrideResolver(Map<UUID, DamageOverride> uuids, Map<String, DamageOverride> names, List<NameGlob> nameGlobs,
                             Map<EntityType<?>, DamageOverride> types, List<TagRule> tags, Map<EntityType<?>, DamageOverride> globTypes) {
        this.uuids = uuids;
        this.names = names;
        this.nameGlobs = nameGlobs;
        this.types = types;
        this.tags = tags;
        this.globTypes = globTypes;
        this.hasNames = !names.isEmpty() || !nameGlobs.isEmpty();
    }

    static OverrideResolver empty() {
        return EMPTY;
    }

    DamageOverride resolve(LivingEntity entity) {
        return resolve(entity.getType(), entity.getUUID(), hasNames ? nameOf(entity) : null);
    }

    DamageOverride resolve(EntityType<?> type, UUID uuid) {
        return resolve(type, uuid, null);
    }

    private DamageOverride resolve(EntityType<?> type, UUID uuid, String name) {
        DamageOverride hit;
        if (uuid != null && !uuids.isEmpty()) {
            hit = uuids.get(uuid);
            if (hit != null) return hit;
        }
        if (name != null) {
            hit = names.get(name);
            if (hit != null) return hit;
            for (int i = 0; i < nameGlobs.size(); i++) {
                NameGlob glob = nameGlobs.get(i);
                if (glob.pattern().matcher(name).matches()) return glob.override();
            }
        }
        hit = types.get(type);
        if (hit != null) return hit;
        for (int i = 0; i < tags.size(); i++) {
            TagRule rule = tags.get(i);
            if (BuiltInRegistries.ENTITY_TYPE.wrapAsHolder(type).is(rule.tag())) return rule.override();
        }
        return globTypes.get(type);
    }

    private static String nameOf(LivingEntity entity) {
        if (entity.hasCustomName()) {
            return entity.getCustomName().getString();
        }
        return entity instanceof Player ? entity.getName().getString() : null;
    }

    private record NameGlob(Pattern pattern, DamageOverride override) {
    }

    private record TagRule(TagKey<EntityType<?>> tag, DamageOverride override) {
    }

    static final class Builder {
        private final Map<UUID, DamageOverride> uuids = new HashMap<>();
        private final Map<String, DamageOverride> names = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        private final List<NameGlob> nameGlobs = new ArrayList<>();
        private final Map<EntityType<?>, DamageOverride> types = new HashMap<>();
        private final List<TagRule> tags = new ArrayList<>();
        private final Map<EntityType<?>, DamageOverride> globTypes = new HashMap<>();

        void uuid(UUID id, DamageOverride override) {
            uuids.put(id, override);
        }

        void name(String name, DamageOverride override) {
            names.put(name, override);
        }

        void nameGlob(Pattern pattern, DamageOverride override) {
            nameGlobs.add(new NameGlob(pattern, override));
        }

        void type(EntityType<?> type, DamageOverride override) {
            types.put(type, override);
        }

        void globType(EntityType<?> type, DamageOverride override) {
            globTypes.putIfAbsent(type, override);
        }

        void tag(TagKey<EntityType<?>> tag, DamageOverride override) {
            tags.add(new TagRule(tag, override));
        }

        OverrideResolver build() {
            return new OverrideResolver(Map.copyOf(uuids), names, List.copyOf(nameGlobs), Map.copyOf(types), List.copyOf(tags), Map.copyOf(globTypes));
        }
    }
}
