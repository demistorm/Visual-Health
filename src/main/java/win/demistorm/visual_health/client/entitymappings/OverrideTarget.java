package win.demistorm.visual_health.client.entitymappings;

import java.util.UUID;
import java.util.regex.Pattern;

public record OverrideTarget(Kind kind, String value, String error) {

    public enum Kind {
        TYPE,
        TAG,
        NAME,
        UUID
    }

    private static final Pattern UUID_FORMAT = Pattern.compile("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}");

    public boolean valid() {
        return error == null;
    }

    public boolean glob() {
        return (kind == Kind.TYPE || kind == Kind.NAME) && value.indexOf('*') >= 0;
    }

    public Pattern pattern() {
        return compileGlob(value, kind == Kind.NAME);
    }

    public String configKey() {
        return switch (kind) {
            case TAG -> "#" + value;
            case NAME -> "name:" + value;
            case UUID -> "uuid:" + value;
            case TYPE -> value;
        };
    }

    public static OverrideTarget parse(String raw) {
        String key = raw == null ? "" : raw.trim();
        if (key.startsWith("#")) {
            String value = defaultNamespace(key.substring(1));
            if (value.isEmpty()) return new OverrideTarget(Kind.TAG, value, "Empty tag");
            if (value.indexOf('*') >= 0) return new OverrideTarget(Kind.TAG, value, "Tags take no wildcard");
            return new OverrideTarget(Kind.TAG, value, null);
        }
        if (key.startsWith("name:")) {
            String value = key.substring(5).trim();
            if (value.isEmpty()) return new OverrideTarget(Kind.NAME, value, "Empty name");
            return new OverrideTarget(Kind.NAME, value, null);
        }
        if (key.startsWith("uuid:")) {
            String value = key.substring(5).trim();
            if (!UUID_FORMAT.matcher(value).matches()) return new OverrideTarget(Kind.UUID, value, "Invalid UUID");
            return new OverrideTarget(Kind.UUID, UUID.fromString(value).toString(), null);
        }
        String value = defaultNamespace(key);
        if (value.isEmpty()) return new OverrideTarget(Kind.TYPE, value, "Empty target");
        return new OverrideTarget(Kind.TYPE, value, null);
    }

    private static String defaultNamespace(String value) {
        return value.isEmpty() || value.indexOf(':') >= 0 ? value : "minecraft:" + value;
    }

    private static Pattern compileGlob(String glob, boolean caseInsensitive) {
        StringBuilder regex = new StringBuilder();
        String[] parts = glob.split("\\*", -1);
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) regex.append(".*");
            if (!parts[i].isEmpty()) regex.append(Pattern.quote(parts[i]));
        }
        return Pattern.compile(regex.toString(), caseInsensitive ? Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE : 0);
    }
}
