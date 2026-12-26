package de.deansaura;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Das Aura-Menü mit Seitenleiste. */
public class AuraScreen extends Screen {
    private static final int PANEL = 0xF5241B3A, SIDE = 0xFF1B142D, CARD = 0xFF33284F,
        SELECTED = 0xFF5A3A72, LINE = 0xFF4D3D6E, MUTED = 0xFFAA9CC8, SOFT = 0xFFE6DCF7,
        TXT = 0xFFFFFFFF, GOLD = 0xFFFFE08A, GOLD_DARK = 0xFFFF9ED2, GREEN = 0xFF7CF0B8;
    private static final String[] PAGES = {"Start", "PvP", "Cosmetics", "Color Saturation", "Wetter", "Himmel", "Einstellungen"};
    private static final Item[] ICONS = {Items.OAK_DOOR, Items.DIAMOND_SWORD, Items.GOLDEN_HELMET, Items.RABBIT_FOOT, Items.WATER_BUCKET, Items.ENDER_EYE, Items.COMPARATOR};
    private static int scroll;
    private boolean dragging;
    private static String page = "Start";

    /** Alles Klickbare wird beim Zeichnen gemerkt. */
    private record Button(int x, int y, int w, int h, Runnable action) { }
    private final List<Button> buttons = new ArrayList<>();
    private boolean waitingForKey;
    private boolean colors;

    public AuraScreen() { super(Text.literal("Oster Utils")); }

    @Override
    public boolean shouldPause() { return false; }

    @Override
    public void renderBackground(DrawContext c, int mouseX, int mouseY, float delta) {
        c.fill(0, 0, width, height, 0x90000000);
    }

    @Override
    public void render(DrawContext c, int mouseX, int mouseY, float delta) {
        super.render(c, mouseX, mouseY, delta);
        buttons.clear();
        int accent = AuraMod.ACCENTS[AuraMod.accent];
        int w = Math.min(520, width - 8), h = Math.min(300, height - 8);
        int x = (width - w) / 2, y = (height - h) / 2;
        int side = 100;

        // Fenster und Seitenleiste
        c.fill(0, 0, width, height, 0x77000000);
        c.fill(x + 3, y + 3, x + w + 3, y + h + 3, 0x66000000);
        box(c, x, y, w, h, GOLD_DARK, PANEL);
        c.fillGradient(x + 2, y + 2, x + w - 2, y + h - 2, 0xF52E2250, 0xF5171029);
        c.fill(x + 1, y + 2, x + side, y + h - 2, SIDE);
        int[] pastel = {0xFFFF9ED2, 0xFFFFE08A, 0xFF7CF0B8, 0xFF8FD0FF, 0xFFB48CFF};
        for (int i = 0; i < 5; i++) c.fill(x + 2 + i * (w - 4) / 5, y + 1, x + 2 + (i + 1) * (w - 4) / 5, y + 3, pastel[i]);
        c.fill(x + side, y + 1, x + side + 1, y + h - 1, LINE);
        c.drawItem(new ItemStack(Items.EGG), x + 6, y + 6);
        c.drawTextWithShadow(textRenderer, "OSTER UTILS", x + 26, y + 6, GOLD);
        small(c, "by Ost3rHase", x + 26, y + 17, GOLD_DARK, 0.75f);

        int sy = y + 30;
        for (int i = 0; i < PAGES.length; i++) {
            String name = PAGES[i];
            String head = switch (name) {
                case "PvP" -> "KAMPF";
                case "Cosmetics" -> "VISUAL";
                case "Wetter" -> "WELT";
                case "Einstellungen" -> "MEHR";
                default -> null;
            };
            if (head != null) {
                small(c, head, x + 8, sy + 2, MUTED, 0.75f);
                sy += 9;
            }
            boolean on = name.equals(page) && !colors;
            boolean hover = inside(mouseX, mouseY, x + 4, sy, side - 8, 14);
            if (on) {
                box(c, x + 4, sy, side - 8, 14, GOLD_DARK, SELECTED);
                c.fill(x + 1, sy + 2, x + 3, sy + 12, GOLD);
            }
            else if (hover) c.fill(x + 4, sy, x + side - 4, sy + 14, CARD);
            icon(c, ICONS[i], x + 9, sy + 2, 10);
            c.drawTextWithShadow(textRenderer, name, x + 23, sy + 3, on ? TXT : SOFT);
            button(x + 4, sy, side - 8, 14, () -> { page = name; scroll = 0; colors = false; waitingForKey = false; });
            sy += 14;
        }

        // Spielerbox unten links (nur wenn Platz ist)
        if (y + h - 26 >= sy) {
            box(c, x + 4, y + h - 26, side - 8, 22, LINE, CARD);
            c.drawItem(new ItemStack(Items.PLAYER_HEAD), x + 7, y + h - 23);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(client.getSession().getUsername(), side - 36),
                x + 27, y + h - 23, TXT);
            small(c, "Mod aktiv", x + 27, y + h - 12, GREEN, 0.75f);
        }

