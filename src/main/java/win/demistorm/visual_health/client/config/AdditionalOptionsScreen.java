package win.demistorm.visual_health.client.config;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
//? if >=26.4 {
/*import net.minecraft.client.gui.narration.NarrationTrigger;
*///?}
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.client.config.ColorOverridesScreen.OverrideEntry;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

public class AdditionalOptionsScreen extends BaseConfigScreen {
    private static final int BOX_WIDTH = 300;
    private static final int BOX_HEIGHT = 20;
    private static final int BOX_TOP_OFFSET = 14;
    private static final int NOTE_HEIGHT = 12;
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_CONTROL_WIDTH = 160;
    private static final int ROW_SIDE_PADDING = 5;
    private static final int ROW_TEXT_OFFSET = 6;
    private static final int ROW_LABEL_GAP = 8;
    private static final int LIST_MAX_WIDTH = 400;
    private static final int LIST_SIDE_MARGIN = 10;
    private static final int LIST_BOTTOM_MARGIN = 36;
    private static final int FUZZY_PERCENT = 60;
    private static final int ABBREVIATION_MIN = 3;
    private static final String OVERRIDE_PREFIX = "Override: ";
    private static final Comparator<OptionEntry> LABEL_ORDER = Comparator.comparing(entry -> entry.label().toLowerCase(Locale.ROOT));

    private final List<OptionEntry> entries = new ArrayList<>();
    private final List<OptionEntry> visible = new ArrayList<>();
    private final OverrideEntry.Host overrideHost = new OverrideEntry.Host() {
        @Override
        public Map<String, String> edited() {
            return ConfigHelper.INSTANCE.colorOverrides;
        }

        @Override
        public void changed() {
            rebuildOverrides();
        }

        @Override
        public void pickColor(String currentHex, Consumer<String> onSave) {
            openSubScreen(parent -> new ColorPickerScreen(parent, currentHex, onSave));
        }
    };

    private OptionsList list;
    private String query = "";
    private boolean fuzzy;
    private int boxY;
    private int listTop;

    protected AdditionalOptionsScreen(Screen parent) {
        super(Component.literal("Additional Options"), parent);
    }

    @Override
    protected void addRows() {
        double scrollOffset = list != null ? list.position() : 0;
        buttons.start(0, 0, 0);
        entries.clear();
        for (ConfigEntries.Setting setting : ConfigEntries.additionalOptionsScreen()) {
            entries.add(new SettingEntry(setting, buttons.detached(() -> setting.addTo(buttons))));
        }
        buttons.watch(() -> new LinkedHashMap<>(ConfigHelper.INSTANCE.colorOverrides),
                overrides -> ConfigHelper.INSTANCE.colorOverrides = new LinkedHashMap<>(overrides));
        addOverrideRows();
        entries.sort(LABEL_ORDER);

        int boxWidth = Math.min(BOX_WIDTH, width - LIST_SIDE_MARGIN * 2);
        boxY = titleY() + BOX_TOP_OFFSET;
        listTop = boxY + BOX_HEIGHT + NOTE_HEIGHT;
        EditBox searchBox = new EditBox(font, width / 2 - boxWidth / 2, boxY, boxWidth, BOX_HEIGHT, Component.literal("Search"));
        searchBox.setHint(Component.literal("Search...").withStyle(ChatFormatting.GRAY));
        searchBox.setMaxLength(100);
        searchBox.setValue(query);
        searchBox.setResponder(text -> {
            query = text;
            applyFilter(true);
        });
        addRenderableWidget(searchBox);

        list = new OptionsList(Minecraft.getInstance(), width, listTop, height - LIST_BOTTOM_MARGIN - listTop);
        addRenderableWidget(list);
        applyFilter(false);
        list.setScrollAmount(scrollOffset);
        setInitialFocus(searchBox);
    }

