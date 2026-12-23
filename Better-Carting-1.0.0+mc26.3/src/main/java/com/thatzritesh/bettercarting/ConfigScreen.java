package com.thatzritesh.bettercarting;

import me.shedaniel.clothconfig2.api.AbstractConfigListEntry;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import me.shedaniel.clothconfig2.gui.entries.SubCategoryListEntry;
import me.shedaniel.clothconfig2.impl.builders.SubCategoryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;

public class ConfigScreen {
    private static SubCategoryListEntry bowGroup, crossGroup, aimGroup, interruptGroup;

    /** Remembers which groups are open, whether the menu is saved or cancelled. */
    static void rememberGroups() {
        if (bowGroup == null) return;
        boolean bow = bowGroup.isExpanded(), cross = crossGroup.isExpanded(), aim = aimGroup.isExpanded();
        boolean interrupt = interruptGroup.isExpanded();
        if (bow == Config.bowOpen && cross == Config.crossOpen && aim == Config.aimOpen
                && interrupt == Config.interruptOpen) return;
        Config.bowOpen = bow;
        Config.crossOpen = cross;
        Config.aimOpen = aim;
        Config.interruptOpen = interrupt;
        Config.save();
    }

    public static Screen create(Screen parent) {
        ConfigBuilder b = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.literal("Better Carting"))
                .setSavingRunnable(Config::save);
        ConfigEntryBuilder e = b.entryBuilder();

        ConfigCategory settings = b.getOrCreateCategory(Component.literal("Settings"));
        settings.addEntry(toggle(e, "Enabled", Config.enabled, v -> Config.enabled = v));
        settings.addEntry(toggle(e, "Status Messages", Config.messages, v -> Config.messages = v));

        SubCategoryBuilder bow = e.startSubCategory(Component.literal("Bow")).setExpanded(Config.bowOpen);
        bow.add(toggle(e, "Bow Carting", Config.bow, v -> Config.bow = v));
        bow.add(slider(e, "Place Delay (ticks)", Config.bowDelay, 0, 0, 5, v -> Config.bowDelay = v));
        bow.add(toggle(e, "Auto Release", Config.autoRelease, v -> Config.autoRelease = v));
        bow.add(slider(e, "Release Ticks", Config.releaseTicks, 6, 4, 20, v -> Config.releaseTicks = v));
        bowGroup = bow.build();
        settings.addEntry(bowGroup);

        SubCategoryBuilder cross = e.startSubCategory(Component.literal("Crossbow")).setExpanded(Config.crossOpen);
        cross.add(toggle(e, "Crossbow Carting", Config.crossbow, v -> Config.crossbow = v));
        cross.add(slider(e, "Place Delay (ticks)", Config.crossDelay, 0, 0, 5, v -> Config.crossDelay = v));
        crossGroup = cross.build();
        settings.addEntry(crossGroup);

        SubCategoryBuilder aim = e.startSubCategory(Component.literal("Aiming")).setExpanded(Config.aimOpen);
        aim.add(slider(e, "Aim Speed", Config.aimSpeed, 100, 10, 100, v -> Config.aimSpeed = v));
        aim.add(slider(e, "Smoothing %", Math.round(Config.smoothing / Config.MAX_SMOOTHING * 100), 13, 5, 100,
                v -> Config.smoothing = v / 100f * Config.MAX_SMOOTHING));
        aimGroup = aim.build();
        settings.addEntry(aimGroup);

        SubCategoryBuilder stop = e.startSubCategory(Component.literal("Interruption")).setExpanded(Config.interruptOpen);
        stop.add(offToggle(e, "Aim Interruption", Config.aimInterrupt, v -> Config.aimInterrupt = v));
        stop.add(offToggle(e, "Hotbar Interruption", Config.hotbarInterrupt, v -> Config.hotbarInterrupt = v));
        interruptGroup = stop.build();
        settings.addEntry(interruptGroup);
        return b.build();
    }

    private static AbstractConfigListEntry<?> toggle(ConfigEntryBuilder e, String name, boolean value,
                                                     Consumer<Boolean> save) {
        return e.startBooleanToggle(Component.literal(name), value)
                .setDefaultValue(true).setSaveConsumer(save).build();
    }

    private static AbstractConfigListEntry<?> offToggle(ConfigEntryBuilder e, String name, boolean value,
                                                        Consumer<Boolean> save) {
        return e.startBooleanToggle(Component.literal(name), value)
                .setDefaultValue(false).setSaveConsumer(save).build();
    }

    private static AbstractConfigListEntry<?> slider(ConfigEntryBuilder e, String name, int value, int def,
                                                     int min, int max, Consumer<Integer> save) {
        return e.startIntSlider(Component.literal(name), value, min, max)
                .setDefaultValue(def).setSaveConsumer(save).build();
    }
}
