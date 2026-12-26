package win.demistorm.visual_health.client.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import win.demistorm.visual_health.ConfigHelper;
import win.demistorm.visual_health.VisualHealth;
import win.demistorm.visual_health.client.entitymappings.DamageTypeOverrides;
import win.demistorm.visual_health.client.entitymappings.EntityDamageColors;
import win.demistorm.visual_health.client.texture.TextureFilterOverrides;

import java.util.LinkedHashMap;
import java.util.function.Function;

public abstract class BaseConfigScreen extends Screen {
    protected final Screen parent;
    protected final ButtonLayout buttons = new ButtonLayout(this);
    private boolean applied;
    private boolean suspended;

    protected BaseConfigScreen(Component title, Screen parent) {
        super(title);
        this.parent = parent;
    }

    protected abstract void addRows();

    protected void onDone() {
        ConfigHelper.save();
        EntityDamageColors.applyUserOverrides(ConfigHelper.INSTANCE.colorOverrides);
        DamageTypeOverrides.apply(ConfigHelper.INSTANCE.damageTypeOverrides);
        TextureFilterOverrides.apply(ConfigHelper.INSTANCE.textureFilterOverrides);
        ConfigHelper.clearTextureCaches();
        VisualHealth.LOGGER.info("Visual Health config saved: {}% wound density, {} tiers, passive mobs: {}, villagers: {}, players: {}, color: {}, overrides: {}",
                ConfigHelper.INSTANCE.woundDensityPercentage, ConfigHelper.INSTANCE.damageTierCount, ConfigHelper.INSTANCE.damagePassiveMobs,
                ConfigHelper.INSTANCE.damageVillagers, ConfigHelper.INSTANCE.playerDamage, ConfigHelper.INSTANCE.damageColor,
                ConfigHelper.INSTANCE.colorOverrides.size());
    }

    protected boolean hasTopButtons() {
        return false;
    }

    protected int titleY() {
        return 20;
    }

    @Override
    protected void init() {
        suspended = false;
        addRows();
        if (hasTopButtons()) {
            watchHiddenValues();
            addTopButtons();
        }
        buttons.syncAll();
        addRenderableWidget(Button.builder(Component.literal("Done"), btn -> done())
                .bounds(width / 2 - 100, height - 30, 200, 20)
                .build());
    }

    @Override
    public void tick() {
        buttons.refresh();
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void removed() {
        super.removed();
        if (!applied && !suspended) {
            buttons.revert();
        }
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        //? if 1.20.1 {
        /*renderBackground(context, mouseX, mouseY, delta);
        *///?}
        super.render(context, mouseX, mouseY, delta);
        context.drawCenteredString(font, title, width / 2, titleY(), 0xFFFFFFFF);
    }

    void place(AbstractWidget widget) {
        addRenderableWidget(widget);
    }

    void openSubScreen(Function<Screen, Screen> next) {
        suspended = true;
        Minecraft.getInstance().setScreen(next.apply(this));
    }

    void childApplied() {
        buttons.rebase();
        if (parent instanceof BaseConfigScreen base) {
            base.childApplied();
        }
    }

    private void watchHiddenValues() {
        ConfigEntries.watchAll(buttons);
        buttons.watch(() -> new LinkedHashMap<>(ConfigHelper.INSTANCE.colorOverrides),
                overrides -> ConfigHelper.INSTANCE.colorOverrides = new LinkedHashMap<>(overrides));
        buttons.watch(() -> new LinkedHashMap<>(ConfigHelper.INSTANCE.damageTypeOverrides),
                overrides -> ConfigHelper.INSTANCE.damageTypeOverrides = new LinkedHashMap<>(overrides));
        buttons.watch(() -> new LinkedHashMap<>(ConfigHelper.INSTANCE.textureFilterOverrides),
                overrides -> ConfigHelper.INSTANCE.textureFilterOverrides = new LinkedHashMap<>(overrides));
    }

    private void addTopButtons() {
        place(Button.builder(Component.literal("Search"), btn -> openSubScreen(AdditionalOptionsScreen::new))
                .bounds(width - 100, 5, 45, 20)
                .tooltip(Tooltip.create(Component.literal("Search all settings")))
                .build());
        place(Button.builder(Component.literal("Reset"), btn -> resetAll())
                .bounds(width - 50, 5, 45, 20)
                .tooltip(Tooltip.create(Component.literal("Reset all settings to default")))
                .build());
    }

    private void resetAll() {
        ConfigEntries.resetAll(ConfigHelper.INSTANCE);
        ConfigHelper.INSTANCE.colorOverrides = ConfigHelper.defaultOverrides();
        ConfigHelper.INSTANCE.damageTypeOverrides = DamageTypeOverrides.defaults();
        ConfigHelper.INSTANCE.textureFilterOverrides = TextureFilterOverrides.defaults();
        buttons.syncAll();
    }

    private void done() {
        onDone();
        applied = true;
        if (parent instanceof BaseConfigScreen base) {
            base.childApplied();
        }
        Minecraft.getInstance().setScreen(parent);
    }
}
