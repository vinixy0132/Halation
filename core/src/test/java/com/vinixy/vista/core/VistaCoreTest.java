package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.*;

import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class VistaCoreTest {
    @TempDir
    Path dir;

    @Test
    void movedElementKeepsItsCornerWhenTheWindowGrows() {
        HudElement e = new VistaSettings().elements.getFirst();
        HudElement.Size size = new HudElement.Size(50, 12);
        e.moveTo(340, 200, size, 400, 220);
        assertTrue(e.fromRight && e.fromBottom);
        assertEquals(340, e.left(400, 50));
        assertEquals(740, e.left(800, 50));
        assertEquals(0, e.left(30, 50));
        e.moveTo(-20, 999, size, 400, 220);
        assertEquals(0, e.left(400, 50));
        assertEquals(208, e.top(220, 12));
        e.moveTo(177, 10, size, 400, 220);
        assertTrue(e.centered);
        assertEquals(375, e.left(800, 50));
    }

    @Test
    void settingsSurviveSaveAndLoad() throws Exception {
        VistaSettings s = new VistaSettings();
        s.theme.accent = 0xFF112233;
        s.crosshair.style = Crosshair.Style.SQUARE;
        s.zoomStrength = 6.5;
        s.elements.get(1).enabled = false;
        s.elements.get(1).offsetX = 77;
        s.outline.width = 4.5;
        s.hand.y = -0.25;
        s.performance.particlePercent = 40;
        Path file = dir.resolve("config/vista.properties");
        s.save(file);
        VistaSettings back = VistaSettings.load(file);
        assertEquals(0xFF112233, back.theme.accent);
        assertEquals(Crosshair.Style.SQUARE, back.crosshair.style);
        assertEquals(6.5, back.zoomStrength);
        assertFalse(back.elements.get(1).enabled);
        assertEquals(4.5, back.outline.width);
        assertEquals(-0.25, back.hand.y);
        assertEquals(40, back.performance.particlePercent);
        assertEquals(77, back.elements.get(1).offsetX);
    }

    @Test
    void brokenSettingsFallBackToDefaults() throws Exception {
        Path file = dir.resolve("vista.properties");
        Files.writeString(file, "zoom.strength=NaN\ntheme.accent=blue\ncrosshair.length=900\nhud.fps.enabled=maybe\n");
        VistaSettings s = VistaSettings.load(file);
        assertEquals(4, s.zoomStrength);
        assertEquals(new VistaSettings().theme.accent, s.theme.accent);
        assertEquals(20, s.crosshair.length);
        assertTrue(s.elements.getFirst().enabled);
    }

    @Test
    void clicksCountOncePerPressAndExpire() {
        ClickCounter c = new ClickCounter();
        c.update(true, 0);
        c.update(true, 50);
        c.update(false, 100);
        c.update(true, 200);
        assertEquals(2, c.perSecond(900));
        assertEquals(1, c.perSecond(1000));
        assertEquals(0, c.perSecond(1200));
    }

    @Test
    void zoomIsSmoothAndIndependentOfFrameRate() {
        Zoom slow = new Zoom();
        Zoom fast = new Zoom();
        slow.advance(true, 0.1);
        for (int i = 0; i < 10; i++) {
            fast.advance(true, 0.01);
        }
        assertEquals(slow.apply(70, 4), fast.apply(70, 4), 0.001);
        slow.advance(true, 5);
        assertEquals(17.5, slow.apply(70, 4), 0.001);
        slow.advance(false, 5);
        assertFalse(slow.active());
        assertEquals(70, slow.apply(70, 4));
    }

    @Test
    void performanceLimits() {
        Performance p = new Performance();
        assertEquals(120, p.limitFps(120, true));
        assertEquals(15, p.limitFps(120, false));
        assertEquals(10, p.limitFps(10, false));
        p.unfocusedFps = 0;
        assertEquals(120, p.limitFps(120, false));
        assertTrue(p.keepsParticle(0.999));
        p.particlePercent = 0;
        assertFalse(p.keepsParticle(0));
    }

    @Test
    void durations() {
        assertEquals("1:05", HudElements.duration(65));
        assertEquals("1:01:01", HudElements.duration(3661));
    }

    /** Draws the default HUD to build/preview.png so a layout change can be checked without the game. */
    @Test
    void drawsPreview() throws Exception {
        int width = 480;
        int height = 270;
        int scale = 3;
        BufferedImage image = new BufferedImage(width * scale, height * scale, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setPaint(new GradientPaint(0, 0, new Color(0x5B7FA6), 0, height * scale, new Color(0x3C5A45)));
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        g.scale(scale, scale);
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        Font[] fonts = new Font[2];
        for (int i = 0; i < 2; i++) {
            File file = new File("../fabric/src/main/resources/assets/vista/font/" + (i == 0 ? "sora.ttf" : "sora_bold.ttf"));
            fonts[i] = Font.createFont(Font.TRUETYPE_FONT, file).deriveFont(8F);
        }
        Canvas canvas = new Canvas() {
            public void fill(int x, int y, int w, int h, int argb) {
                g.setColor(new Color(argb, true));
                g.fillRect(x, y, w, h);
            }

            public void panel(int x, int y, int w, int h, int radius, int argb) {
                g.setColor(new Color(argb, true));
                g.fillRoundRect(x, y, w, h, radius * 2, radius * 2);
            }

            public void text(String text, int x, int y, int argb, boolean bold) {
                g.setColor(new Color(argb, true));
                g.setFont(fonts[bold ? 1 : 0]);
                g.drawString(text, x, y + 6);
            }

            public int textWidth(String text, boolean bold) {
                return g.getFontMetrics(fonts[bold ? 1 : 0]).stringWidth(text);
            }

            public int capHeight() {
                return 6;
            }

            public void gearIcon(int index, int x, int y) {
                panel(x + 2, y + 2, 12, 12, 3, 0xFF8FD8D2);
            }

            public void stockIcon(int index, int x, int y) {
                panel(x + 2, y + 2, 12, 12, 3, 0xFFE8C46A);
            }
        };
        VistaSettings s = new VistaSettings();
        s.elements.forEach(e -> e.enabled = true);
        s.drawHud(canvas, GameView.sample(s.pvp), width, height);
        s.crosshair.draw(canvas, width / 2, height / 2);
        File out = new File(System.getProperty("vista.preview", dir.resolve("preview.png").toString()));
        out.getParentFile().mkdirs();
        assertTrue(ImageIO.write(image, "png", out));
        assertEquals(0xFFFFFF, image.getRGB(width / 2 * scale + 1, height / 2 * scale + 1) & 0xFFFFFF);
    }

    @Test
    void combosEndAfterAPauseOrBeingHit() {
        CombatLog log = new CombatLog();
        assertEquals(0, log.combo(0));
        assertEquals(-1, log.reach(0));
        log.hit(2.5, 100);
        log.hit(2.9, 600);
        assertEquals(2, log.combo(700));
        assertEquals(2.9, log.reach(700));
        log.hurt();
        assertEquals(0, log.combo(800));
        log.hit(3, 900);
        assertEquals(1, log.combo(1000));
        assertEquals(0, log.combo(4000));
        log.hit(3, 9000);
        assertEquals(1, log.combo(9000));
    }
}
