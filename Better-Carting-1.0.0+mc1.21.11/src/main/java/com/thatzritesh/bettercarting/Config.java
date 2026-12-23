package com.thatzritesh.bettercarting;

import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

public class Config {
    public static boolean enabled = true, crossbow = true, bow = true, autoRelease = true, messages = true;
    public static boolean bowOpen, crossOpen, aimOpen, interruptOpen; // groups left open in the menu
    public static int aimSpeed = 100, bowDelay = 0, crossDelay = 0;

    public static boolean aimInterrupt = false, hotbarInterrupt = false;

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("bettercarting.properties");
    }

    public static int releaseTicks = 6;
    /** Shown to the player as 100%. */
    public static final float MAX_SMOOTHING = 0.8f;
    public static float smoothing = 0.1f;

    public static void load() {
        Properties p = new Properties();
        try (Reader r = Files.newBufferedReader(file())) {
            p.load(r);
            bowOpen = Boolean.parseBoolean(p.getProperty("bowOpen", "false"));
            crossOpen = Boolean.parseBoolean(p.getProperty("crossOpen", "false"));
            aimOpen = Boolean.parseBoolean(p.getProperty("aimOpen", "false"));
            interruptOpen = Boolean.parseBoolean(p.getProperty("interruptOpen", "false"));
            aimInterrupt = Boolean.parseBoolean(p.getProperty("aimInterrupt", "false"));
            hotbarInterrupt = Boolean.parseBoolean(p.getProperty("hotbarInterrupt", "false"));
            enabled = Boolean.parseBoolean(p.getProperty("enabled", "true"));
            crossbow = Boolean.parseBoolean(p.getProperty("crossbow", "true"));
            aimSpeed = Math.min(Integer.parseInt(p.getProperty("aimSpeed", "100")), 100);
            bowDelay = Integer.parseInt(p.getProperty("bowDelay", "0"));
            crossDelay = Integer.parseInt(p.getProperty("crossDelay", "0"));
            smoothing = Math.min(Float.parseFloat(p.getProperty("smoothing", "0.1")), MAX_SMOOTHING);
            bow = Boolean.parseBoolean(p.getProperty("bow", "true"));
            autoRelease = Boolean.parseBoolean(p.getProperty("autoRelease", "true"));
            messages = Boolean.parseBoolean(p.getProperty("messages", "true"));
            releaseTicks = Integer.parseInt(p.getProperty("releaseTicks", "6"));
        } catch (IOException | NumberFormatException ignored) {
        }
    }

    public static void save() {
        Properties p = new Properties();
        p.setProperty("bowOpen", "" + bowOpen);
        p.setProperty("crossOpen", "" + crossOpen);
        p.setProperty("aimOpen", "" + aimOpen);
        p.setProperty("interruptOpen", "" + interruptOpen);
        p.setProperty("aimInterrupt", "" + aimInterrupt);
        p.setProperty("hotbarInterrupt", "" + hotbarInterrupt);
        p.setProperty("enabled", "" + enabled);
        p.setProperty("crossbow", "" + crossbow);
        p.setProperty("aimSpeed", "" + aimSpeed);
        p.setProperty("bowDelay", "" + bowDelay);
        p.setProperty("crossDelay", "" + crossDelay);
        p.setProperty("smoothing", "" + smoothing);
        p.setProperty("bow", "" + bow);
        p.setProperty("autoRelease", "" + autoRelease);
        p.setProperty("messages", "" + messages);
        p.setProperty("releaseTicks", "" + releaseTicks);
        try (Writer w = Files.newBufferedWriter(file())) {
            p.store(w, "Better Carting");
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