        // Kopfzeile
        int cx = x + side + 8, cw = w - side - 16;
        String title = colors ? "Color" : page;
        c.drawTextWithShadow(textRenderer, "Oster > " + title, cx, y + 9, TXT);
        chip(c, x + w - 22, y + 4, 18, "X", TXT, mouseX, mouseY, () -> {
            waitingForKey = false;
            if (colors) colors = false;
            else if (page.equals("Start")) close();
            else page = "Start";
        });
        chip(c, x + w - 64, y + 4, 38, "Color", accent, mouseX, mouseY, () -> colors = true);
        String fps = client.getCurrentFps() + " FPS";
        int fw = textRenderer.getWidth(fps) + 10;
        if (cw > textRenderer.getWidth("Oster > " + title) + fw + 68) {
            box(c, x + w - 68 - fw, y + 4, fw, 18, GOLD_DARK, CARD);
            c.drawTextWithShadow(textRenderer, fps, x + w - 63 - fw, y + 9, GOLD);
        }

        // Banner
        int by = y + 26;
        box(c, cx, by, cw, 36, GOLD_DARK, CARD);
        c.fillGradient(cx + 2, by + 2, cx + cw - 2, by + 34, 0xFF7B4FA8, 0xFF3B2A66);
        for (int i = 0; i < 16; i++) {
            int px = cx + 6 + (i * 53) % Math.max(1, cw - 12), py = by + 4 + (i * 13) % 27;
            c.fill(px, py, px + 1, py + 1, 0x88FFFFFF);
        }
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(cx + 8, by + 6);
        c.getMatrices().scale(1.35f, 1.35f);
        c.drawTextWithShadow(textRenderer, title, 0, 0, GOLD);
        c.getMatrices().popMatrix();
        c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(subtitle(title), cw - 40), cx + 8, by + 22, SOFT);
        int iconIndex = colors ? 3 : java.util.Arrays.asList(PAGES).indexOf(page);
        icon(c, ICONS[iconIndex], cx + cw - 30, by + 6, 24);

        // Überschrift über dem Inhalt
        int hy = by + 42;
        String section = title.toUpperCase(java.util.Locale.ROOT);
        c.fill(cx, hy, cx + 2, hy + 8, GOLD);
        c.drawTextWithShadow(textRenderer, section, cx + 6, hy, GOLD);
        c.fill(cx + 12 + textRenderer.getWidth(section), hy + 4, cx + cw, hy + 5, GOLD_DARK);

        int top = hy + 13;
        if (colors) {
            int step = cw / 4;
            for (int i = 0; i < AuraMod.ACCENTS.length; i++) {
                int index = i;
                int bx = cx + (i % 4) * step, ry = top + (i / 4) * 30;
                box(c, bx, ry, step - 4, 26, i == AuraMod.accent ? TXT : LINE, AuraMod.ACCENTS[i]);
                if (i == AuraMod.accent) c.drawCenteredTextWithShadow(textRenderer, "✔", bx + (step - 4) / 2, ry + 9, TXT);
                button(bx, ry, step - 4, 26, () -> { AuraMod.accent = index; AuraMod.save(); });
            }
        } else if (page.equals("PvP")) {
            String[] mods = {"CPS", "Tasten", "Auto-Sprint"};
            String[] info = {"Zeigt deine Klicks pro Sekunde", "Zeigt W A S D auf dem Bildschirm", "Du sprintest automatisch"};
            for (int i = 0; i < mods.length; i++) {
                String mod = mods[i];
                boolean on = AuraMod.on(mod);
                int ry = top + i * 30;
                card(c, cx, ry, cw, 27, on, mouseX, mouseY, () -> AuraMod.toggle(mod));
                c.drawTextWithShadow(textRenderer, mod, cx + 8, ry + 5, TXT);
                small(c, info[i], cx + 8, ry + 17, MUTED, 0.75f);
                toggle(c, cx + cw - 30, ry + 8, on, accent);
            }
        } else if (page.equals("Cosmetics")) {
            // Eine lange Seite zum Scrollen: Flügel, dann Kreise, dann Pets
            int bottom = y + h - 4;
            String[] heads = {"FLÜGEL", "KREISE", "PETS"};
            String[][] lists = {Cosmetics.WINGS, Cosmetics.RINGS, Cosmetics.PETS};
            int[] chosen = {Cosmetics.wing, Cosmetics.ring, Cosmetics.pet};
            int step = cw / 4, high = 44;
            int total = 0;
            for (String[] list : lists) total += 14 + (list.length + 3) / 4 * high;
            scroll = Math.max(0, Math.min(scroll, total - (bottom - top)));

            c.enableScissor(cx, top, cx + cw, bottom);
            int line = top - scroll;
            for (int kind = 0; kind < 3; kind++) {
                box(c, cx, line + 1, 44, 12, GOLD_DARK, SELECTED);
                c.drawTextWithShadow(textRenderer, heads[kind], cx + 4, line + 3, GOLD);
                String info = chosen[kind] < 0 ? lists[kind].length + " Stück" : "✔ " + lists[kind][chosen[kind]];
                small(c, info, cx + 50, line + 4, chosen[kind] < 0 ? MUTED : GREEN, 0.75f);
                line += 14;
                for (int i = 0; i < lists[kind].length; i++) {
                    int type = kind, index = i;
                    int bx = cx + (i % 4) * step, ry = line + (i / 4) * high;
                    if (ry + high <= top || ry >= bottom) continue;
                    boolean on = chosen[kind] == i;
                    int from = Math.max(ry, top), to = Math.min(ry + high - 3, bottom);
                    boolean hover = inside(mouseX, mouseY, bx, from, step - 3, to - from);
                    box(c, bx, ry, step - 3, high - 3, on ? GOLD : hover ? GOLD_DARK : LINE, on || hover ? SELECTED : CARD);
                    c.fillGradient(bx + 2, ry + 2, bx + step - 5, ry + high - 13, 0x33FFFFFF, 0x00FFFFFF);
                    if (on) {
                        box(c, bx + step - 13, ry + 1, 9, 9, GREEN, GREEN);
                        small(c, "✔", bx + step - 11, ry + 3, 0xFF10301F, 0.75f);
                    }
                    picture(c, kind, i, bx + 2, ry + 2, step - 7, high - 15);
                    small(c, textRenderer.trimToWidth(lists[kind][i], (int) ((step - 6) / 0.6f)), bx + 3, ry + high - 11,
                        on ? GOLD : TXT, 0.6f);
                    if (to > from) button(bx, from, step - 3, to - from, () -> {
                        if (type == 0) Cosmetics.wing = Cosmetics.wing == index ? -1 : index;
                        else if (type == 1) Cosmetics.ring = Cosmetics.ring == index ? -1 : index;
                        else Cosmetics.pet = Cosmetics.pet == index ? -1 : index;
                        AuraMod.save();
                    });
                }
                line += (lists[kind].length + 3) / 4 * high;
            }
            c.disableScissor();

            // Scrollbalken
            int space = bottom - top;
            if (total > space) {
                int bar = Math.max(10, space * space / total);
                int pos = top + (space - bar) * scroll / (total - space);
                c.fill(cx + cw + 2, top, cx + cw + 4, bottom, LINE);
                c.fill(cx + cw + 2, pos, cx + cw + 4, pos + bar, GOLD);
            }
        } else if (page.equals("Color Saturation")) {
            int barX = cx + 6, barW = cw - 12, barY = top + 26;
            // Regler: klicken und ziehen
            if (dragging) {
                boolean held = GLFW.glfwGetMouseButton(client.getWindow().getHandle(), GLFW.GLFW_MOUSE_BUTTON_LEFT) == GLFW.GLFW_PRESS;
                if (held) {
                    double part = Math.max(0, Math.min(1, (mouseX - barX) / (double) barW));
                    AuraMod.saturation = (int) Math.round(part * 20) * 10;
                } else {
                    dragging = false;
                    AuraMod.save();
                }
            }
            box(c, cx, top, cw, 52, LINE, CARD);
            c.drawTextWithShadow(textRenderer, "Sättigung", cx + 8, top + 7, TXT);
            String value = AuraMod.saturation + " %";
            c.drawTextWithShadow(textRenderer, value, cx + cw - 8 - textRenderer.getWidth(value), top + 7, GOLD);
            for (int i = 0; i < barW; i++) c.fill(barX + i, barY, barX + i + 1, barY + 10, shade(i / (float) barW, AuraMod.saturation));
            int knob = barX + barW * AuraMod.saturation / 200;
            box(c, knob - 3, barY - 3, 7, 16, GOLD, TXT);
            small(c, "0 %", barX, barY + 16, MUTED, 0.75f);
            small(c, "100 %", barX + barW / 2 - 10, barY + 16, MUTED, 0.75f);
            small(c, "200 %", barX + barW - 20, barY + 16, MUTED, 0.75f);
            button(barX - 4, barY - 5, barW + 8, 20, () -> dragging = true);

            String[] names = {"Grau", "Normal", "Bunt"};
            int[] values = {0, 100, 160};
            for (int i = 0; i < 3; i++) {
                int preset = values[i];
                chip(c, cx + i * (cw / 3), top + 58, cw / 3 - 3, names[i], AuraMod.saturation == preset ? GOLD : SOFT,
                    mouseX, mouseY, () -> { AuraMod.saturation = preset; AuraMod.save(); });
            }
        } else if (page.equals("Wetter")) {
            for (int i = 0; i < AuraMod.WEATHER.length; i++) {
                int index = i;
                boolean on = AuraMod.weather == i;
                row(c, cx, top + i * 23, cw, AuraMod.WEATHER[i], on ? "✔" : "", on, accent, mouseX, mouseY,
                    () -> { AuraMod.weather = index; AuraMod.save(); });
            }
        } else if (page.equals("Einstellungen")) {
            String key = waitingForKey ? "> _ <" : AuraMod.openKey().getBoundKeyLocalizedText().getString();
            row(c, cx, top, cw, "Menü öffnen", key, waitingForKey, accent, mouseX, mouseY, () -> waitingForKey = true);
            c.drawTextWithShadow(textRenderer, waitingForKey ? "Taste drücken (Esc = Abbruch)" : "Klicken, dann Taste drücken",
                cx, top + 27, MUTED);
            row(c, cx, top + 40, cw, "Auf R-Shift zurücksetzen", "", false, accent, mouseX, mouseY,
                () -> bind(InputUtil.Type.KEYSYM.createFromCode(GLFW.GLFW_KEY_RIGHT_SHIFT)));
        } else {
            String text = switch (page) {
                case "Start" -> "Wähle links eine Seite aus.";
                default -> "Kommt in einem späteren Update.";
            };
            box(c, cx, top, cw, 27, LINE, CARD);
            c.drawTextWithShadow(textRenderer, textRenderer.trimToWidth(text, cw - 16), cx + 8, top + 10, SOFT);
        }
    }

    /** Regenbogenfarbe mit der gewählten Sättigung, als Vorschau im Balken. */
    private static int shade(float hue, int percent) {
        int rgb = java.awt.Color.HSBtoRGB(hue, 0.6f, 0.95f);
        int r = rgb >> 16 & 255, g = rgb >> 8 & 255, b = rgb & 255;
        float gray = 0.299f * r + 0.587f * g + 0.114f * b, s = percent / 100f;
        r = Math.max(0, Math.min(255, Math.round(gray + (r - gray) * s)));
        g = Math.max(0, Math.min(255, Math.round(gray + (g - gray) * s)));
        b = Math.max(0, Math.min(255, Math.round(gray + (b - gray) * s)));
        return 0xFF000000 | r << 16 | g << 8 | b;
    }

    private static String subtitle(String title) {
        return switch (title) {
            case "Start" -> "Willkommen bei Oster Utils!";
            case "PvP" -> "Deine Kampf-Helfer";
            case "Cosmetics" -> "Scrollen, auswählen, F5 drücken!";
            case "Color Saturation" -> "Wie bunt soll die Welt sein?";
            case "Wetter" -> "Nur auf deinem Bildschirm";
            case "Color" -> "Wähle deine Akzentfarbe";
            case "Einstellungen" -> "Menü-Taste ändern";
            default -> "Bald verfügbar";
        };
    }

    /** Zeichnet das Bild zu Flügel (0), Kreis (1) oder Pet (2) passend in das Feld. */
    private void picture(DrawContext c, int kind, int index, int x, int y, int w, int h) {
        float unitsW = kind == 0 ? 42 : kind == 1 ? 40 : 24;
        float unitsH = kind == 0 ? 18 : kind == 1 ? 32 : 24;
        float scale = Math.min(w / unitsW, h / unitsH);
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x + (w - unitsW * scale) / 2, y + (h - unitsH * scale) / 2);
        c.getMatrices().scale(scale, scale);
        if (kind == 0) {
            String[] shape = Art.WINGS[index];
            for (int row = 0; row < shape.length; row++) {
                for (int col = 0; col < 20; col++) {
                    char pixel = shape[row].charAt(col);
                    if (pixel == '.') continue;
                    int color = 0xFF000000 | Cosmetics.wingColor(index, pixel, col / 22.0);
                    c.fill(22 + col, row, 23 + col, row + 1, color);
                    c.fill(19 - col, row, 20 - col, row + 1, color);
                }
            }
        } else if (kind == 1) {
            // kleine Figur mit Kreis darum
            c.fill(17, 10, 23, 18, 0xFF1FA5A5);
            c.fill(17, 4, 23, 10, 0xFFC8956E);
            c.fill(17, 18, 23, 29, 0xFF3B3F9E);
            int[] colors = {0xFFE14D, 0x6FF0C0, 0xFF8FC7, 0xB48CFF, 0x55BFFF, 0x55BFFF,
                0xFF4A8D, 0xFFA050, 0xDDE6F5, 0xFFB300, 0xFFF6B0, 0};
            for (int k = 0; k < 24; k++) {
                double a = k * Math.PI / 12;
                double radius = 15, height = 15;
                switch (index) {
                    case 0 -> { radius = 7; height = 29; }
                    case 1 -> height = 3;
                    case 2 -> height = k % 2 == 0 ? 8 : 20;
                    case 3 -> { radius = 12; height = k * 1.2; }
                    case 4 -> height = 14 + Math.sin(a) * (k % 2 == 0 ? 9 : -9);
                    case 5 -> height = 13 + Math.sin(a * 5) * 3;
                    case 6 -> { radius = k % 2 == 0 ? 8 : 16; height = 4; }
                    case 8 -> { radius = 4 + k * 0.55; height = 2 + k; }
                    case 9 -> { radius = 18; height = 14 + Math.sin(a) * 5; }
                    case 10 -> height = 15 + Math.sin(a * 3) * 8;
                    default -> { }
                }
                int color = index == 11 ? java.awt.Color.HSBtoRGB(k / 24f, 0.75f, 1f) : 0xFF000000 | colors[index];
                int px = (int) Math.round(20 + Math.cos(a) * radius);
                int py = (int) Math.round(30 - height + Math.sin(a) * 2);
                c.fill(px - 1, py - 1, px + 1, py + 1, color);
            }
        } else {
            String[] face = Art.PETS[index];
            for (int row = 0; row < 24; row++) {
                for (int col = 0; col < 24; col++) {
                    char pixel = face[row].charAt(col);
                    if (pixel != '.') c.fill(col, row, col + 1, row + 1, Art.petColor(pixel));
                }
            }
        }
        c.getMatrices().popMatrix();
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (page.equals("Cosmetics") && !colors) {
            scroll = Math.max(0, scroll - (int) (vertical * 22));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
    }

    private void button(int x, int y, int w, int h, Runnable action) {
        buttons.add(new Button(x, y, w, h, action));
    }

    private static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    /** Kasten mit Rand und abgerundeten Ecken. */
    private static void box(DrawContext c, int x, int y, int w, int h, int border, int fill) {
        c.fill(x + 2, y, x + w - 2, y + h, border);
        c.fill(x + 1, y + 1, x + w - 1, y + h - 1, border);
        c.fill(x, y + 2, x + w, y + h - 2, border);
        c.fill(x + 2, y + 1, x + w - 2, y + h - 1, fill);
        c.fill(x + 1, y + 2, x + w - 1, y + h - 2, fill);
    }

    private void small(DrawContext c, String text, int x, int y, int color, float scale) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(scale, scale);
        c.drawTextWithShadow(textRenderer, text, 0, 0, color);
        c.getMatrices().popMatrix();
    }

    private void icon(DrawContext c, Item item, int x, int y, int size) {
        c.getMatrices().pushMatrix();
        c.getMatrices().translate(x, y);
        c.getMatrices().scale(size / 16f, size / 16f);
        c.drawItem(new ItemStack(item), 0, 0);
        c.getMatrices().popMatrix();
    }

    private void toggle(DrawContext c, int x, int y, boolean on, int accent) {
        box(c, x, y, 22, 11, on ? accent : LINE, on ? accent : SIDE);
        int k = on ? x + 12 : x + 2;
        box(c, k, y + 2, 8, 7, TXT, TXT);
    }

    private void card(DrawContext c, int x, int y, int w, int h, boolean on, int mx, int my, Runnable action) {
        boolean hover = inside(mx, my, x, y, w, h);
        box(c, x, y, w, h, on || hover ? GOLD_DARK : LINE, hover ? SELECTED : CARD);
        button(x, y, w, h, action);
    }

    private void chip(DrawContext c, int x, int y, int w, String text, int color, int mx, int my, Runnable action) {
        card(c, x, y, w, 18, false, mx, my, action);
        c.drawCenteredTextWithShadow(textRenderer, text, x + w / 2, y + 5, color);
    }

    private void row(DrawContext c, int x, int y, int w, String name, String value, boolean on, int accent,
                     int mx, int my, Runnable action) {
        card(c, x, y, w, 21, on, mx, my, action);
        c.drawTextWithShadow(textRenderer, name, x + 8, y + 7, TXT);
        c.drawTextWithShadow(textRenderer, value, x + w - 8 - textRenderer.getWidth(value), y + 7, on ? accent : MUTED);
    }

    private void bind(InputUtil.Key key) {
        AuraMod.openKey().setBoundKey(key);
        KeyBinding.updateKeysByCode();
        client.options.write();
        waitingForKey = false;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (click.button() == 0) {
            for (Button b : buttons) {
                if (click.x() >= b.x() && click.x() < b.x() + b.w() && click.y() >= b.y() && click.y() < b.y() + b.h()) {
                    b.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (waitingForKey) {
            if (input.key() == GLFW.GLFW_KEY_ESCAPE) waitingForKey = false;
            else bind(InputUtil.fromKeyCode(input));
            return true;
        }
        if (AuraMod.openKey().matchesKey(input)) {
            close();
            return true;
        }
        return super.keyPressed(input);
    }
}
