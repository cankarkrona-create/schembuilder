package com.example.schemprinter;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.BlockState;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.network.packet.c2s.play.PickFromInventoryC2SPacket;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

import java.nio.file.Files;
import java.nio.file.Path;

public class SchemPrinter implements ClientModInitializer {
    private static final double REACH_SQ = 4.0 * 4.0;
    private static final int DELAY_TICKS = 2;

    static Schematic schematic;
    static String loadedName = null;
    static String lastError = null;
    static BlockPos origin;
    static boolean running;
    static int placed;
    private static int cooldown;
    private static KeyBinding openKey;

    public static Path dir() {
        Path d = FabricLoader.getInstance().getGameDir().resolve("schematics");
        try { Files.createDirectories(d); } catch (Exception ignored) {}
        return d;
    }

    public static void load(Path file) {
        try {
            schematic = Schematic.load(file);
            loadedName = file.getFileName().toString();
            lastError = null;
        } catch (Exception e) {
            schematic = null; loadedName = null;
            lastError = "Could not load: " + e.getClass().getSimpleName();
        }
    }

    public static void start() {
        MinecraftClient mc = MinecraftClient.getInstance();
        if (schematic == null || mc.player == null) return;
        origin = mc.player.getBlockPos();
        placed = 0;
        running = true;
    }

    public static void stop() { running = false; }

    public static String status() {
        if (lastError != null) return lastError;
        if (running) return "Building " + loadedName + "... placed " + placed;
        if (loadedName == null) return "Pick a schematic (or drag a .schem file into this window)";
        return "Selected: " + loadedName + " (" + schematic.entries.size() + " blocks). Stand at the corner and press Build.";
    }

    @Override
    public void onInitializeClient() {
        dir();
        openKey = KeyBindingHelper.registerKeyBinding(
            new KeyBinding("key.schemprinter.open", InputUtil.Type.KEYSYM, 66 /* B */, "category.schemprinter"));
        ClientTickEvents.END_CLIENT_TICK.register(SchemPrinter::tick);
    }

    private static void tick(MinecraftClient mc) {
        while (openKey.wasPressed()) mc.setScreen(new PrinterScreen());
        if (!running || mc.player == null || mc.world == null || mc.interactionManager == null) return;
        if (cooldown-- > 0) return;
        cooldown = DELAY_TICKS;

        ClientPlayerEntity player = mc.player;
        World world = mc.world;
        boolean remaining = false;

        for (Schematic.Entry e : schematic.entries) {
            BlockPos pos = origin.add(e.rel());
            BlockState current = world.getBlockState(pos);
            if (current.getBlock() == e.state().getBlock()) continue;
            if (!current.isReplaceable()) continue;
            remaining = true;

            if (player.getEyePos().squaredDistanceTo(Vec3d.ofCenter(pos)) > REACH_SQ) continue;
            Item item = e.state().getBlock().asItem();
            int slot = findSlot(player, item);
            if (slot < 0) continue;
            Direction face = findSupport(world, pos);
            if (face == null) continue;

            selectSlot(mc, player, slot);
            BlockPos neighbor = pos.offset(face);
            Direction hitFace = face.getOpposite();
            Vec3d hit = Vec3d.ofCenter(neighbor).add(Vec3d.of(hitFace.getVector()).multiply(0.5));
            mc.interactionManager.interactBlock(player, Hand.MAIN_HAND,
                    new BlockHitResult(hit, hitFace, neighbor, false));
            player.swingHand(Hand.MAIN_HAND);
            placed++;
            return;
        }
        if (!remaining) running = false;
    }

    private static Direction findSupport(World world, BlockPos pos) {
        for (Direction d : new Direction[]{Direction.DOWN, Direction.NORTH, Direction.SOUTH,
                Direction.EAST, Direction.WEST, Direction.UP}) {
            BlockState n = world.getBlockState(pos.offset(d));
            if (!n.isAir() && n.getFluidState().isEmpty()) return d;
        }
        return null;
    }

    private static int findSlot(ClientPlayerEntity player, Item item) {
        for (int i = 0; i < 36; i++) {
            ItemStack st = player.getInventory().getStack(i);
            if (!st.isEmpty() && st.isOf(item)) return i;
        }
        return -1;
    }

    private static void selectSlot(MinecraftClient mc, ClientPlayerEntity player, int slot) {
        if (slot < 9) {
            player.getInventory().selectedSlot = slot;
            mc.getNetworkHandler().sendPacket(new UpdateSelectedSlotC2SPacket(slot));
        } else {
            player.getInventory().swapSlotWithHotbar(slot);
            mc.getNetworkHandler().sendPacket(new PickFromInventoryC2SPacket(slot));
        }
    }
}
