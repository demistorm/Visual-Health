package win.demistorm.visual_health.client.config;

import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import win.demistorm.visual_health.ConfigHelper;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Supplier;

public final class ConfigEntries {
    private static final ConfigHelper.Data DEFAULTS = new ConfigHelper.Data();

    private static final List<Setting> MAIN = List.of(
            slider("Damage Tiers", 2, 10, 1, "", c -> c.damageTierCount, (c, v) -> c.damageTierCount = v),
            slider("Wound Density", 10, 100, 10, "%", c -> c.woundDensityPercentage, (c, v) -> c.woundDensityPercentage = v),
            toggle("Damage Passive Mobs", "Show wounds on passive mobs (animals, etc.)", c -> c.damagePassiveMobs, (c, v) -> c.damagePassiveMobs = v),
            toggle("Damage Villagers", "Show wounds on Villagers and Wandering Traders", c -> c.damageVillagers, (c, v) -> c.damageVillagers = v, c -> c.damagePassiveMobs),
            cycle("Damage Players", "ON: Player wounds render \nOFF: No wounds on players \nONLY: Wounds *only* render on players",
                    ConfigHelper.PlayerDamage.values(), c -> c.playerDamage, (c, v) -> c.playerDamage = v),
            cycle("Damage Color", "Color of wound effects (Red/Black/White)", ConfigHelper.DamageColor.values(), c -> c.damageColor, (c, v) -> c.damageColor = v),
            link("Entity Overrides...", "Set or disable custom damage colors for the player and specific entities!", ColorOverridesScreen::new));

    private static final List<Setting> EXTRAS = List.of(
            toggle("Resource Pack Emissives", "Toggles whether to draw damage on resource pack emissive layers (things like glowing eyes, certain accessories)",
                    c -> c.drawOnOptifineEmissives, (c, v) -> c.drawOnOptifineEmissives = v),
            toggle("Player Sampled Damage", "Samples player skins and renders a matching damage color for unique damage colors between players",
                    c -> c.playerSampledDamage, (c, v) -> c.playerSampledDamage = v));

    private static final List<Setting> LIST_ONLY = List.of();

    private static final List<Setting> ALL = sorted();

    private ConfigEntries() {
    }

    public static List<Setting> main() {
        return MAIN;
    }

    public static List<Setting> extras() {
        return EXTRAS;
    }

    public static List<Setting> all() {
        return ALL;
    }

    public static void addTo(ButtonLayout buttons, List<Setting> settings) {
        for (Setting setting : settings) {
            setting.addTo(buttons);
        }
    }

    public static void watchAll(ButtonLayout buttons) {
        for (Setting setting : ALL) {
            setting.watch(buttons);
        }
    }

    public static void resetAll(ConfigHelper.Data live) {
        for (Setting setting : ALL) {
            setting.reset(live);
        }
    }

    private static List<Setting> sorted() {
        List<Setting> all = new ArrayList<>(MAIN.size() + EXTRAS.size() + LIST_ONLY.size());
        all.addAll(MAIN);
        all.addAll(EXTRAS);
        all.addAll(LIST_ONLY);
        all.sort(Comparator.comparing(setting -> setting.label().toLowerCase(Locale.ROOT)));
        return List.copyOf(all);
    }

    private static Setting toggle(String label, String tooltip, Function<ConfigHelper.Data, Boolean> getter, BiConsumer<ConfigHelper.Data, Boolean> setter) {
        return toggle(label, tooltip, getter, setter, null);
    }

    private static Setting toggle(String label, String tooltip, Function<ConfigHelper.Data, Boolean> getter,
                                  BiConsumer<ConfigHelper.Data, Boolean> setter, Function<ConfigHelper.Data, Boolean> enabled) {
        return new ValueSetting<>(label, tooltip, getter, setter, (buttons, name, tip, read, write) -> {
            if (enabled == null) {
                return buttons.toggle(name, tip, read, write);
            }
            return buttons.toggle(name, tip, read, write, () -> enabled.apply(ConfigHelper.INSTANCE));
        });
    }

    private static <T> Setting cycle(String label, String tooltip, T[] values, Function<ConfigHelper.Data, T> getter, BiConsumer<ConfigHelper.Data, T> setter) {
        return new ValueSetting<>(label, tooltip, getter, setter, (buttons, name, tip, read, write) -> buttons.cycle(name, tip, values, read, write));
    }

    private static Setting slider(String label, int min, int max, int step, String suffix,
                                  Function<ConfigHelper.Data, Integer> getter, BiConsumer<ConfigHelper.Data, Integer> setter) {
        return new ValueSetting<>(label, "", getter, setter,
                (buttons, name, tip, read, write) -> buttons.slider(name, min, max, step, suffix, read, write));
    }

    private static Setting link(String label, String tooltip, Function<Screen, Screen> next) {
        return new LinkSetting(label, tooltip, next);
    }

    public interface Setting {
        String label();

        String tooltip();

        AbstractWidget addTo(ButtonLayout buttons);

        default void watch(ButtonLayout buttons) {
        }

        default void reset(ConfigHelper.Data live) {
        }
    }

    private interface EntryBuilder<T> {
        AbstractWidget build(ButtonLayout buttons, String label, String tooltip, Supplier<T> getter, Consumer<T> setter);
    }

    private static final class ValueSetting<T> implements Setting {
        private final String label;
        private final String tooltip;
        private final Function<ConfigHelper.Data, T> getter;
        private final BiConsumer<ConfigHelper.Data, T> setter;
        private final EntryBuilder<T> builder;

        ValueSetting(String label, String tooltip, Function<ConfigHelper.Data, T> getter, BiConsumer<ConfigHelper.Data, T> setter, EntryBuilder<T> builder) {
            this.label = label;
            this.tooltip = tooltip;
            this.getter = getter;
            this.setter = setter;
            this.builder = builder;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public String tooltip() {
            return tooltip;
        }

        @Override
        public AbstractWidget addTo(ButtonLayout buttons) {
            return builder.build(buttons, label, tooltip, () -> getter.apply(ConfigHelper.INSTANCE), value -> setter.accept(ConfigHelper.INSTANCE, value));
        }

        @Override
        public void watch(ButtonLayout buttons) {
            buttons.watch(() -> getter.apply(ConfigHelper.INSTANCE), value -> setter.accept(ConfigHelper.INSTANCE, value));
        }

        @Override
        public void reset(ConfigHelper.Data live) {
            setter.accept(live, getter.apply(DEFAULTS));
        }
    }

    private static final class LinkSetting implements Setting {
        private final String label;
        private final String tooltip;
        private final Function<Screen, Screen> next;

        LinkSetting(String label, String tooltip, Function<Screen, Screen> next) {
            this.label = label;
            this.tooltip = tooltip;
            this.next = next;
        }

        @Override
        public String label() {
            return label;
        }

        @Override
        public String tooltip() {
            return tooltip;
        }

        @Override
        public AbstractWidget addTo(ButtonLayout buttons) {
            return buttons.link(label, tooltip, next);
        }
    }
}
