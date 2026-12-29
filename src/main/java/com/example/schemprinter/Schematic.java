package com.example.schemprinter;

import net.minecraft.block.BlockState;
import net.minecraft.command.argument.BlockArgumentParser;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.NbtSizeTracker;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Loads Sponge .schem (v2 and v3). Block orientation properties are read but placement ignores them. */
public class Schematic {
    public record Entry(BlockPos rel, BlockState state) {}

    public final List<Entry> entries = new ArrayList<>();
    public int width, height, length;

    public static Schematic load(Path file) throws Exception {
        NbtCompound root = NbtIo.readCompressed(file, NbtSizeTracker.ofUnlimitedBytes());
        if (root.contains("Schematic", NbtElement.COMPOUND_TYPE)) root = root.getCompound("Schematic");

        Schematic s = new Schematic();
        s.width = root.getShort("Width") & 0xFFFF;
        s.height = root.getShort("Height") & 0xFFFF;
        s.length = root.getShort("Length") & 0xFFFF;

        NbtCompound paletteTag;
        byte[] data;
        if (root.contains("Blocks", NbtElement.COMPOUND_TYPE)) { // v3
            NbtCompound blocks = root.getCompound("Blocks");
            paletteTag = blocks.getCompound("Palette");
            data = blocks.getByteArray("Data");
        } else { // v2
            paletteTag = root.getCompound("Palette");
            data = root.getByteArray("BlockData");
        }

        Map<Integer, BlockState> palette = new HashMap<>();
        for (String key : paletteTag.getKeys()) {
            BlockState st = BlockArgumentParser
                    .block(Registries.BLOCK.getReadOnlyWrapper(), key, false).blockState();
            palette.put(paletteTag.getInt(key), st);
        }

        int i = 0, idx = 0;
        while (i < data.length) {
            int value = 0, shift = 0, b;
            do {
                b = data[i++];
                value |= (b & 0x7F) << shift;
                shift += 7;
            } while ((b & 0x80) != 0 && i < data.length);
            int x = idx % s.width;
            int z = (idx / s.width) % s.length;
            int y = idx / (s.width * s.length);
            idx++;
            BlockState st = palette.get(value);
            if (st == null || st.isAir()) continue;
            s.entries.add(new Entry(new BlockPos(x, y, z), st));
        }
        // bottom layer first so blocks always have support
        s.entries.sort((a, b) -> Integer.compare(a.rel().getY(), b.rel().getY()));
        return s;
    }
}
