package com.example.schemprinter;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public class PrinterScreen extends Screen {
    private final List<Path> files = new ArrayList<>();

    public PrinterScreen() { super(Text.literal("Schematic Printer")); }

    @Override
    protected void init() { refresh(); }

    private static long modified(Path p) {
        try { return Files.getLastModifiedTime(p).toMillis(); } catch (Exception e) { return 0; }
    }

    private void refresh() {
        clearChildren();
        files.clear();
        try (Stream<Path> s = Files.list(SchemPrinter.dir())) {
            s.filter(p -> p.getFileName().toString().endsWith(".schem"))
             .sorted(Comparator.comparingLong(PrinterScreen::modified).reversed())
             .limit(8).forEach(files::add);
        } catch (Exception ignored) {}

        int y = 50;
        for (Path p : files) {
            String name = p.getFileName().toString();
            String label = name.equals(SchemPrinter.loadedName) ? "> " + name : name;
            addDrawableChild(ButtonWidget.builder(Text.literal(label), b -> {
                SchemPrinter.load(p);
                refresh();
            }).dimensions(width / 2 - 110, y, 220, 20).build());
            y += 22;
        }
        addDrawableChild(ButtonWidget.builder(Text.literal("BUILD"), b -> {
            SchemPrinter.start();
            close();
        }).dimensions(width / 2 - 110, height - 40, 105, 20).build());
        addDrawableChild(ButtonWidget.builder(Text.literal("Stop"), b -> {
            SchemPrinter.stop();
            refresh();
        }).dimensions(width / 2 + 5, height - 40, 105, 20).build());
    }

    @Override
    public void onFilesDropped(List<Path> paths) {
        for (Path p : paths) {
            if (!p.getFileName().toString().endsWith(".schem")) continue;
            try {
                Path dest = SchemPrinter.dir().resolve(p.getFileName());
                Files.copy(p, dest, StandardCopyOption.REPLACE_EXISTING);
                SchemPrinter.load(dest);
            } catch (Exception ignored) {}
        }
        refresh();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        renderBackground(ctx, mouseX, mouseY, delta);
        super.render(ctx, mouseX, mouseY, delta);
        ctx.drawCenteredTextWithShadow(textRenderer, title, width / 2, 15, 0xFFFFFF);
        ctx.drawCenteredTextWithShadow(textRenderer, Text.literal(SchemPrinter.status()), width / 2, 32, 0xAAAAAA);
    }
}
