package dev.autoanchor;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Sequence (all inside the client tick that handled the right-click):
 *   1. vanilla places the anchor            (already done by the original call)
 *   2. select Glowstone slot, use on anchor (charge)
 *   3. select hotbar slot 9, use on anchor  (detonate)
 *
 * Slot changes go through Inventory#setSelectedSlot; MultiPlayerGameMode#useItemOn
 * itself sends the vanilla ServerboundSetCarriedItemPacket before each use, so
 * client HUD and server selection stay in sync. No custom packets are built.
 */
public final class AutoAnchor {
    private static final int DETONATE_SLOT = 8; // hotbar slot 9
    private static final int COOLDOWN_TICKS = 5;

    private static boolean busy;
    private static boolean armed;
    private static boolean anchorAtClicked;
    private static boolean anchorAtRel;
    private static long lastRun = Long.MIN_VALUE / 2;

    private AutoAnchor() {}

    /** Called before the vanilla right-click on a block. */
    public static void before(LocalPlayer p, InteractionHand hand, BlockHitResult hit) {
        armed = false;
        if (busy || hand != InteractionHand.MAIN_HAND) return;
        if (!p.getMainHandItem().is(Items.RESPAWN_ANCHOR)) return;
        Level level = p.level();
        if (level.getGameTime() - lastRun < COOLDOWN_TICKS) return;
        BlockPos clicked = hit.getBlockPos();
        anchorAtClicked = level.getBlockState(clicked).is(Blocks.RESPAWN_ANCHOR);
        anchorAtRel = level.getBlockState(clicked.relative(hit.getDirection())).is(Blocks.RESPAWN_ANCHOR);
        armed = true;
    }

    /** Called after the vanilla right-click returned (client-side prediction already applied). */
    public static void after(MultiPlayerGameMode gm, LocalPlayer p, InteractionHand hand,
                             BlockHitResult hit, InteractionResult result) {
        if (!armed) return;
        armed = false;
        if (busy || !result.consumesAction()) return;

        Level level = p.level();
        if (level.dimension() == Level.NETHER) return; // anchors set spawn there instead of exploding

        // Which block did the anchor actually get placed into?
        BlockPos clicked = hit.getBlockPos();
        BlockPos rel = clicked.relative(hit.getDirection());
        BlockPos pos;
        if (!anchorAtRel && level.getBlockState(rel).is(Blocks.RESPAWN_ANCHOR)) pos = rel;
        else if (!anchorAtClicked && level.getBlockState(clicked).is(Blocks.RESPAWN_ANCHOR)) pos = clicked;
        else return; // nothing was placed -> do nothing

        Inventory inv = p.getInventory();
        int glow = -1;
        for (int i = 0; i < 9; i++) {
            if (inv.getItem(i).is(Items.GLOWSTONE)) { glow = i; break; }
        }
        if (glow < 0) { msg(p, "AutoAnchor: no Glowstone in hotbar"); return; }
        if (inv.getItem(DETONATE_SLOT).is(Items.GLOWSTONE)) {
            msg(p, "AutoAnchor: slot 9 must not hold Glowstone");
            return;
        }

        // Click on the anchor face that points toward the player (a surface they could actually see).
        Vec3 center = Vec3.atCenterOf(pos);
        Direction face = nearestFace(p.getEyePosition().subtract(center));
        Vec3 loc = center.add(face.getStepX() * 0.5, face.getStepY() * 0.5, face.getStepZ() * 0.5);
        BlockHitResult anchorHit = new BlockHitResult(loc, face, pos, false);

        busy = true;
        try {
            lastRun = level.getGameTime();
            inv.setSelectedSlot(glow);          // visible hotbar switch to Glowstone
            use(gm, p, anchorHit);              // charge
            inv.setSelectedSlot(DETONATE_SLOT); // visible hotbar switch to slot 9
            use(gm, p, anchorHit);              // detonate
        } finally {
            busy = false;
        }
    }

    private static void use(MultiPlayerGameMode gm, LocalPlayer p, BlockHitResult hit) {
        // useItemOn syncs the selected slot (vanilla carried-item packet) before sending the use packet.
        InteractionResult r = gm.useItemOn(p, InteractionHand.MAIN_HAND, hit);
        if (r.consumesAction()) p.swing(InteractionHand.MAIN_HAND);
    }

    private static Direction nearestFace(Vec3 d) {
        double ax = Math.abs(d.x), ay = Math.abs(d.y), az = Math.abs(d.z);
        if (ax >= ay && ax >= az) return d.x > 0 ? Direction.EAST : Direction.WEST;
        if (ay >= az) return d.y > 0 ? Direction.UP : Direction.DOWN;
        return d.z > 0 ? Direction.SOUTH : Direction.NORTH;
    }

    private static void msg(LocalPlayer p, String s) {
        p.displayClientMessage(Component.literal(s), true);
    }
}
