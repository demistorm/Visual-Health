package win.demistorm.visual_health.client.config;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import win.demistorm.visual_health.VisualHealth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ButtonLayout {
    private static final int BUTTON_HEIGHT = 20;
    private static final int BOTTOM_MARGIN = 40;
    private static final int ROW_BUTTON_WIDTH = 70;
    private static final int ROW_SLIDER_WIDTH = 150;
    private static final Runnable NOOP = () -> {
    };

    private final BaseConfigScreen screen;
    private final List<Row> rows = new ArrayList<>();
    private final List<Object> baselines = new ArrayList<>();
    private int buttonWidth;
    private int gap;
    private int y;
    private boolean overflow;
    private boolean placed = true;

    ButtonLayout(BaseConfigScreen screen) {
        this.screen = screen;
    }

    public void start(int firstY, int buttonWidth, int gap) {
        this.buttonWidth = buttonWidth;
        this.gap = gap;
        this.y = firstY;
        this.overflow = false;
        rows.clear();
    }

    public AbstractWidget detached(Supplier<AbstractWidget> row) {
        boolean before = placed;
        placed = false;
        try {
            return row.get();
        } finally {
            placed = before;
        }
    }

    public <T> void watch(Supplier<T> getter, Consumer<T> setter) {
        row(NOOP, NOOP, getter, widen(setter));
    }

    public Button toggle(String name, String tooltip, Supplier<Boolean> getter, Consumer<Boolean> setter) {
        return toggle(name, tooltip, getter, setter, () -> true);
    }

    public Button toggle(String name, String tooltip, Supplier<Boolean> getter, Consumer<Boolean> setter, BooleanSupplier enabled) {
        String prefix = prefix(name);
        Button button = add(prefix + onOff(getter.get()), tooltip, placed ? buttonWidth : ROW_BUTTON_WIDTH, btn -> {
            setter.accept(!getter.get());
            btn.setMessage(Component.literal(prefix + onOff(getter.get())));
        });
        Runnable refresh = () -> {
            button.setMessage(Component.literal(prefix + onOff(getter.get())));
            button.active = enabled.getAsBoolean();
        };
        row(refresh, refresh, getter, widen(setter));
        return button;
    }

    public <T> Button cycle(String name, String tooltip, T[] values, Supplier<T> getter, Consumer<T> setter) {
        String prefix = prefix(name);
        Button button = add(prefix + getter.get(), tooltip, placed ? buttonWidth : ROW_BUTTON_WIDTH, btn -> {
            T next = after(values, getter.get());
            setter.accept(next);
            btn.setMessage(Component.literal(prefix + next));
        });
        Runnable refresh = () -> button.setMessage(Component.literal(prefix + getter.get()));
        row(refresh, refresh, getter, widen(setter));
        return button;
    }

    public AbstractWidget slider(String name, int min, int max, int step, String suffix, Supplier<Integer> getter, Consumer<Integer> setter) {
        String prefix = prefix(name);
        VisualHealthConfigSlider slider = new VisualHealthConfigSlider(placed ? x() : 0, placed ? y : 0,
                placed ? buttonWidth : ROW_SLIDER_WIDTH, BUTTON_HEIGHT, min, max, getter.get(), step,
                value -> Component.literal(prefix + value + suffix), setter);
        if (placed) {
            screen.place(slider);
            advance();
        }
        row(NOOP, () -> slider.setValue(getter.get()), getter, widen(setter));
        return slider;
    }

    public Button action(String label, String tooltip, Runnable action) {
        Button button = add(label, tooltip, placed ? buttonWidth : ROW_BUTTON_WIDTH, btn -> action.run());
        row(NOOP, NOOP, null, null);
        return button;
    }

    public Button link(String label, String tooltip, Function<Screen, Screen> next) {
        Button button = add(placed ? label : "Open", tooltip, placed ? buttonWidth : ROW_BUTTON_WIDTH, btn -> screen.openSubScreen(next));
        row(NOOP, NOOP, null, null);
        return button;
    }

    public void refresh() {
        for (Row row : rows) {
            row.refresh.run();
        }
    }

    public void syncAll() {
        for (Row row : rows) {
            row.sync.run();
        }
    }

    public void revert() {
        for (Row row : rows) {
            row.revert(baselines);
        }
    }

    public void rebase() {
        for (Row row : rows) {
            row.rebase(baselines);
        }
    }

    private void row(Runnable refresh, Runnable sync, Supplier<?> getter, Consumer<Object> setter) {
        int index = rows.size();
        while (baselines.size() <= index) {
            baselines.add(null);
        }
        if (getter != null && baselines.get(index) == null) {
            baselines.set(index, getter.get());
        }
        rows.add(new Row(refresh, sync, getter, setter, index));
    }

    private Button add(String label, String tooltip, int width, Button.OnPress onPress) {
        Button.Builder builder = Button.builder(Component.literal(label), onPress)
                .bounds(placed ? x() : 0, placed ? y : 0, width, BUTTON_HEIGHT);
        if (tooltip != null && !tooltip.isEmpty()) {
            builder.tooltip(Tooltip.create(Component.literal(tooltip)));
        }
        Button button = builder.build();
        if (placed) {
            screen.place(button);
            advance();
        }
        return button;
    }

    private String prefix(String name) {
        return placed ? name + ": " : "";
    }

    private int x() {
        if (buttonWidth <= 0) {
            throw new IllegalStateException("ButtonLayout.start() must run before rows are added");
        }
        return screen.width / 2 - buttonWidth / 2;
    }

    private void advance() {
        y += BUTTON_HEIGHT + gap;
        if (!overflow && y > screen.height - BOTTOM_MARGIN) {
            overflow = true;
            VisualHealth.LOGGER.warn("Button layout on \"{}\" runs into the Done button (use fewer rows or a smaller gap)",
                    screen.getTitle().getString());
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> Consumer<Object> widen(Consumer<T> setter) {
        return value -> setter.accept((T) value);
    }

    private static String onOff(boolean value) {
        return value ? "ON" : "OFF";
    }

    private static <T> T after(T[] values, T current) {
        for (int i = 0; i < values.length; i++) {
            if (values[i].equals(current)) {
                return values[(i + 1) % values.length];
            }
        }
        return values[0];
    }

    private static final class Row {
        private final Runnable refresh;
        private final Runnable sync;
        private final Supplier<?> getter;
        private final Consumer<Object> setter;
        private final int index;

        Row(Runnable refresh, Runnable sync, Supplier<?> getter, Consumer<Object> setter, int index) {
            this.refresh = refresh;
            this.sync = sync;
            this.getter = getter;
            this.setter = setter;
            this.index = index;
        }

        void revert(List<Object> baselines) {
            if (setter != null) {
                setter.accept(baselines.get(index));
            }
        }

        void rebase(List<Object> baselines) {
            if (getter != null) {
                baselines.set(index, getter.get());
            }
        }
    }
}
