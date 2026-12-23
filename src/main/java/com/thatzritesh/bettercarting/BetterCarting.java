package com.thatzritesh.bettercarting;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.component.SwingAnimation;

import java.util.function.Predicate;

public class BetterCarting implements ClientModInitializer {
    static boolean openMenu;
    private static int stage, timeout, wait; // 0 idle, 1 rail, 2 cart, 3 fire, 4 shoot
    private static int oldSlot, bowSlot, drawn, drawSlot;
    private static boolean crossbow;
    private static BlockPos railPos;
    private static Float wantYaw, wantPitch; // where our aim is gliding to
    private static BlockPos firePos;
    private static long lastFrame;
    private static int modSlot; // the hotbar slot we last picked
    private static double mouseTravel;
    private static boolean mouseMoved;

    @Override
    public void onInitializeClient() {
        Config.load();
        BetterCartingCommand.register();
        UseItemCallback.EVENT.register((player, level, hand) -> {
            Minecraft mc = Minecraft.getInstance();
            if (!level.isClientSide() || player != mc.player || hand != InteractionHand.MAIN_HAND)
                return InteractionResult.PASS;
            ItemStack held = player.getMainHandItem();
            if (!held.is(Items.CROSSBOW) || !CrossbowItem.isCharged(held)) return InteractionResult.PASS;
            if (stage == 4) return InteractionResult.PASS; // our own shot
            if (stage != 0) return InteractionResult.FAIL;
            return startCrossbow(mc) ? InteractionResult.FAIL : InteractionResult.PASS;
        });
        KeyMapping toggle = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.bettercarting.toggle", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_G, KeyMapping.Category.register(
                        Identifier.fromNamespaceAndPath("bettercarting", "main"))));

        KeyMapping cartKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.bettercarting.crossbow", InputConstants.Type.KEYBOARD,
                InputConstants.KEY_H, toggle.getCategory()));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            ConfigScreen.rememberGroups();
            while (cartKey.consumeClick()) {
                if (stage == 0 && mc.player != null && mc.gui.screen() == null) startCrossbow(mc);
            }
            while (toggle.consumeClick()) {
                Config.enabled = !Config.enabled;
                Config.save();
                reset();
                if (mc.player != null && Config.messages) mc.player.sendOverlayMessage(
                        Component.literal("Better Carting ").append(Component.literal(Config.enabled ? "ON" : "OFF")
                                .withStyle(st -> st.withColor(Config.enabled ? 0x55FF55 : 0xFF5555))));
            }
            if (openMenu) {
                openMenu = false;
                mc.gui.setScreen(ConfigScreen.create(null));
            }
            if (!Config.enabled || mc.player == null || mc.level == null || mc.gui.screen() != null) {
                if (stage != 0 && mc.player != null) finish(mc.player);
                reset();
                drawn = 0;
                return;
            }
            if (stage == 0) watchBow(mc);
            else step(mc);
        });
    }

    private static int releaseAt() { return Math.max(4, Config.releaseTicks); }

    private static void watchBow(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p.isUsingItem() && p.getUseItem().is(Items.BOW)) {
            drawn = p.getTicksUsingItem();
            drawSlot = p.getInventory().getSelectedSlot();
            if (Config.autoRelease && bowReady(p) && drawn >= releaseAt()) {
                mc.options.keyUse.setDown(false);
                mc.gameMode.releaseUsingItem(p);
                cartAtLanding(mc, drawn);
                drawn = 0;
            }
            return;
        }
        int ticks = drawn;
        drawn = 0;
        // under 3 ticks the game does not fire an arrow
        if (ticks >= 3 && p.getInventory().getSelectedSlot() == drawSlot && bowReady(p)) cartAtLanding(mc, ticks);
    }

    private static boolean bowReady(LocalPlayer p) {
        return Config.bow && hasKit(p) && p.getXRot() >= 12;
    }

    /** Puts the rail and cart where the arrow is going to land. */
    private static void cartAtLanding(Minecraft mc, int ticks) {
        LocalPlayer p = mc.player;
        BlockPos spot = spot(p, predictArrow(p, ticks));
        if (spot == null) {
            say(p, "skipped: no room for a rail where the arrow lands");
            return;
        }
        if (!inReach(p, spot)) {
            say(p, "skipped: arrow lands out of reach");
            return;
        }
        begin(p, false);
        railPos = spot;
        step(mc);
    }

    /** Same motion as a vanilla arrow: move, then drag 0.99, then gravity 0.05. */
    private static BlockHitResult predictArrow(LocalPlayer p, int ticks) {
        float t = ticks / 20f;
        float power = Math.min(1f, (t * t + 2 * t) / 3f);
        Vec3 pos = p.getEyePosition().add(0, -0.1, 0);
        Vec3 own = p.getDeltaMovement();
        Vec3 vel = p.getLookAngle().scale(power * 3).add(own.x, p.onGround() ? 0 : own.y, own.z);
        for (int i = 0; i < 100; i++) {
            Vec3 next = pos.add(vel);
            BlockHitResult hit = p.level().clip(new ClipContext(pos, next,
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
            if (hit.getType() == HitResult.Type.BLOCK) return hit;
            pos = next;
            vel = vel.scale(0.99).add(0, -0.05, 0);
        }
        return null;
    }

    /** The air block a rail can go in for this hit (top or side of a block), or null. */
    private static BlockPos spot(LocalPlayer p, HitResult result) {
        if (!(result instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return null;
        BlockPos pos = p.level().getBlockState(hit.getBlockPos()).canBeReplaced()
                ? hit.getBlockPos() : hit.getBlockPos().relative(hit.getDirection());
        if (canRail(p, pos)) return pos;
        return canRail(p, pos.below()) ? pos.below() : null;
    }

    private static boolean canRail(LocalPlayer p, BlockPos pos) {
        return p.level().getBlockState(pos).canBeReplaced()
                && p.level().getBlockState(pos.below()).isFaceSturdy(p.level(), pos.below(), Direction.UP);
    }

    private static boolean inReach(LocalPlayer p, BlockPos pos) {
        return p.getEyePosition().distanceTo(Vec3.atBottomCenterOf(pos)) <= p.blockInteractionRange();
    }

    /** A click on the top of the block under pos. */
    private static BlockHitResult floorOf(BlockPos pos) {
        return new BlockHitResult(Vec3.atBottomCenterOf(pos), Direction.UP, pos.below(), false);
    }

    private static Vec3 cartCentre() {
        return Vec3.atBottomCenterOf(railPos).add(0, 0.4, 0);
    }

    private static boolean startCrossbow(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (!Config.enabled || !Config.crossbow || !hasKit(p)) return false;
        int slot = find(p, s -> s.is(Items.CROSSBOW) && CrossbowItem.isCharged(s));
        if (slot < 0) return false;
        BlockPos spot = spot(p, mc.hitResult);
        if (find(p, s -> s.is(Items.FLINT_AND_STEEL)) < 0 || spot == null || !inReach(p, spot)) {
            say(p, "skipped: need flint and steel and a clear spot in reach");
            return false;
        }
        // fire goes one block from the cart, towards you, so the arrow flies through it
        Vec3 toMe = p.position().subtract(Vec3.atBottomCenterOf(spot));
        BlockPos fire = spot.relative(Direction.getApproximateNearest(toMe.x, 0, toMe.z));
        Vec3 centre = Vec3.atBottomCenterOf(spot).add(0, 0.4, 0);
        if (fire.equals(p.blockPosition()) || !canRail(p, fire)
                || new AABB(fire).clip(p.getEyePosition(), centre).isEmpty()) {
            say(p, "skipped: no good fire spot, step back a block");
            return false;
        }
        mc.options.keyUse.setDown(false);
        begin(p, true);
        bowSlot = slot;
        railPos = spot;
        firePos = fire;
        return true;
    }

    private static void begin(LocalPlayer p, boolean isCrossbow) {
        crossbow = isCrossbow;
        oldSlot = p.getInventory().getSelectedSlot();
        railPos = null;
        stage = 1;
        modSlot = oldSlot;
        wait = 0;
        timeout = 60;
    }

    private static void say(LocalPlayer p, String text) {
        if (Config.messages) p.sendOverlayMessage(Component.literal("Better Carting " + text));
    }

    private static boolean hasKit(LocalPlayer p) {
        return find(p, s -> s.is(ItemTags.RAILS)) >= 0 && find(p, s -> s.is(Items.TNT_MINECART)) >= 0;
    }

    private static void step(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (Config.hotbarInterrupt && p.getInventory().getSelectedSlot() != modSlot) {
            reset(); // you picked another slot, so keep it
            return;
        }
        if (mouseMoved) {
            finish(p); // you looked away: stop, no snap and no shot
            return;
        }
        if (--timeout <= 0) {
            String[] why = {"", "rail not placed", "cart not placed", "fire not lit", "aim didn't settle"};
            say(p, "stopped: " + why[stage]);
            finish(p);
            return;
        }
        if (wait > 0) { wait--; return; }

        if (stage == 1) {
            if (use(mc, s -> s.is(ItemTags.RAILS), floorOf(railPos))) next(mc, 2);
        } else if (stage == 2) {
            BlockHitResult onRail = new BlockHitResult(
                    Vec3.atBottomCenterOf(railPos).add(0, 0.125, 0), Direction.UP, railPos, false);
            if (!use(mc, s -> s.is(Items.TNT_MINECART), onRail)) return; // retry until timeout
            if (crossbow) next(mc, 3);
            else finish(p);
        } else if (stage == 3) {
            if (!use(mc, s -> s.is(Items.FLINT_AND_STEEL), floorOf(firePos))) return;
            aimAtCart(p);
            next(mc, 4);
        } else {
            aimAtCart(p); // you can still walk, so keep the aim on the cart
            if (p.getDeltaMovement().horizontalDistanceSqr() > 0.001) {
                // walking: don't wait for the glide, lock on and shoot now
                p.setYRot(wantYaw);
                p.setXRot(wantPitch);
            } else if (Math.abs(Mth.wrapDegrees(wantYaw - p.getYRot())) > 1.5f
                    || Math.abs(wantPitch - p.getXRot()) > 1.5f) {
                return;
            }
            select(p, bowSlot);
            mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
            finish(p);
        }
    }

    private static void aimAtCart(LocalPlayer p) {
        Vec3 d = cartCentre().subtract(p.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(d.z, d.x)) - 90f;
        wantYaw = p.getYRot() + Mth.wrapDegrees(yaw - p.getYRot());
        wantPitch = (float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
    }

    /** True while a cart is being placed, so the mouse is ignored. */
    public static boolean busy() {
        return stage != 0;
    }

    /** With no delay set, the next step runs in the same tick. */
    private static void next(Minecraft mc, int s) {
        stage = s;
        wait = crossbow ? Config.crossDelay : Config.bowDelay;
        if (wait == 0) step(mc);
    }

    /** Called every frame, scaled by frame time so FPS does not change the speed. */
    public static void smoothAim() {
        long now = System.nanoTime();
        float frames = Math.min(6f, (now - lastFrame) / 16_666_667f); // in 60 FPS frames
        lastFrame = now;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || mouseMoved) return;
        float max = Config.aimSpeed / 4.0f * frames;
        float ease = 1f - (float) Math.pow(1f - Config.smoothing, frames);
        if (wantYaw != null) {
            float diff = Mth.wrapDegrees(wantYaw - p.getYRot());
            p.setYRot(p.getYRot() + Math.clamp(diff * ease, -max, max));
        }
        if (wantPitch != null) {
            float diff = wantPitch - p.getXRot();
            p.setXRot(p.getXRot() + Math.clamp(diff * ease, -max, max));
        }
    }

    private static boolean use(Minecraft mc, Predicate<ItemStack> item, BlockHitResult hit) {
        int slot = find(mc.player, item);
        if (slot < 0) return false;
        select(mc.player, slot);
        boolean ok = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, hit).consumesAction();
        if (ok) mc.player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, false);
        return ok;
    }

    private static void select(LocalPlayer p, int slot) {
        p.getInventory().setSelectedSlot(slot);
        modSlot = slot;
    }

    /** Called with the raw mouse movement while busy. True if the mouse should stay locked. */
    public static boolean lockLook(double dx, double dy) {
        if (!Config.aimInterrupt) return true;
        mouseTravel += Math.abs(dx) + Math.abs(dy);
        // a small bump does not count
        if (mouseTravel > 10) mouseMoved = true;
        return !mouseMoved;
    }

    private static int find(LocalPlayer p, Predicate<ItemStack> item) {
        for (int i = 0; i < 9; i++) {
            if (item.test(p.getInventory().getItem(i))) return i;
        }
        return -1;
    }

    private static void finish(LocalPlayer p) {
        p.getInventory().setSelectedSlot(oldSlot);
        reset();
    }

    private static void reset() {
        stage = 0;
        mouseMoved = false;
        mouseTravel = 0;
        wantYaw = null;
        wantPitch = null;
    }
}
