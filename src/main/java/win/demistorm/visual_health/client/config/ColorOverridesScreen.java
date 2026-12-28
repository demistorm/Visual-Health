package win.demistorm.visual_health.client.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
//? if >=26.4 {
/*import net.minecraft.client.gui.narration.NarrationTrigger;
*///?}
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
//? if >=1.21.2 {
import net.minecraft.client.input.KeyEvent;
//?}
import net.minecraft.network.chat.Component;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.entitymappings.OverrideTarget;
import win.demistorm.visual_health.client.entitymappings.OverrideTarget.Kind;
import win.demistorm.visual_health.client.entitymappings.OverrideValue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

public class ColorOverridesScreen extends BaseConfigScreen {
    private static final String[] MODES = {"RED", "BLACK", "WHITE", "CUSTOM", "EMISSIVE", "DISABLED"};
    static final Component MODE_TOOLTIP = Component.literal(
            """
                    RED/BLACK/WHITE: Preset colors
                    CUSTOM: Enter a hex color code
                    EMISSIVE: Custom color that glows
                    DISABLED: No damage rendering""");
    private static final Component TARGET_TOOLTIP = Component.literal(
            """
                    Supports a variety of types/tags. Examples:
                    minecraft:zombie
                    #minecraft:undead
                    name:Bob
                    uuid:bunchofnumbersyay""");
    private static final int WIDGET_HEIGHT = 20;

    private final Minecraft client = Minecraft.getInstance();
    private final Map<String, String> overrides;
    private final OverrideEntry.Host host = new OverrideEntry.Host() {
        @Override
        public Map<String, String> edited() {
            return overrides;
        }

        @Override
        public void changed() {
            overrideList.updateEntries();
        }

        @Override
        public void pickColor(String currentHex, Consumer<String> onSave) {
            client.setScreen(new ColorPickerScreen(ColorOverridesScreen.this, currentHex, onSave));
        }
    };

    private EditBox entityIdInput;
    private OverrideListWidget overrideList;
    private String invalidReason;

    protected ColorOverridesScreen(Screen parent) {
        super(Component.literal("Color Overrides"), parent);
        this.overrides = new LinkedHashMap<>(ConfigHelper.INSTANCE.colorOverrides);
    }

    @Override
    protected void addRows() {
        invalidReason = null;
        int topY = 40;

        entityIdInput = new EditBox(font, 20, topY, 180, WIDGET_HEIGHT, Component.literal("Desired Entity"));
        entityIdInput.setHint(Component.literal("e.g. cow, #tag, name:Bob"));
        entityIdInput.setMaxLength(100);
        addRenderableWidget(entityIdInput);

        addRenderableWidget(
                Button.builder(Component.literal("Add"), btn -> addEntity())
                        .bounds(205, topY, 40, WIDGET_HEIGHT)
                        .tooltip(Tooltip.create(TARGET_TOOLTIP))
                        .build());

        int listTopY = topY + 45;
        int listBottom = height - 45;
        overrideList = new OverrideListWidget(client, width, listTopY, listBottom);
        overrideList.updateEntries();
        addRenderableWidget(overrideList);
    }

    @Override
    protected void onDone() {
        ConfigHelper.INSTANCE.colorOverrides = new LinkedHashMap<>(overrides);
        ConfigHelper.save();
        EntityDamageColors.applyUserOverrides(ConfigHelper.INSTANCE.colorOverrides);
        ConfigHelper.clearTextureCaches();
        VisualHealth.LOGGER.info("Color overrides saved: {} entries", overrides.size());
    }

    @Override
    protected int titleY() {
        return 10;
    }

    private void addEntity() {
        String text = entityIdInput.getValue().trim();
        if (text.isEmpty()) return;
        OverrideTarget target = OverrideTarget.parse(text);
        invalidReason = target.valid() ? EntityDamageColors.checkTarget(target) : target.error();
        if (invalidReason != null) return;
        if (!overrides.containsKey(target.configKey())) {
            overrides.put(target.configKey(), "RED");
            entityIdInput.setValue("");
            overrideList.updateEntries();
        }
    }

    private static void removeOverride(Map<String, String> overrides, String entityId) {
        overrides.remove(entityId);
    }

