package dev.holyalt.pocketsun.client;

import java.util.Random;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Финальная сцена, нарисованная кодом (время в тиках):
 * белая вспышка, сверхновая поглощает Землю, затем вселенная живёт дальше без неё.
 */
public class FinaleScreen extends Screen {
    private static final int FLASH_END = 60;
    private static final int NOVA_END = 260;
    private static final int END = 600;

    private int age;
    private boolean buttonAdded;

    public FinaleScreen() {
        super(Component.translatable("pocketsun.finale.title"));
    }

    @Override
    public void tick() {
        age++;
        if (age >= END) {
            addContinueButton();
        }
    }

    @Override
    protected void init() {
        buttonAdded = false;
        if (age >= END) {
            addContinueButton();
        }
    }

    private void addContinueButton() {
        if (buttonAdded) {
            return;
        }
        buttonAdded = true;
        addRenderableWidget(Button.builder(Component.translatable("pocketsun.finale.continue"),
                        button -> minecraft.setScreen(null))
                .bounds(width / 2 - 100, height - 32, 200, 20).build());
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        float time = age + partialTick;
        g.fill(0, 0, width, height, 0xFF02020A);
        drawStars(g, time);
        int cx = width / 2;
        int cy = height / 2;
        if (time < NOVA_END) {
            drawNova(g, cx, cy, time);
        } else {
            drawUniverse(g, time);
        }
        if (time < FLASH_END) {
            int alpha = (int) (255 * (1 - time / FLASH_END));
            if (alpha > 3) {
                g.fill(0, 0, width, height, alpha << 24 | 0xFFFFFF);
            }
        }
        if (time > NOVA_END + 40) {
            caption(g, "pocketsun.finale.earth_gone", height / 4, time - NOVA_END - 40);
        }
        if (time > NOVA_END + 180) {
            caption(g, "pocketsun.finale.universe_lives", height * 3 / 4, time - NOVA_END - 180);
        }
    }

    private void drawStars(GuiGraphics g, float time) {
        Random random = new Random(42);
        for (int i = 0; i < 350; i++) {
            float speed = 0.02F + random.nextFloat() * 0.12F;
            int x = (int) ((random.nextInt(4000) + time * speed) % width);
            int y = random.nextInt(Math.max(1, height));
            int light = 120 + (int) (100 * Math.abs(Math.sin(time * 0.05 + i)));
            int size = i % 37 == 0 ? 2 : 1;
            g.fill(x, y, x + size, y + size, 0xFF000000 | light << 16 | light << 8 | Math.min(255, light + 30));
        }
    }

    /** Земля слева от Солнца; ударная волна доходит до неё и разбивает на осколки. */
    private void drawNova(GuiGraphics g, int cx, int cy, float time) {
        float progress = Math.max(0, time - FLASH_END) / (NOVA_END - FLASH_END);
        int earthX = cx - width / 4;
        int wave = (int) (progress * progress * width);
        boolean hit = wave > width / 4;
        if (!hit) {
            disc(g, earthX, cy, 18, 0xFF2D6CDF);
            disc(g, earthX - 5, cy - 4, 7, 0xFF3FA34D);
            disc(g, earthX + 7, cy + 6, 5, 0xFF3FA34D);
        } else {
            Random random = new Random(7);
            float spread = (wave - width / 4F) * 0.5F;
            for (int i = 0; i < 90; i++) {
                double angle = random.nextDouble() * Math.PI * 2;
                double distance = random.nextInt(18) + spread * (0.4 + random.nextDouble());
                int x = (int) (earthX - spread * 0.4 + Math.cos(angle) * distance);
                int y = (int) (cy + Math.sin(angle) * distance);
                g.fill(x, y, x + 3, y + 3, i % 3 == 0 ? 0xFFFF9A3C : 0xFF6B4A36);
            }
        }
        float fade = progress < 0.7F ? 1 : (1 - progress) / 0.3F;
        disc(g, cx, cy, wave, color(0x50, 0xFF5A1F, fade));
        disc(g, cx, cy, wave * 2 / 3, color(0x80, 0xFFB52E, fade));
        disc(g, cx, cy, 10 + wave / 4, color(0xFF, 0xFFF4C2, fade));
    }

    /** Туманности, галактики и кометы: всё идёт своим чередом, Земли нет. */
    private void drawUniverse(GuiGraphics g, float time) {
        galaxy(g, width / 4, height / 2, time * 0.006F, 0x9C7BFF);
        galaxy(g, width * 3 / 4, height / 3, -time * 0.004F, 0x5BD0E0);
        galaxy(g, width * 2 / 3, height * 4 / 5, time * 0.009F, 0xFF8FB0);
        int head = (int) (time * 3 % (width + 200)) - 100;
        for (int i = 0; i < 25; i++) {
            int x = head - i * 3;
            int y = height / 6 + x / 8;
            g.fill(x, y, x + 2, y + 2, (255 - i * 10) << 24 | 0xCFEFFF);
        }
        // остаток сверхновой
        disc(g, width / 2, height / 2, 14, 0x30FF7A2F);
        disc(g, width / 2, height / 2, 3, 0xFFDDEEFF);
    }

    private void galaxy(GuiGraphics g, int cx, int cy, float turn, int rgb) {
        for (int i = 0; i < 120; i++) {
            double radius = i * 0.45;
            double angle = turn + i * 0.17 + (i % 2) * Math.PI;
            int x = cx + (int) (Math.cos(angle) * radius);
            int y = cy + (int) (Math.sin(angle) * radius * 0.55);
            g.fill(x, y, x + 2, y + 2, (230 - i) << 24 | rgb);
        }
    }

    private static int color(int alpha, int rgb, float fade) {
        return (int) (alpha * Math.max(0, Math.min(1, fade))) << 24 | rgb;
    }

    private void disc(GuiGraphics g, int cx, int cy, int radius, int argb) {
        if (argb >>> 24 == 0) {
            return;
        }
        for (int dy = Math.max(-radius, -cy); dy <= Math.min(radius, height - cy); dy++) {
            int half = (int) Math.sqrt((double) radius * radius - (double) dy * dy);
            g.fill(cx - half, cy + dy, cx + half, cy + dy + 1, argb);
        }
    }

    private void caption(GuiGraphics g, String key, int y, float since) {
        int alpha = (int) Math.min(255, since * 4);
        if (alpha > 8) {
            g.drawCenteredString(font, Component.translatable(key), width / 2, y, alpha << 24 | 0xFFFFFF);
        }
    }
}
