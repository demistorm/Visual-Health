package win.demistorm.visual_health.client.config;

import net.minecraft.client.Minecraft;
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
import win.demistorm.visual_health.client.texture.TextureFilterOverrides;
import win.demistorm.visual_health.client.texture.TextureFilterOverrides.Match;
import win.demistorm.visual_health.client.texture.TextureFilterOverrides.Value;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class TextureFilterOverridesScreen extends BaseConfigScreen {
    private static final Component MATCH_TOOLTIP = Component.literal(
            """
                    CONTAINS / STARTS_WITH / ENDS_WITH: Matched against the texture path
                    NAMESPACE: Matches the whole namespace""");
    private static final Component STATE_TOOLTIP = Component.literal(
            """
                    DISABLED: No wounds stamped on matching textures
                    ENABLED: Bypasses and adds wounds to hardcoded discluded textures""");
    private static final Component KEY_TOOLTIP = Component.literal(
            """
                    Matches part of the texture path. Examples:
                    elytra/
                    leather
                    _e.png""");
    private static final int WIDGET_HEIGHT = 20;
    private static final int ROW_HEIGHT = WIDGET_HEIGHT + 4;
    private static final int BUTTON_WIDTH = ButtonLayout.ROW_BUTTON_WIDTH;
    private static final int BUTTON_GAP = 5;
    private static final int REMOVE_SIZE = 13;
    private static final int REMOVE_OFFSET = 18;
    private static final int ROW_SIDE_PADDING = 5;
    private static final int ROW_TEXT_OFFSET = 6;
    private static final int ADD_TOP = 40;
    private static final int LIST_TOP_OFFSET = 45;
    private static final int LIST_BOTTOM_MARGIN = 45;
    private static final int LIST_SIDE_MARGIN = 10;

    private final Minecraft client = Minecraft.getInstance();
    private EditBox filterInput;
    private FilterList filterList;
    private int listTop;
    private String invalidReason;

    protected TextureFilterOverridesScreen(Screen parent) {
        super(Component.literal("Texture Filter Overrides"), parent);
    }

    @Override
    protected void addRows() {
        invalidReason = null;
        buttons.start(0, 0, 0);
        buttons.watch(() -> new LinkedHashMap<>(ConfigHelper.INSTANCE.textureFilterOverrides),
                overrides -> ConfigHelper.INSTANCE.textureFilterOverrides = new LinkedHashMap<>(overrides));

        filterInput = new EditBox(font, 20, ADD_TOP, 180, WIDGET_HEIGHT, Component.literal("Texture Filter"));
        filterInput.setHint(Component.literal("e.g. elytra/, leather, _e.png"));
        filterInput.setMaxLength(TextureFilterOverrides.MAX_KEY_LENGTH);
        addRenderableWidget(filterInput);

        addRenderableWidget(
                Button.builder(Component.literal("Add"), btn -> addFilter())
                        .bounds(205, ADD_TOP, 40, WIDGET_HEIGHT)
                        .tooltip(Tooltip.create(KEY_TOOLTIP))
                        .build());

        listTop = ADD_TOP + LIST_TOP_OFFSET;
        filterList = new FilterList(client, width, listTop, height - LIST_BOTTOM_MARGIN - listTop);
        filterList.updateEntries();
        addRenderableWidget(filterList);
    }

    @Override
    protected int titleY() {
        return 10;
    }

    private void addFilter() {
        String text = filterInput.getValue().trim();
        if (text.isEmpty()) return;
        invalidReason = addFilter(ConfigHelper.INSTANCE.textureFilterOverrides, text);
        if (invalidReason != null) return;
        filterInput.setValue("");
        filterList.updateEntries();
    }

    private static String addFilter(Map<String, String> overrides, String text) {
        String key = TextureFilterOverrides.cleanKey(text);
        if (key == null) return "Use letters, numbers and _ . / -";
        if (overrides.containsKey(key)) return "Already in the list";
        overrides.put(key, new Value(Match.CONTAINS, false).configValue());
        return null;
    }

    private static void removeFilter(Map<String, String> overrides, String key) {
        overrides.remove(key);
    }

    private static void cycleMatch(Map<String, String> overrides, String key) {
        Match[] matches = Match.values();
        Value current = TextureFilterOverrides.of(overrides, key);
        Match next = matches[(current.match().ordinal() + 1) % matches.length];
        overrides.put(key, new Value(next, current.enabled()).configValue());
    }

    private static void toggleState(Map<String, String> overrides, String key) {
        Value current = TextureFilterOverrides.of(overrides, key);
        overrides.put(key, new Value(current.match(), !current.enabled(), current.token()).configValue());
    }

    //? if 1.20.1 {
    /*@Override
    public void tick() {
        super.tick();
        filterInput.tick();
    }

    *///?}

    //? if <1.21.2 {
    /*@Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (filterInput.isFocused() && (keyCode == 257 || keyCode == 335)) {
            addFilter();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }
    *///?} else {
    @Override
    public boolean keyPressed(KeyEvent keyEvent) {
        if (filterInput.isFocused() && keyEvent.isConfirmation()) {
            addFilter();
            return true;
        }
        return super.keyPressed(keyEvent);
    }
    //?}

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        context.drawString(font, "Add Texture Filter:", 20, 28, 0xFFFFFFFF);
        if (invalidReason != null) {
            context.drawString(font, invalidReason, 250, ADD_TOP + 6, 0xFFFF5555);
        }
        context.drawString(font, "Texture Filters:", 20, listTop - 15, 0xFFFFFFFF);
        context.drawString(font, "(" + ConfigHelper.INSTANCE.textureFilterOverrides.size() + " entries)", 140, listTop - 15, 0xFFAAAAAA);
    }

    private class FilterList extends ContainerObjectSelectionList<FilterEntry> {

        FilterList(Minecraft client, int screenWidth, int top, int listHeight) {
            //? if 1.20.1 {
            /*super(client, screenWidth, listHeight, top, top + listHeight, ROW_HEIGHT);
            *///?} else {
            super(client, screenWidth, listHeight, top, ROW_HEIGHT);
            //?}
            //? if 1.20.1 {
            /*setRenderBackground(false);
            setRenderTopAndBottom(false);
            *///?}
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

        void updateEntries() {
            setFocused(null);
            clearEntries();
            for (String key : ConfigHelper.INSTANCE.textureFilterOverrides.keySet()) {
                addEntry(new FilterEntry(key));
            }
        }

        @Override
        public int getRowWidth() {
            return width - LIST_SIDE_MARGIN * 2;
        }
    }

    private final class FilterEntry extends ContainerObjectSelectionList.Entry<FilterEntry> {
        private final String key;
        private final List<AbstractWidget> widgets;
        private final List<NarratableEntry> narratables;
        private final Button matchButton;
        private final Button stateButton;
        private final Button removeButton;

        FilterEntry(String key) {
            this.key = key;
            Value value = current();

            this.matchButton = Button.builder(Component.literal(value.match().name()), btn -> {
                cycleMatch(ConfigHelper.INSTANCE.textureFilterOverrides, key);
                btn.setMessage(Component.literal(current().match().name()));
            })
                    .bounds(0, 0, BUTTON_WIDTH, WIDGET_HEIGHT)
                    .tooltip(Tooltip.create(MATCH_TOOLTIP))
                    .build();
            this.stateButton = Button.builder(Component.literal(value.state()), btn -> {
                toggleState(ConfigHelper.INSTANCE.textureFilterOverrides, key);
                btn.setMessage(Component.literal(current().state()));
            })
                    .bounds(0, 0, BUTTON_WIDTH, WIDGET_HEIGHT)
                    .tooltip(Tooltip.create(STATE_TOOLTIP))
                    .build();
            this.removeButton = Button.builder(Component.literal(""), btn -> {
                removeFilter(ConfigHelper.INSTANCE.textureFilterOverrides, key);
                filterList.updateEntries();
            })
                    .bounds(0, 0, REMOVE_SIZE, REMOVE_SIZE)
                    .tooltip(Tooltip.create(Component.literal("Remove " + key)))
                    .build();

            this.widgets = List.of(matchButton, stateButton, removeButton);
            this.narratables = List.of(labelNarration(), matchButton, stateButton, removeButton);
        }

        private Value current() {
            return TextureFilterOverrides.of(ConfigHelper.INSTANCE.textureFilterOverrides, key);
        }

        private NarratableEntry labelNarration() {
            return new NarratableEntry() {
                @Override
                public NarrationPriority narrationPriority() {
                    return NarrationPriority.HOVERED;
                }

                @Override
                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, Component.literal(key + " - " + current().configValue()));
                }
            };
        }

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

        void renderRow(GuiGraphics context, int x, int y, int entryWidth, int entryHeight,
                       int mouseX, int mouseY, float tickDelta) {
            String display = key;
            int fixedRightWidth = REMOVE_OFFSET + BUTTON_GAP + BUTTON_WIDTH + BUTTON_GAP + BUTTON_WIDTH;
            int maxLabelWidth = entryWidth - fixedRightWidth - ROW_SIDE_PADDING;
            if (font.width(display) > maxLabelWidth) {
                display = font.plainSubstrByWidth(display, maxLabelWidth - 15) + "...";
            }
            context.drawString(font, display, x + ROW_SIDE_PADDING, y + ROW_TEXT_OFFSET, 0xFFFFFFFF);

            int removeX = x + entryWidth - REMOVE_OFFSET;
            int stateX = removeX - BUTTON_GAP - BUTTON_WIDTH;
            int matchX = stateX - BUTTON_GAP - BUTTON_WIDTH;
            int widgetY = y + (entryHeight - WIDGET_HEIGHT) / 2;
            matchButton.setPosition(matchX, widgetY);
            matchButton.render(context, mouseX, mouseY, tickDelta);
            stateButton.setPosition(stateX, widgetY);
            stateButton.render(context, mouseX, mouseY, tickDelta);
            int removeY = y + (entryHeight - REMOVE_SIZE) / 2;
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
