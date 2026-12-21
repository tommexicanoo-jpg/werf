package com.example.endcityfinder;

import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.function.IntConsumer;

public class FinderConfigScreen extends Screen {
    private final Screen parent;

    public FinderConfigScreen(Screen parent) {
        super(Component.literal("End City Finder"));
        this.parent = parent;
    }

    private static Component toggleLabel(String name, boolean value) {
        return Component.literal(name + ": " + (value ? "SI" : "NO"));
    }

    @Override
    protected void init() {
        FinderConfig cfg = FinderConfig.get();
        int x = this.width / 2 - 100;
        int y = this.height / 4;

        // Boton activar / desactivar
        addRenderableWidget(Button.builder(toggleLabel("Mod activado", cfg.enabled), b -> {
            cfg.enabled = !cfg.enabled;
            b.setMessage(toggleLabel("Mod activado", cfg.enabled));
        }).bounds(x, y, 200, 20).build());

        // Minimo de cofres (1-20)
        addRenderableWidget(new IntSlider(x, y + 26, 200, 20, "Minimo de cofres", 1, 20,
                cfg.minChests, v -> cfg.minChests = v));

        // Volumen de la campana (0-100)
        addRenderableWidget(new IntSlider(x, y + 52, 200, 20, "Volumen campana %", 0, 100,
                cfg.volume, v -> cfg.volume = v));

        // Rastro de particulas
        addRenderableWidget(Button.builder(toggleLabel("Rastro hacia el cofre", cfg.trail), b -> {
            cfg.trail = !cfg.trail;
            b.setMessage(toggleLabel("Rastro hacia el cofre", cfg.trail));
        }).bounds(x, y + 78, 200, 20).build());

        // Limpiar avisos y objetivos
        addRenderableWidget(Button.builder(Component.literal("Limpiar avisos y rastro"), b -> EndCityFinderClient.reset())
                .bounds(x, y + 104, 200, 20).build());

        // Listo
        addRenderableWidget(Button.builder(Component.literal("Listo"), b -> onClose())
                .bounds(x, y + 134, 200, 20).build());
    }

    @Override
    public void onClose() {
        FinderConfig.save();
        this.minecraft.setScreen(parent);
    }

    private static class IntSlider extends AbstractSliderButton {
        private final String label;
        private final int min, max;
        private final IntConsumer consumer;

        IntSlider(int x, int y, int w, int h, String label, int min, int max, int current, IntConsumer consumer) {
            super(x, y, w, h, Component.empty(), (current - min) / (double) (max - min));
            this.label = label;
            this.min = min;
            this.max = max;
            this.consumer = consumer;
            updateMessage();
        }

        private int intValue() {
            return min + (int) Math.round(this.value * (max - min));
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal(label + ": " + intValue()));
        }

        @Override
        protected void applyValue() {
            consumer.accept(intValue());
        }
    }
}
