package win.demistorm.visual_health.client.entitymappings;

import win.demistorm.visual_health.VisualHealth;

import java.util.LinkedHashMap;
import java.util.Map;

public final class DamageTypeOverrides {

    private DamageTypeOverrides() {
    }

    private static volatile DamageType[] table = identityTable();

    public static Map<String, String> defaults() {
        Map<String, String> overrides = new LinkedHashMap<>();
        for (DamageType type : DamageType.values()) {
            overrides.put(type.getFolderName(), type.getFolderName());
        }
        return overrides;
    }

    public static Map<String, String> normalize(Map<String, String> overrides) {
        Map<String, String> normalized = defaults();
        if (overrides == null) return normalized;
        for (Map.Entry<String, String> entry : overrides.entrySet()) {
            DamageType source = DamageType.byName(entry.getKey());
            if (source == null) {
                VisualHealth.LOGGER.warn("Unknown damage type '{}' in damageTypeOverrides, removing", entry.getKey());
                continue;
            }
            DamageType target = DamageType.byName(entry.getValue());
            if (target == null) {
                VisualHealth.LOGGER.warn("Invalid damage type override '{}' for '{}', using {}",
                        entry.getValue(), entry.getKey(), source.getFolderName());
                continue;
            }
            normalized.put(source.getFolderName(), target.getFolderName());
        }
        return normalized;
    }

    public static void apply(Map<String, String> overrides) {
        DamageType[] next = identityTable();
        int remapped = 0;
        if (overrides != null) {
            for (DamageType type : DamageType.values()) {
                DamageType target = DamageType.byName(overrides.get(type.getFolderName()));
                if (target == null) continue;
                next[type.ordinal()] = target;
                if (target != type) remapped++;
            }
        }
        table = next;
        VisualHealth.LOGGER.info("Applied damage type overrides, {} of {} types remapped", remapped, next.length);
    }

    public static DamageType resolve(DamageType detected) {
        return table[detected.ordinal()];
    }

    public static DamageType of(Map<String, String> overrides, DamageType source) {
        DamageType target = overrides == null ? null : DamageType.byName(overrides.get(source.getFolderName()));
        return target != null ? target : source;
    }

    private static DamageType[] identityTable() {
        DamageType[] types = DamageType.values();
        DamageType[] result = new DamageType[types.length];
        for (DamageType type : types) {
            result[type.ordinal()] = type;
        }
        return result;
    }
}
