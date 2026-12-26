package win.demistorm.visual_health.client.texture;

import win.demistorm.visual_health.VisualHealth;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class TextureFilterOverrides {

    private TextureFilterOverrides() {
    }

    public static final int MAX_KEY_LENGTH = 150;

    public enum Match {
        CONTAINS,
        STARTS_WITH,
        ENDS_WITH,
        NAMESPACE
    }

    public enum Verdict {
        STAMP,
        SKIP,
        NONE
    }

    public record Value(Match match, boolean enabled, String token) {

        public Value(Match match, boolean enabled) {
            this(match, enabled, match.name());
        }

        public String state() {
            return enabled ? "ENABLED" : "DISABLED";
        }

        public String configValue() {
            return token + ":" + state();
        }
    }

    private record Rule(Match match, String pattern, boolean enabled) {

        boolean matches(String namespace, String path) {
            String lowerPath = lower(path);
            return switch (match) {
                case CONTAINS -> lowerPath.contains(pattern);
                case STARTS_WITH -> lowerPath.startsWith(pattern);
                case ENDS_WITH -> lowerPath.endsWith(pattern);
                case NAMESPACE -> lower(namespace).equals(pattern);
            };
        }
    }

    private record Parsed(Value value, boolean valid) {
    }

    private static volatile Rule[] table = new Rule[0];

    public static Map<String, String> defaults() {
        Map<String, String> overrides = new LinkedHashMap<>();
        overrides.put("elytra/", "STARTS_WITH:DISABLED");
        return overrides;
    }

    public static Map<String, String> normalize(Map<String, String> overrides) {
        if (overrides == null) return defaults();
        Map<String, String> normalized = new LinkedHashMap<>();
        for (Map.Entry<String, String> entry : overrides.entrySet()) {
            String key = entry.getKey();
            if (key == null || key.isBlank()) {
                VisualHealth.LOGGER.warn("Empty texture filter key in textureFilterOverrides, removing");
                continue;
            }
            String raw = entry.getValue();
            Parsed parsed = parse(raw);
            if (raw == null) {
                VisualHealth.LOGGER.warn("Missing texture filter value for '{}', reading as match CONTAINS and state DISABLED", key);
            } else if (!parsed.valid()) {
                VisualHealth.LOGGER.warn("Unknown texture filter value '{}' for '{}', reading as match {} and state {}",
                        raw, key, parsed.value().match(), parsed.value().state());
            }
            normalized.put(key, raw != null ? raw : parsed.value().configValue());
        }
        return normalized;
    }

    public static void apply(Map<String, String> overrides) {
        List<Rule> rules = new ArrayList<>();
        int skipped = 0;
        if (overrides != null) {
            for (Map.Entry<String, String> entry : overrides.entrySet()) {
                String key = normalizeKey(entry.getKey());
                Value value = parse(entry.getValue()).value();
                if (key.isEmpty() || value.match() == Match.NAMESPACE && key.indexOf('/') >= 0) {
                    VisualHealth.LOGGER.warn("Skipping texture filter '{}' in textureFilterOverrides", entry.getKey());
                    skipped++;
                    continue;
                }
                rules.add(new Rule(value.match(), key, value.enabled()));
            }
        }
        table = rules.toArray(new Rule[0]);
        VisualHealth.LOGGER.info("Applied {} texture filter overrides, {} skipped", table.length, skipped);
    }

    public static Verdict lookup(String namespace, String path) {
        Rule[] current = table;
        boolean stamp = false;
        for (Rule rule : current) {
            if (!rule.matches(namespace, path)) continue;
            if (!rule.enabled()) return Verdict.SKIP;
            stamp = true;
        }
        return stamp ? Verdict.STAMP : Verdict.NONE;
    }

    public static Value of(Map<String, String> overrides, String key) {
        return parse(overrides == null ? null : overrides.get(key)).value();
    }

    public static String cleanKey(String key) {
        String cleaned = normalizeKey(key);
        if (cleaned.isEmpty() || cleaned.length() > MAX_KEY_LENGTH || !validChars(cleaned)) return null;
        return cleaned;
    }

    private static String normalizeKey(String key) {
        String cleaned = key == null ? "" : key.trim().toLowerCase(Locale.ROOT);
        if (cleaned.startsWith("minecraft:")) {
            cleaned = cleaned.substring("minecraft:".length());
        }
        return cleaned;
    }

    private static boolean validChars(String key) {
        for (int i = 0; i < key.length(); i++) {
            char c = key.charAt(i);
            if (c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '.' || c == '-' || c == '/') continue;
            return false;
        }
        return true;
    }

    private static String lower(String text) {
        return text == null ? "" : text.toLowerCase(Locale.ROOT);
    }

    private static Parsed parse(String raw) {
        String[] parts = (raw == null ? "" : raw).trim().split(":", 2);
        String token = parts[0].trim().toUpperCase(Locale.ROOT);
        Match match = byName(token);
        Boolean enabled = state(parts.length > 1 ? parts[1] : null);
        boolean valid = match != null && enabled != null;
        return new Parsed(new Value(match != null ? match : Match.CONTAINS, enabled != null && enabled,
                token.isEmpty() ? Match.CONTAINS.name() : token), valid);
    }

    private static Match byName(String name) {
        for (Match match : Match.values()) {
            if (match.name().equals(name)) return match;
        }
        return null;
    }

    private static Boolean state(String raw) {
        if (raw == null) return null;
        if (raw.trim().equalsIgnoreCase("ENABLED")) return true;
        if (raw.trim().equalsIgnoreCase("DISABLED")) return false;
        return null;
    }
}
