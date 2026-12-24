package win.demistorm.visual_health.client.config;

import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class ExtrasScreen extends BaseConfigScreen {
    private static final int BUTTON_WIDTH = 160;
    private static final int BUTTON_GAP = 8;

    protected ExtrasScreen(Screen parent) {
        super(Component.literal("Extras"), parent);
    }

    @Override
    protected boolean hasTopButtons() {
        return true;
    }

    @Override
    protected void addRows() {
        buttons.start(height / 6, BUTTON_WIDTH, BUTTON_GAP);
        ConfigEntries.addTo(buttons, ConfigEntries.extrasScreen());
        // Screen linked in config explicitly so that it does not appear in search results
        buttons.link("Additional Options...", "List all mod options", AdditionalOptionsScreen::new);
    }
}
