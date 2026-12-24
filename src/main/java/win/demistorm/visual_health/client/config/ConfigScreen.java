package win.demistorm.visual_health.client.config;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ConfigScreen {

    private ConfigScreen() {
    }

    public static class VisualHealthConfigScreen extends BaseConfigScreen {
        private static final int BUTTON_WIDTH = 160;
        private static final int BUTTON_GAP = 1;

        protected VisualHealthConfigScreen(Screen parent) {
            super(Component.literal("Visual Health Configuration"), parent);
        }

        public static VisualHealthConfigScreen create(Screen parent) {
            return new VisualHealthConfigScreen(parent);
        }

        @Override
        protected boolean hasTopButtons() {
            return true;
        }

        @Override
        protected void addRows() {
            buttons.start(height / 6 - 10, BUTTON_WIDTH, BUTTON_GAP);
            ConfigEntries.addTo(buttons, ConfigEntries.mainScreen());
            // Screen linked in config explicitly so that it does not appear in search results
            buttons.link("Extras...", "Extra (probably) less popular assorted options", ExtrasScreen::new);
        }
    }
}
