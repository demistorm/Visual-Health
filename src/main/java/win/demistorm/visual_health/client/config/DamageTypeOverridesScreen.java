package win.demistorm.visual_health.client.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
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
import win.demistorm.visual_health.client.entitymappings.DamageType;
import win.demistorm.visual_health.client.entitymappings.DamageTypeOverrides;

import java.util.ArrayList;
import java.util.List;

public class DamageTypeOverridesScreen extends BaseConfigScreen {
    private static final int ROW_HEIGHT = 24;
    private static final int ROW_SIDE_PADDING = 5;
    private static final int ROW_TEXT_OFFSET = 6;
    private static final int HEADER_OFFSET = 16;
    private static final int LIST_TOP_OFFSET = 28;
    private static final int LIST_BOTTOM_MARGIN = 36;
    private static final int LIST_MAX_WIDTH = 400;
    private static final int LIST_SIDE_MARGIN = 10;
    private static final String LABEL_HEADER = "Damage Type:";
    private static final String VALUE_HEADER = "Renders As:";

    private TypeList list;

    protected DamageTypeOverridesScreen(Screen parent) {
        super(Component.literal("Damage Type Overrides"), parent);
    }

    @Override
    protected void addRows() {
        buttons.start(0, 0, 0);
        List<TypeEntry> entries = new ArrayList<>();
        for (DamageType source : DamageType.values()) {
            String name = source.getFolderName();
            entries.add(new TypeEntry(name, buttons.detached(() -> buttons.cycle(name, "Wound texture used for " + name + " damage",
                    DamageType.values(), () -> DamageTypeOverrides.of(ConfigHelper.INSTANCE.damageTypeOverrides, source),
                    target -> ConfigHelper.INSTANCE.damageTypeOverrides.put(name, target.getFolderName())))));
        }
        int listTop = titleY() + LIST_TOP_OFFSET;
        list = new TypeList(Minecraft.getInstance(), width, listTop, height - LIST_BOTTOM_MARGIN - listTop);
        list.show(entries);
        addRenderableWidget(list);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int headerY = titleY() + HEADER_OFFSET;
        int rowLeft = list.getRowLeft();
        int rowRight = list.getRowRight();
        int buttonCenter = rowRight - ROW_SIDE_PADDING - ButtonLayout.ROW_BUTTON_WIDTH / 2;
        context.drawString(font, LABEL_HEADER, rowLeft + ROW_SIDE_PADDING, headerY, 0xFFFFFFFF);
        context.drawCenteredString(font, VALUE_HEADER, buttonCenter, headerY, 0xFFFFFFFF);
    }

    private static class TypeList extends ContainerObjectSelectionList<TypeEntry> {

        TypeList(Minecraft client, int screenWidth, int top, int listHeight) {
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

        @Override
        public int getRowWidth() {
            return Math.min(width - LIST_SIDE_MARGIN * 2, LIST_MAX_WIDTH);
        }

        void show(List<TypeEntry> entries) {
            replaceEntries(entries);
        }
    }

    private final class TypeEntry extends ContainerObjectSelectionList.Entry<TypeEntry> {
        private final String label;
        private final AbstractWidget button;
        private final List<GuiEventListener> children;
        private final List<NarratableEntry> narratables;

        TypeEntry(String name, AbstractWidget button) {
            this.label = Character.toUpperCase(name.charAt(0)) + name.substring(1);
            this.button = button;
            this.children = List.of(button);
            this.narratables = List.of(labelNarration(), button);
        }

        private NarratableEntry labelNarration() {
            return new NarratableEntry() {
                @Override
                public NarrationPriority narrationPriority() {
                    return NarrationPriority.HOVERED;
                }

                @Override
                public void updateNarration(NarrationElementOutput output) {
                    output.add(NarratedElementType.TITLE, Component.literal(label + " - " + button.getMessage()));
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
            context.drawString(font, label, x + ROW_SIDE_PADDING, y + ROW_TEXT_OFFSET, 0xFFFFFFFF);
            button.setPosition(x + entryWidth - ROW_SIDE_PADDING - button.getWidth(), y + (entryHeight - button.getHeight()) / 2);
            button.render(context, mouseX, mouseY, tickDelta);
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return children;
        }

        @Override
        public List<? extends NarratableEntry> narratables() {
            return narratables;
        }
    }
}
