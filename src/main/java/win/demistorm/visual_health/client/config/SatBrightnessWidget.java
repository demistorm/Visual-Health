package win.demistorm.visual_health.client.config;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
//? if >=1.21.2 {
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//?}
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.awt.Color;
import java.util.function.BiConsumer;

public class SatBrightnessWidget extends AbstractWidget {

    private static final int SIZE = 150;
    private static final int CURSOR_SIZE = 5;

    private float hue;
    private float saturation;
    private float brightness;
    private final BiConsumer<Float, Float> onChange;
    private boolean dragging;

    public SatBrightnessWidget(int x, int y, float hue, float saturation, float brightness,
                               BiConsumer<Float, Float> onChange) {
        super(x, y, SIZE, SIZE, Component.literal("Saturation/Brightness"));
        this.hue = hue;
        this.saturation = saturation;
        this.brightness = brightness;
        this.onChange = onChange;
    }

    public void setHue(float hue) {
        this.hue = hue;
    }

    public void setSaturation(float saturation) {
        this.saturation = saturation;
    }

    public void setBrightness(float brightness) {
        this.brightness = brightness;
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        for (int col = 0; col < SIZE; col++) {
            float sat = (float) col / (SIZE - 1);
            int topColor = Color.HSBtoRGB(hue, sat, 1.0f) | 0xFF000000;
            int bottomColor = Color.HSBtoRGB(hue, sat, 0.0f) | 0xFF000000;
            graphics.fillGradient(getX() + col, getY(), getX() + col + 1, getY() + SIZE, topColor, bottomColor);
        }

        int cx = getX() + Math.round(saturation * (SIZE - 1));
        int cy = getY() + Math.round((1.0f - brightness) * (SIZE - 1));
        int half = CURSOR_SIZE / 2;
        graphics.fill(cx - half - 1, cy - half - 1, cx + half + 2, cy + half + 2, 0xFF000000);
        graphics.fill(cx - half, cy - half, cx + half + 1, cy + half + 1, 0xFFFFFFFF);
    }

    //? if <1.21.2 {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (!active || !visible) return false;
        if (!isValidClickButton(button)) return false;
        return handleClick(mouseX, mouseY);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return handleDrag(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return handleRelease(button);
    }
    *///?} else {
    @Override
    public boolean mouseClicked(MouseButtonEvent mouseButtonEvent, boolean bl) {
        if (!active || !visible) return false;
        if (!isValidClickButton(mouseButtonEvent.buttonInfo())) return false;
        return handleClick(mouseButtonEvent.x(), mouseButtonEvent.y());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent mouseButtonEvent, double dragX, double dragY) {
        return handleDrag(mouseButtonEvent.x(), mouseButtonEvent.y(), mouseButtonEvent.buttonInfo().button());
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent mouseButtonEvent) {
        return handleRelease(mouseButtonEvent.buttonInfo().button());
    }
    //?}

    // Left mouse button only
    private boolean handleClick(double mouseX, double mouseY) {
        if (!isMouseOver(mouseX, mouseY)) return false;

        playDownSound(Minecraft.getInstance().getSoundManager());
        updateFromMouse(mouseX, mouseY);
        dragging = true;
        return true;
    }

    private boolean handleDrag(double mouseX, double mouseY, int button) {
        if (!dragging || button != 0) return false;
        updateFromMouse(mouseX, mouseY);
        return true;
    }

    private boolean handleRelease(int button) {
        if (dragging && button == 0) {
            dragging = false;
            return true;
        }
        return false;
    }

    private void updateFromMouse(double mouseX, double mouseY) {
        saturation = (float) Mth.clamp((mouseX - getX()) / (SIZE - 1), 0.0, 1.0);
        brightness = (float) Mth.clamp(1.0 - (mouseY - getY()) / (SIZE - 1), 0.0, 1.0);
        onChange.accept(saturation, brightness);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.literal("Color palette"));
    }
}