    private static void cycleOverride(Map<String, String> overrides, String entityId) {
        OverrideValue current = OverrideValue.parse(overrides.getOrDefault(entityId, "RED"));
        int nextIdx = (indexOf(current.mode()) + 1) % MODES.length;
        String nextMode = MODES[nextIdx];

        String currentHex = nextIdx == 0 ? "FF0000" : current.hex();
        if (currentHex == null) {
            currentHex = resolveHardcodedHex(entityId);
            if (currentHex == null) currentHex = nextMode.equals("EMISSIVE") ? "FFFFFF" : "FF0000";
        }

        boolean preset = nextMode.equals("RED") || nextMode.equals("BLACK") || nextMode.equals("WHITE") || nextMode.equals("DISABLED");
        int opacity = nextMode.equals("DISABLED") ? OverrideValue.DEFAULT_OPACITY : current.opacity();
        overrides.put(entityId, new OverrideValue(nextMode, preset ? null : currentHex, opacity).configValue());
    }

    private static void setOverrideHex(Map<String, String> overrides, String entityId, String hex) {
        OverrideValue current = OverrideValue.parse(overrides.getOrDefault(entityId, "RED"));
        if (current.mode().equals("CUSTOM") || current.mode().equals("EMISSIVE")) {
            overrides.put(entityId, new OverrideValue(current.mode(), hex, current.opacity()).configValue());
        }
    }

    private static void setOverrideOpacity(Map<String, String> overrides, String entityId, int opacity) {
        OverrideValue current = OverrideValue.parse(overrides.getOrDefault(entityId, "RED"));
        overrides.put(entityId, new OverrideValue(current.mode(), current.hex(), opacity).configValue());
    }

    private static String resolveHardcodedHex(String key) {
        OverrideTarget target = OverrideTarget.parse(key);
        if (target.kind() != Kind.TYPE || target.glob()) return null;
        EntityDamageColors.DamageOverride hardcoded = EntityDamageColors.getHardcodedOverride(target.value());
        return hardcoded != null ? EntityDamageColors.toHexString(hardcoded) : null;
    }

    private static int indexOf(String target) {
        for (int i = 0; i < ColorOverridesScreen.MODES.length; i++) {
            if (ColorOverridesScreen.MODES[i].equals(target)) return i;
        }
        return 0;
    }

    //? if 1.20.1 {
    /*@Override
    public void tick() {
        super.tick();
        entityIdInput.tick();
        for (OverrideEntry entry : overrideList.children()) {
            entry.tick();
        }
    }

    *///?}