    //? if 1.20.1 {
    /*@Override
    public void tick() {
        super.tick();
        for (GuiEventListener listener : children()) {
            if (listener instanceof EditBox box) {
                box.tick();
            }
        }
        for (OptionEntry entry : entries) {
            if (entry instanceof OverrideRow row) {
                row.entry.tick();
            }
        }
    }

    *///?}

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (fuzzy) {
            context.drawCenteredString(font, "No exact matches found.", width / 2, boxY + BOX_HEIGHT + 2, 0xFFAAAAAA);
        } else if (visible.isEmpty()) {
            context.drawCenteredString(font, "Nothing matches \"" + query.trim() + "\"", width / 2, listTop + 12, 0xFFAAAAAA);
        }
    }

    private void addOverrideRows() {
        for (String entityId : ConfigHelper.INSTANCE.colorOverrides.keySet()) {
            entries.add(new OverrideRow(entityId));
        }
    }

    private void rebuildOverrides() {
        entries.removeIf(entry -> entry instanceof OverrideRow);
        addOverrideRows();
        entries.sort(LABEL_ORDER);
        applyFilter(false);
    }

    private void applyFilter(boolean top) {
        String text = query.trim().toLowerCase(Locale.ROOT);
        visible.clear();
        fuzzy = false;
        if (text.isEmpty()) {
            visible.addAll(entries);
        } else {
            for (OptionEntry entry : entries) {
                if (entry.matches(text)) {
                    visible.add(entry);
                }
            }
            if (visible.isEmpty()) {
                for (OptionEntry entry : entries) {
                    if (entry.isClose(text)) {
                        visible.add(entry);
                    }
                }
                visible.sort(Comparator.comparingDouble((OptionEntry entry) -> -entry.closeness(text))
                        .thenComparing(entry -> entry.label().toLowerCase(Locale.ROOT)));
                fuzzy = !visible.isEmpty();
            }
        }
        list.show(visible, top);
    }

    private static double similarity(String query, String target) {
        if (target.contains(query)) {
            return 1;
        }
        if (query.length() >= ABBREVIATION_MIN && query.length() * 2 >= target.length() && abbreviates(query, target)) {
            return (double) query.length() / target.length();
        }
        int length = Math.max(query.length(), target.length());
        int distance = distance(query, target);
        return distance * 100 <= length * (100 - FUZZY_PERCENT) ? 1 - (double) distance / length : 0;
    }

    private static boolean abbreviates(String query, String target) {
        int found = 0;
        for (int i = 0; i < target.length() && found < query.length(); i++) {
            if (target.charAt(i) == query.charAt(found)) {
                found++;
            }
        }
        return found == query.length();
    }

    private static int distance(String query, String target) {
        int[] previous = new int[target.length() + 1];
        int[] current = new int[target.length() + 1];
        for (int j = 0; j <= target.length(); j++) {
            previous[j] = j;
        }
        for (int i = 1; i <= query.length(); i++) {
            current[0] = i;
            for (int j = 1; j <= target.length(); j++) {
                int substitution = previous[j - 1] + (query.charAt(i - 1) == target.charAt(j - 1) ? 0 : 1);
                current[j] = Math.min(Math.min(previous[j] + 1, current[j - 1] + 1), substitution);
            }
            int[] swap = previous;
            previous = current;
            current = swap;
        }
        return previous[target.length()];
    }

    private static class OptionsList extends ContainerObjectSelectionList<OptionEntry> {

        OptionsList(Minecraft client, int screenWidth, int top, int listHeight) {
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

        public double position() {
            //? if <1.21.2 {
            /*return getScrollAmount();
            *///?} else {
            return scrollAmount();
            //?}
        }

        public void show(List<OptionEntry> shown, boolean top) {
            setFocused(null);
            replaceEntries(shown);
            setScrollAmount(top ? 0 : position());
        }

        @Override
        public int getRowWidth() {
            return Math.min(width - LIST_SIDE_MARGIN * 2, LIST_MAX_WIDTH);
        }
    }

    private abstract static class OptionEntry extends ContainerObjectSelectionList.Entry<OptionEntry> {
        private final String label;
        private final String haystack;
        private final String[] words;

        OptionEntry(String label, String tooltip) {
            this.label = label;
            this.haystack = (label + "\n" + tooltip).toLowerCase(Locale.ROOT);
            List<String> words = new ArrayList<>();
            for (String text : new String[]{label, tooltip}) {
                for (String word : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
                    if (!word.isEmpty()) {
                        words.add(word);
                    }
                }
            }
            this.words = words.toArray(new String[0]);
        }

        String label() {
            return label;
        }

        boolean matches(String text) {
            for (String word : text.split("\\s+")) {
                if (!haystack.contains(word)) {
                    return false;
                }
            }
            return true;
        }

        boolean isClose(String text) {
            return closeness(text) > 0;
        }

        double closeness(String text) {
            double weakest = 1;
            for (String word : text.split("\\s+")) {
                double best = 0;
                for (String target : words) {
                    best = Math.max(best, similarity(word, target));
                }
                weakest = Math.min(weakest, best);
            }
            return weakest;
        }

        NarratableEntry labelNarration() {
            return new NarratableEntry() {
                @Override
                public NarrationPriority narrationPriority() {
                    return NarrationPriority.HOVERED;
                }

                @Override
                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, Component.literal(label));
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

        abstract void renderRow(GuiGraphics context, int x, int y, int entryWidth, int entryHeight,
                                int mouseX, int mouseY, float tickDelta);
    }

    private final class SettingEntry extends OptionEntry {
        private final AbstractWidget widget;
        private final NarratableEntry title;

        SettingEntry(ConfigEntries.Setting setting, AbstractWidget widget) {
            super(setting.label(), setting.tooltip());
            this.widget = widget;
            this.title = labelNarration();
        }

        @Override
        void renderRow(GuiGraphics context, int x, int y, int entryWidth, int entryHeight, int mouseX, int mouseY, float tickDelta) {
            String text = label();
            int labelWidth = entryWidth - ROW_CONTROL_WIDTH - ROW_SIDE_PADDING * 2 - ROW_LABEL_GAP;
            if (font.width(text) > labelWidth) {
                text = font.plainSubstrByWidth(text, labelWidth - 15) + "...";
            }
            context.drawString(font, text, x + ROW_SIDE_PADDING, y + ROW_TEXT_OFFSET, 0xFFFFFFFF);

            widget.setPosition(x + entryWidth - ROW_SIDE_PADDING - widget.getWidth(), y + (entryHeight - widget.getHeight()) / 2);
            widget.render(context, mouseX, mouseY, tickDelta);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return List.of(widget);
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return List.of(title, widget);
        }
    }

    private final class OverrideRow extends OptionEntry {
        private final OverrideEntry entry;

        OverrideRow(String entityId) {
            super(OVERRIDE_PREFIX + entityId, ColorOverridesScreen.MODE_TOOLTIP.getString());
            this.entry = new OverrideEntry(entityId, overrideHost, OVERRIDE_PREFIX, true);
        }

        @Override
        void renderRow(GuiGraphics context, int x, int y, int entryWidth, int entryHeight, int mouseX, int mouseY, float tickDelta) {
            entry.renderRow(context, x, y, entryWidth, entryHeight, mouseX, mouseY, tickDelta);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return entry.children();
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return entry.narratables();
        }
    }
}
