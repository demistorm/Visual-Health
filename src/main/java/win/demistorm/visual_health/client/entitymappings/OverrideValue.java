package win.demistorm.visual_health.client.entitymappings;

public record OverrideValue(String mode, String hex, int opacity, String error) {

    public static final int MIN_OPACITY = 10;
    public static final int MAX_OPACITY = 100;
    public static final int DEFAULT_OPACITY = MAX_OPACITY;

    public OverrideValue(String mode, String hex, int opacity) {
        this(mode, hex, opacity, null);
    }

    public boolean valid() {
        return error == null;
    }

    public String configValue() {
        String value = hex == null ? mode : mode + ":" + hex;
        return opacity == DEFAULT_OPACITY ? value : value + ":" + opacity;
    }

    public static OverrideValue parse(String raw) {
        String[] parts = (raw == null ? "" : raw).split(":");
        String mode = parts[0];
        boolean custom = mode.equals("CUSTOM") || mode.equals("EMISSIVE");
        String hex = !custom ? null : parts.length > 1 ? parts[1] : "";
        int index = custom ? 2 : 1;
        if (parts.length <= index) return new OverrideValue(mode, hex, DEFAULT_OPACITY, null);
        int opacity;
        try {
            opacity = Integer.parseInt(parts[index]);
        } catch (NumberFormatException e) {
            return new OverrideValue(mode, hex, DEFAULT_OPACITY, "Opacity must be a number");
        }
        return new OverrideValue(mode, hex, Math.max(MIN_OPACITY, Math.min(MAX_OPACITY, opacity)), null);
    }
}