    //? if <1.21.2 {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (entityIdInput.isFocused() && (keyCode == 257 || keyCode == 335)) {
            addEntity();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?} else {
    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (entityIdInput.isFocused() && keyEvent.isConfirmation()) {
            addEntity();
            return true;
        }
        return super.keyPressed(keyEvent);
    }
    //?}

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawString(font, "Add Desired Entity:", 20, 28, 0xFFFFFFFF);
        if (invalidReason != null) {
            int topY = 40;
            context.drawString(font, invalidReason, 250, topY + 6, 0xFFFF5555);
        }
        context.drawString(font, "Entity Overrides:", 20, overrideList.getTopY() - 15, 0xFFFFFFFF);
        context.drawString(font, "(" + overrides.size() + " entries)", 140, overrideList.getTopY() - 15, 0xFFAAAAAA);
    }

    private class OverrideListWidget extends ContainerObjectSelectionList<OverrideEntry> {

        public OverrideListWidget(Minecraft client, int width, int y, int bottom) {
            super(client, width, bottom - y, y, WIDGET_HEIGHT + 4);
            //? if 1.20.1 {
            /*setRenderBackground(false);
            setRenderTopAndBottom(false);
            *///?}
        }

        public int getTopY() {
            return getY();
        }

        //? if 1.20.1 {
        /*@Override
        protected void renderBackground(GuiGraphics context) {
            context.fillGradient(x0, y0, x1, y1, 0x70000000, 0x70000000);
            context.fillGradient(x0, y0 - 2, x1, y0, 0x33FFFFFF, 0xBF000000);
            context.fillGradient(x0, y1, x1, y1 + 2, 0xBF000000, 0x33FFFFFF);
        }

        *///?}

        //? if <1.21.2 {
        /*@Override
        protected int getScrollbarPosition() {
            return width - 6;
        }

        *///?}

        public void updateEntries() {
            setFocused(null);
            clearEntries();
            for (String entityId : overrides.keySet()) {
                addEntry(new OverrideEntry(entityId, host, "", false));
            }
        }

        @Override
        public int getRowWidth() {
            return width - 20;
        }
    }

    public static final class OverrideEntry extends ContainerObjectSelectionList.Entry<OverrideEntry> {
        public interface Host {
            Map<String, String> edited();

            void changed();

            void pickColor(String currentHex, Consumer<String> onSave);
        }

        private static final int PREVIEW_SIZE = 20;
        private static final int PREVIEW_GAP = 3;
        private static final int HEX_WIDTH = 60;
        private static final int OPACITY_WIDTH = 30;

        private final Font font = Minecraft.getInstance().font;
        private final String entityId;
        private final Host host;
        private final String label;
        private final boolean modeLast;
        private final Button cycleButton;
        private final Button removeButton;
        private final Button colorPreview;
        private final EditBox hexInput;
        private final VisualHealthConfigSlider opacitySlider;
        private final List<AbstractWidget> widgets;
        private final List<NarratableEntry> narratables;
        private final String mode;
        private final String hexValue;
        private final int opacity;

        public OverrideEntry(String entityId, Host host, String labelPrefix, boolean modeLast) {
            this.entityId = entityId;
            this.host = host;
            this.label = labelPrefix + entityId;
            this.modeLast = modeLast;

            OverrideValue parsed = OverrideValue.parse(host.edited().getOrDefault(entityId, "RED"));
            this.mode = parsed.mode();
            this.hexValue = parsed.hex();
            this.opacity = parsed.opacity();

            this.cycleButton = Button.builder(Component.literal(mode), btn -> {
                cycleOverride(host.edited(), entityId);
                host.changed();
            })
                    .bounds(0, 0, 70, WIDGET_HEIGHT)
                    .tooltip(Tooltip.create(MODE_TOOLTIP))
                    .build();

            this.removeButton = Button.builder(Component.literal(""), btn -> {
                removeOverride(host.edited(), entityId);
                host.changed();
            })
                    .bounds(0, 0, 13, 13)
                    .tooltip(Tooltip.create(Component.literal("Remove " + entityId)))
                    .build();

            this.colorPreview = Button.builder(Component.literal(""), btn -> openColorPicker())
                    .bounds(0, 0, PREVIEW_SIZE, PREVIEW_SIZE)
                    .tooltip(Tooltip.create(Component.literal("Pick a color")))
                    .build();

            this.hexInput = new EditBox(font, 0, 0, HEX_WIDTH, WIDGET_HEIGHT - 4, Component.literal("Hex"));
            this.hexInput.setHint(Component.literal("FF0000"));
            this.hexInput.setMaxLength(6);
            if (hexValue != null) {
                this.hexInput.setValue(hexValue);
            }
            this.hexInput.setResponder(value -> {
                String filtered = value.replaceAll("[^0-9a-fA-F]", "");
                if (!filtered.equals(value)) {
                    this.hexInput.setValue(filtered);
                }
                setOverrideHex(host.edited(), entityId, filtered);
            });

            this.opacitySlider = new VisualHealthConfigSlider(0, 0, OPACITY_WIDTH, WIDGET_HEIGHT,
                    OverrideValue.MIN_OPACITY, OverrideValue.MAX_OPACITY, opacity, 10,
                    ignored -> Component.empty(), this::applyOpacity);
            this.opacitySlider.setTooltip(Tooltip.create(Component.literal("Opacity: " + opacity + "%")));

            boolean showHex = mode.equals("CUSTOM") || mode.equals("EMISSIVE");
            List<AbstractWidget> shown = new ArrayList<>(showHex ? List.of(cycleButton, removeButton, colorPreview, hexInput) : List.of(cycleButton, removeButton));
            if (!mode.equals("DISABLED")) shown.add(opacitySlider);
            this.widgets = List.copyOf(shown);
            this.narratables = new ArrayList<>();
            this.narratables.add(new NarratableEntry() {
                @Override
                public NarrationPriority narrationPriority() {
                    return NarrationPriority.HOVERED;
                }

                @Override
                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, Component.literal(entityId + " - " + mode));
                }
            });
            this.narratables.addAll(widgets);
        }

        private void applyOpacity(int percent) {
            setOverrideOpacity(host.edited(), entityId, percent);
            opacitySlider.setTooltip(Tooltip.create(Component.literal("Opacity: " + percent + "%")));
        }

        private void openColorPicker() {
            String fallback = resolveHardcodedHex(entityId);
            String currentHex = hexValue != null && !hexValue.isEmpty() ? hexValue : (fallback != null ? fallback : "FF0000");
            host.pickColor(currentHex, newHex -> setOverrideHex(host.edited(), entityId, newHex));
        }

        //? if 1.20.1 {
        /*public void tick() {
            hexInput.tick();
        }

        *///?}

        //? if <1.21.2 {
        /*@Override
        public void render(GuiGraphics context, int index, int top, int left, int entryWidth, int entryHeight,
                           int mouseX, int mouseY, boolean hovered, float tickDelta) {
            renderRow(context, left, top, entryWidth, entryHeight, mouseX, mouseY, tickDelta);
        }
        *///?} else {
        @Override
        public void renderContent(GuiGraphics context, int mouseX, int mouseY, boolean hovered, float tickDelta) {
            renderRow(context, getX(), getY(), getWidth(), getHeight(), mouseX, mouseY, tickDelta);
        }
        //?}

        public void renderRow(GuiGraphics context, int x, int y, int entryWidth, int entryHeight,
                              int mouseX, int mouseY, float tickDelta) {
            boolean showHex = mode.equals("CUSTOM") || mode.equals("EMISSIVE");
            boolean showOpacity = !mode.equals("DISABLED");

            String display = label;
            int fixedRightWidth = 70 + 13 + 20;
            if (showOpacity) fixedRightWidth += OPACITY_WIDTH + 5;
            if (showHex) fixedRightWidth += HEX_WIDTH + PREVIEW_SIZE + PREVIEW_GAP * 2 + 5;
            int maxLabelWidth = entryWidth - fixedRightWidth;
            if (font.width(display) > maxLabelWidth) {
                display = font.plainSubstrByWidth(display, maxLabelWidth - 15) + "...";
            }
            context.drawString(font, display, x + 5, y + 6, 0xFFFFFFFF);

            int removeX = x + entryWidth - 18;
            int cycleX = modeLast ? x + entryWidth - 5 - 70 : removeX - 70 - 5;
            int previewY = y + (entryHeight - WIDGET_HEIGHT) / 2;
            cycleButton.setPosition(cycleX, previewY);
            cycleButton.render(context, mouseX, mouseY, tickDelta);

            int leftX = cycleX;
            if (showOpacity) {
                leftX = cycleX - OPACITY_WIDTH - 5;
                opacitySlider.setPosition(leftX, previewY);
                opacitySlider.render(context, mouseX, mouseY, tickDelta);
            }
            if (showHex) {
                int hexX = leftX - HEX_WIDTH - 5;
                int hexY = previewY + 2;
                hexInput.setPosition(hexX, hexY);
                hexInput.setWidth(HEX_WIDTH);
                hexInput.render(context, mouseX, mouseY, tickDelta);

                int previewX = hexX - PREVIEW_SIZE - PREVIEW_GAP;
                colorPreview.setPosition(previewX, previewY);
                colorPreview.render(context, mouseX, mouseY, tickDelta);

                String hex = hexInput.getValue().trim();
                int fillColor;
                if (hex.length() == 6) {
                    try {
                        fillColor = 0xFF000000 | Integer.parseInt(hex, 16);
                    } catch (NumberFormatException e) {
                        fillColor = 0xFF808080;
                    }
                } else {
                    fillColor = 0xFF808080;
                }
                context.fill(previewX + 2, previewY + 2, previewX + PREVIEW_SIZE - 2, previewY + PREVIEW_SIZE - 2, fillColor);
                leftX = previewX;
            }

            if (modeLast) {
                removeX = leftX - 5 - 13;
            }
            int removeY = y + (entryHeight - 13) / 2;
            removeButton.setPosition(removeX, removeY);
            removeButton.render(context, mouseX, mouseY, tickDelta);
            context.drawCenteredString(font, "×", removeX + 7, removeY + 3, 0xFFFFFFFF);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return widgets;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return narratables;
        }
    }
}
