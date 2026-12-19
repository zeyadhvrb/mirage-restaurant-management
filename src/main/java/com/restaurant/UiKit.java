package com.restaurant;

import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.UIManager;
import javax.swing.border.Border;
import javax.swing.plaf.basic.BasicScrollBarUI;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import java.awt.AWTEvent;
import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.LayoutManager;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.font.TextAttribute;
import java.awt.geom.RoundRectangle2D;
import java.net.URL;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.prefs.Preferences;

/**
 * The MIRAGE product language: a warm paper canvas, one deep oxblood accent, a single UI
 * sans with tabular numerals for money, hairline rules, compact rows and quiet motion.
 */
public final class UiKit {
    // ---- palette ------------------------------------------------------------------------
    public static final Color PAPER = new Color(0xE4D8C8);
    /** Lifted surfaces: fields, secondary buttons, anything on a card that must separate. */
    public static final Color PAPER_LIFT = new Color(0xF5EAD7);
    /** The card surface: warm sand, a couple of steps deeper than the page, never white. */
    public static final Color PAPER_CARD = new Color(0xD8C5A9);
    /** Tiles and table sheets laid inside a card: lighter than the card, still warm. */
    public static final Color TILE = new Color(0xEADDC7);
    public static final Color MAROON = new Color(0x3C1E14);
    public static final Color MAROON_DEEP = new Color(0x2A130C);
    public static final Color MAROON_SOFT = new Color(0x5E3323);
    public static final Color INK = new Color(0x180B00);
    public static final Color MUTED = new Color(0x5C4B3C);
    public static final Color FAINT = new Color(0x8B7A68);
    public static final Color HAIR = new Color(0xC2AC90);
    public static final Color HAIR_SOFT = new Color(0xCFBB9F);
    public static final Color CREAM = new Color(0xFBF4E8);
    public static final Color SELECT = new Color(0xC7AC89);
    public static final Color TRACK = new Color(0xBFA98D);
    public static final Color ZEBRA = new Color(0xE2D4BB);
    public static final Color DARK_TEXT = new Color(0xF7EBDB);
    public static final Color DARK_MUTED = new Color(0xC2A795);
    public static final Color DARK_HAIR = new Color(0x4A2418);
    /** The one accent: the warm salmon of the reference, used for the italic line only. */
    public static final Color ACCENT = new Color(0xC4725A);
    public static final Color ACCENT_SOFT = new Color(0xE89B82);
    /** The frame of a card, tile or table: two pixels, one step stronger than a hairline. */
    public static final Color FRAME = new Color(0xB09880);
    public static final Color FRAME_HOVER = new Color(0x8A5A44);
    public static final Color SEP = new Color(0xCAB79A);
    public static final Color SEP_STRONG = new Color(0xB8A282);
    public static final Color TINT_ACCENT = new Color(0x5A1F16, true);

    // ---- type ---------------------------------------------------------------------------
    private static final String[] TEXT_FAMILIES = {
            "Segoe UI", "Selawik", "Inter", "Source Sans 3", "Noto Sans", "DejaVu Sans"};
    private static final String[] SEMI_FAMILIES = {
            "Segoe UI Semibold", "Selawik Semibold", "Segoe UI", "Selawik", "Inter",
            "Noto Sans", "DejaVu Sans"};
    private static final String[] SERIF_FAMILIES = {
            "Instrument Serif", "PP Editorial New", "Playfair Display", "Bodoni MT",
            "Georgia", "Gelasio", "Cambria", "Constantia", "Palatino Linotype",
            "Liberation Serif", "DejaVu Serif", "Serif"};
    private static final String[] MONO_FAMILIES = {
            "Consolas", "Cascadia Mono", "DejaVu Sans Mono", "Liberation Mono", "Monospaced"};

    private static final String FAMILY = firstAvailable(TEXT_FAMILIES);
    private static final String SEMI_FAMILY = firstAvailable(SEMI_FAMILIES);
    private static final String MONO_FAMILY = firstAvailable(MONO_FAMILIES);
    private static final String SERIF_FAMILY = firstAvailable(SERIF_FAMILIES);

    /** The bundled display serif: Instrument Serif, OFL, shipped inside the jar. */
    private static final Font SERIF_REGULAR = bundled("/InstrumentSerif-Regular.ttf");
    private static final Font SERIF_ITALIC = bundled("/InstrumentSerif-Italic.ttf");

    private static Font bundled(String resource) {
        try (java.io.InputStream stream = UiKit.class.getResourceAsStream(resource)) {
            if (stream == null) {
                return null;
            }
            Font face = Font.createFont(Font.TRUETYPE_FONT, stream);
            java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(face);
            return face;
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static String firstAvailable(String[] candidates) {
        java.util.Set<String> installed = new java.util.HashSet<>(java.util.Arrays.asList(
                java.awt.GraphicsEnvironment.getLocalGraphicsEnvironment()
                        .getAvailableFontFamilyNames()));
        for (String name : candidates) {
            if (installed.contains(name)) {
                return name;
            }
        }
        return Font.SANS_SERIF;
    }

    /** Small type gains a pixel so nothing reads as hairline at 100% scaling. */
    private static int legible(int size) {
        int base = size <= 11 ? size + 1 : size;
        // The base type pass: every small and mid size gains two pixels. Display sizes,
        // headings and the large numerals are set explicitly and are not touched here.
        return size <= 13 ? base + 2 : base;
    }

    /** Body text: the UI sans at semibold, so every label holds its weight. */
    public static Font font(int size, int style) {
        int s = legible(size);
        if ((style & Font.BOLD) != 0) {
            return new Font(FAMILY, Font.BOLD, s).deriveFont((float) s);
        }
        if ((style & Font.ITALIC) != 0) {
            return new Font(FAMILY, Font.ITALIC, s).deriveFont((float) s);
        }
        return new Font(SEMI_FAMILY, Font.PLAIN, s).deriveFont((float) s);
    }

    /** Regular: supporting copy that must sit under a title, never compete with it. */
    public static Font regular(int size) {
        int s = legible(size);
        return new Font(FAMILY, Font.PLAIN, s).deriveFont((float) s);
    }

    /** Medium weight: table cells, secondary copy, small labels. */
    public static Font medium(int size) {
        return semi(size);
    }

    /** Semibold: labels, table cells, the wordmark. */
    public static Font semi(int size) {
        int s = legible(size);
        Font base = new Font(SEMI_FAMILY, Font.PLAIN, s).deriveFont((float) s);
        if (base.getFamily().equalsIgnoreCase(Font.DIALOG)) {
            base = new Font(FAMILY, Font.BOLD, s).deriveFont((float) s);
        }
        return base;
    }

    /** Bold: the heaviest cut the family has, for headings and emphasis. */
    public static Font bold(int size) {
        int s = legible(size);
        return new Font(FAMILY, Font.BOLD, s).deriveFont((float) s);
    }

    /** Tabular figures for money, quantities, times and counts: bold, so they carry. */
    public static Font mono(int size, int style) {
        int s = legible(size);
        return new Font(MONO_FAMILY, Font.BOLD, s).deriveFont((float) s);
    }

    public static Font tracked(int size, int style, float tracking) {
        Font base = (style & Font.BOLD) != 0 ? bold(size) : semi(size);
        if ((style & Font.ITALIC) != 0) {
            base = base.deriveFont(Font.ITALIC);
        }
        Map<TextAttribute, Object> attributes = new HashMap<>(base.getAttributes());
        attributes.put(TextAttribute.TRACKING, tracking);
        return base.deriveFont(attributes);
    }

    /** The display cut: the bundled Instrument Serif, for headings and big numbers only. */
    public static Font displaySerif(int size, int style) {
        Font base = (style & Font.ITALIC) != 0 ? SERIF_ITALIC : SERIF_REGULAR;
        if (base != null) {
            // Instrument Serif ships regular and italic only: never synthesise a bold.
            return base.deriveFont((float) size);
        }
        return new Font(SERIF_FAMILY, style, size).deriveFont((float) size);
    }

    /** A heading: the display serif at its own weight, as the reference sets it. */
    public static Font heading(int size) {
        return displaySerif(size, Font.PLAIN);
    }

    /** Kept for the screens that still ask for a display cut: now the same sans, bold. */
    public static Font display(int size) {
        return heading(size);
    }

    public static Font displayItalic(int size) {
        return semi(size).deriveFont(Font.ITALIC);
    }

    public static Font italic(int size) {
        return font(size, Font.ITALIC);
    }

    public static Font serif(int size, int style) {
        return displaySerif(size, style);
    }

    public static final Font EYEBROW = tracked(10, Font.BOLD, 0.09f);
    public static final Font LABEL = tracked(10, Font.BOLD, 0.05f);
    public static final Font BODY = font(12, Font.PLAIN);
    public static final Font BODY_BOLD = bold(12);
    public static final Font NUM = mono(22, Font.BOLD);
    public static final Font TITLE = heading(20);

    // ---- small geometry helpers ---------------------------------------------------------
    public static final int GAP = 8;

    public static void paintString(Graphics2D g, String text, float x, float y, Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        g.drawString(text, x, y);
    }

    public static void paintCentred(Graphics2D g, String text, int centerX, int centerY,
                                    Font font, Color color) {
        g.setFont(font);
        g.setColor(color);
        java.awt.FontMetrics metrics = g.getFontMetrics(font);
        int width = metrics.stringWidth(text);
        int ascent = metrics.getAscent();
        g.drawString(text, centerX - width / 2f,
                centerY + (ascent - metrics.getDescent()) / 2f - 0.5f);
    }

    public static Color mix(Color from, Color to, float amount) {
        float a = Math.max(0f, Math.min(1f, amount));
        return new Color(
                Math.round(from.getRed() + (to.getRed() - from.getRed()) * a),
                Math.round(from.getGreen() + (to.getGreen() - from.getGreen()) * a),
                Math.round(from.getBlue() + (to.getBlue() - from.getBlue()) * a));
    }

    public static Color alpha(Color color, float amount) {
        return new Color(color.getRed(), color.getGreen(), color.getBlue(),
                Math.round(255 * Math.max(0f, Math.min(1f, amount))));
    }

    // ---- borders ------------------------------------------------------------------------
    public static Border pad(int top, int left, int bottom, int right) {
        return BorderFactory.createEmptyBorder(top, left, bottom, right);
    }

    public static Border hairTop() {
        return BorderFactory.createMatteBorder(1, 0, 0, 0, HAIR);
    }

    public static Border hairBottom() {
        return BorderFactory.createMatteBorder(0, 0, 1, 0, HAIR);
    }

    public static Border hairTop(int paddingTop) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, HAIR), pad(paddingTop, 0, 0, 0));
    }

    public static Border hairBottom(int paddingBottom) {
        return BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, HAIR), pad(0, 0, paddingBottom, 0));
    }

    /** The app shell has no ornamental frame: a one pixel rule is the whole border. */
    public static Border sheetFrame() {
        return BorderFactory.createLineBorder(HAIR);
    }

    public static JPanel framed(JComponent content) {
        JPanel panel = new JPanel(new java.awt.BorderLayout());
        panel.setBackground(PAPER_CARD);
        panel.setBorder(BorderFactory.createLineBorder(FRAME, 2));
        panel.add(content, java.awt.BorderLayout.CENTER);
        return panel;
    }

    public static JPanel sheet(LayoutManager layout) {
        JPanel panel = new JPanel(layout);
        panel.setBackground(PAPER_CARD);
        return panel;
    }

    // ---- icons --------------------------------------------------------------------------
    /** Small vector glyphs, drawn on a 16 unit grid. */
    public static void icon(Graphics2D g, String name, int x, int y, int size, Color color) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        float s = size / 16f;
        g2.translate(x, y);
        g2.scale(s, s);
        switch (name == null ? "" : name) {
            case "overview" -> {
                g2.drawRoundRect(1, 1, 6, 6, 2, 2);
                g2.drawRoundRect(9, 1, 6, 6, 2, 2);
                g2.drawRoundRect(1, 9, 6, 6, 2, 2);
                g2.drawRoundRect(9, 9, 6, 6, 2, 2);
            }
            case "cart" -> {
                g2.drawLine(1, 2, 3, 2);
                g2.drawLine(3, 2, 5, 11);
                g2.drawLine(5, 11, 13, 11);
                g2.drawLine(4, 5, 14, 5);
                g2.drawLine(14, 5, 13, 11);
                g2.fillOval(5, 13, 2, 2);
                g2.fillOval(11, 13, 2, 2);
            }
            case "orders" -> {
                g2.drawRoundRect(2, 1, 12, 14, 2, 2);
                g2.drawLine(5, 5, 11, 5);
                g2.drawLine(5, 8, 11, 8);
                g2.drawLine(5, 11, 9, 11);
            }
            case "menu" -> {
                g2.drawLine(2, 4, 14, 4);
                g2.drawLine(2, 8, 14, 8);
                g2.drawLine(2, 12, 10, 12);
            }
            case "tables" -> {
                g2.drawRoundRect(1, 3, 14, 10, 2, 2);
                g2.drawLine(1, 7, 15, 7);
                g2.drawLine(6, 3, 6, 13);
                g2.drawLine(11, 3, 11, 13);
            }
            case "search" -> {
                g2.drawOval(2, 2, 9, 9);
                g2.drawLine(10, 10, 14, 14);
            }
            case "sound" -> {
                g2.drawLine(2, 6, 2, 10);
                g2.drawLine(2, 8, 5, 8);
                g2.drawLine(5, 5, 9, 2);
                g2.drawLine(9, 2, 9, 14);
                g2.drawLine(9, 14, 5, 11);
                g2.drawArc(10, 5, 5, 6, -60, 120);
            }
            case "mute" -> {
                g2.drawLine(2, 6, 2, 10);
                g2.drawLine(2, 8, 5, 8);
                g2.drawLine(5, 5, 9, 2);
                g2.drawLine(9, 2, 9, 14);
                g2.drawLine(9, 14, 5, 11);
                g2.drawLine(11, 6, 14, 10);
                g2.drawLine(14, 6, 11, 10);
            }
            case "exit" -> {
                g2.drawRoundRect(2, 2, 8, 12, 2, 2);
                g2.drawLine(8, 8, 14, 8);
                g2.drawLine(11, 5, 14, 8);
                g2.drawLine(11, 11, 14, 8);
            }
            case "check" -> {
                g2.drawLine(3, 8, 6, 11);
                g2.drawLine(6, 11, 13, 4);
            }
            case "plus" -> {
                g2.drawLine(8, 3, 8, 13);
                g2.drawLine(3, 8, 13, 8);
            }
            case "minus" -> g2.drawLine(3, 8, 13, 8);
            case "chevron" -> {
                g2.drawLine(6, 3, 11, 8);
                g2.drawLine(11, 8, 6, 13);
            }
            case "clock" -> {
                g2.drawOval(1, 1, 14, 14);
                g2.drawLine(8, 4, 8, 8);
                g2.drawLine(8, 8, 11, 10);
            }
            case "user" -> {
                g2.drawOval(5, 2, 6, 6);
                g2.drawArc(2, 9, 12, 12, 0, 180);
            }
            default -> g2.drawRoundRect(2, 2, 12, 12, 3, 3);
        }
        g2.dispose();
    }

    // ---- motion -------------------------------------------------------------------------
    private static final int HOVER_MS = 280;
    private static final int PRESS_MS = 200;
    private static final int SELECT_MS = 320;
    private static final Map<Component, Motion> MOTIONS = new HashMap<>();
    private static final java.util.List<RowHover> ROW_HOVERS = new ArrayList<>();
    private static Timer motionTimer;

    private static Motion motionOf(Component component) {
        return MOTIONS.computeIfAbsent(component, key -> new Motion(component));
    }

    /** Ease-in-out cubic: slow off the mark, slow into place, never a snap. */
    private static float ease(float progress) {
        float p = Math.max(0f, Math.min(1f, progress));
        return p < 0.5f ? 4f * p * p * p : 1f - (float) Math.pow(-2f * p + 2f, 3) / 2f;
    }

    /** One interpolated value, driven by the shared frame timer. */
    private static final class Tween {
        private float value;
        private float from;
        private float target;
        private long start;
        private int duration = HOVER_MS;

        private Tween(float start) {
            this.value = this.from = this.target = start;
        }

        private void to(float next, int millis) {
            if (Math.abs(next - target) < 0.0001f) {
                return;
            }
            from = value;
            target = next;
            start = System.currentTimeMillis();
            duration = Math.max(16, millis);
            wake();
        }

        private void set(float next) {
            value = from = target = next;
        }

        private boolean tick(long now) {
            if (value == target) {
                return false;
            }
            float progress = Math.min(1f, (now - start) / (float) duration);
            value = from + (target - from) * ease(progress);
            if (progress >= 1f) {
                value = target;
            }
            return true;
        }

        private float value() {
            return value;
        }
    }

    private static void wake() {
        if (motionTimer == null) {
            motionTimer = new Timer(16, event -> tickAll());
            motionTimer.setCoalesce(true);
        }
        if (!motionTimer.isRunning()) {
            motionTimer.start();
        }
    }

    private static final class Motion {
        private final Component owner;
        private final Tween hover = new Tween(0f);
        private final Tween press = new Tween(0f);
        private final Tween select = new Tween(0f);

        private Motion(Component owner) {
            this.owner = owner;
        }

        private void hover(boolean on) {
            hover.to(on ? 1f : 0f, HOVER_MS);
        }

        private void press(boolean on) {
            press.to(on ? 1f : 0f, PRESS_MS);
        }

        private void select(boolean on) {
            select.to(on ? 1f : 0f, SELECT_MS);
        }

        private void selectNow(boolean on) {
            select.set(on ? 1f : 0f);
        }

        private float hover() {
            return hover.value();
        }

        private float press() {
            return press.value();
        }

        private float select() {
            return select.value();
        }

        private boolean tick(long now) {
            boolean moved = hover.tick(now);
            moved |= press.tick(now);
            moved |= select.tick(now);
            return moved;
        }
    }

    /** A table row highlight that fades in and out instead of switching on. */
    private static final class RowHover {
        private final JTable table;
        private final Map<Integer, Tween> rows = new HashMap<>();
        private int current = -1;

        private RowHover(JTable table) {
            this.table = table;
        }

        private void move(int row) {
            if (row == current) {
                return;
            }
            current = row;
            for (Map.Entry<Integer, Tween> entry : rows.entrySet()) {
                if (entry.getKey() != row) {
                    entry.getValue().to(0f, HOVER_MS);
                }
            }
            if (row >= 0) {
                rows.computeIfAbsent(row, key -> new Tween(0f)).to(1f, HOVER_MS);
            }
            wake();
        }

        private float alpha(int row) {
            Tween tween = rows.get(row);
            return tween == null ? 0f : tween.value();
        }

        private boolean tick(long now) {
            boolean active = false;
            java.util.List<Integer> settled = new ArrayList<>();
            for (Map.Entry<Integer, Tween> entry : rows.entrySet()) {
                if (entry.getValue().tick(now)) {
                    active = true;
                } else if (entry.getValue().value() == 0f && entry.getKey() != current) {
                    settled.add(entry.getKey());
                }
            }
            for (Integer row : settled) {
                rows.remove(row);
            }
            return active;
        }
    }

    private static void tickAll() {
        long now = System.currentTimeMillis();
        boolean active = false;
        for (Motion motion : new ArrayList<>(MOTIONS.values())) {
            if (motion.tick(now)) {
                motion.owner.repaint();
                active = true;
            }
        }
        for (RowHover hover : new ArrayList<>(ROW_HOVERS)) {
            if (hover.tick(now)) {
                hover.table.repaint();
                active = true;
            }
        }
        if (!active && motionTimer != null) {
            motionTimer.stop();
        }
    }

    public static float hoverOf(Component component) {
        return motionOf(component).hover();
    }

    public static float pressOf(Component component) {
        return motionOf(component).press();
    }

    private static float rowHover(JTable table, int row) {
        Object state = table.getClientProperty("rowHover");
        return state instanceof RowHover hover ? hover.alpha(row) : 0f;
    }

    /** Hover and press easing, exposed for controls built outside the kit. */
    public static void hoverable(JComponent component) {
        Motion motion = motionOf(component);
        component.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        component.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent event) {
                motion.hover(true);
            }

            @Override
            public void mouseExited(MouseEvent event) {
                motion.hover(false);
                motion.press(false);
            }

            @Override
            public void mousePressed(MouseEvent event) {
                motion.press(true);
            }

            @Override
            public void mouseReleased(MouseEvent event) {
                motion.press(false);
            }
        });
    }

    /** Interpolate a number on the shared clock: values change in place, never snap. */
    public static void animate(double from, double to, int millis, java.util.function.DoubleConsumer step) {
        long start = System.currentTimeMillis();
        Timer timer = new Timer(16, null);
        timer.addActionListener(event -> {
            long elapsed = System.currentTimeMillis() - start;
            float progress = Math.min(1f, elapsed / (float) Math.max(1, millis));
            step.accept(from + (to - from) * ease(progress));
            if (progress >= 1f) {
                timer.stop();
            }
        });
        timer.start();
    }

    public static void pulse(Component component) {
        // Kept for compatibility: the new language has no breathing decoration.
    }

    public static void stopPulse(Component component) {
    }

    public static float pulsePhase() {
        return 0.5f;
    }

    public static Fade wrap(Component content) {
        Fade fade = new Fade(new java.awt.BorderLayout());
        fade.add(content, java.awt.BorderLayout.CENTER);
        return fade;
    }

    /** A dialog body that settles in: a solid backdrop, then a short fade and rise. */
    public static JComponent fadeIn(JComponent content) {
        JPanel holder = new JPanel(new java.awt.BorderLayout());
        holder.setBackground(PAPER);
        holder.setOpaque(true);
        Fade fade = new Fade(new java.awt.BorderLayout());
        fade.add(content, java.awt.BorderLayout.CENTER);
        holder.add(fade, java.awt.BorderLayout.CENTER);
        return holder;
    }

    /** Screens settle in with a short fade instead of appearing all at once. */
    public static class Fade extends JPanel {
        private float alpha = 1f;
        private Timer timer;

        public Fade(LayoutManager layout) {
            super(layout);
            setOpaque(false);
        }

        public Fade() {
            setOpaque(false);
        }

        public void play(int millis) {
            if (timer != null) {
                timer.stop();
            }
            alpha = 0f;
            long start = System.currentTimeMillis();
            timer = new Timer(16, null);
            timer.addActionListener(event -> {
                long elapsed = System.currentTimeMillis() - start;
                float progress = Math.min(1f, elapsed / (float) millis);
                alpha = ease(progress);
                if (progress >= 1f) {
                    alpha = 1f;
                    timer.stop();
                }
                repaint();
            });
            timer.start();
        }

        @Override
        public void addNotify() {
            super.addNotify();
            play(380);
        }

        @Override
        public void removeNotify() {
            if (timer != null) {
                timer.stop();
            }
            alpha = 1f;
            super.removeNotify();
        }

        @Override
        protected void paintChildren(Graphics graphics) {
            if (alpha >= 0.999f) {
                super.paintChildren(graphics);
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, Math.max(0.02f, alpha)));
            g.translate(0, Math.round((1f - alpha) * 12f));
            super.paintChildren(g);
            g.dispose();
        }
    }

    // ---- buttons ------------------------------------------------------------------------
    public static JButton primary(String text) {
        return new Skin(text, Kind.PRIMARY);
    }

    public static JButton secondary(String text) {
        return new Skin(text, Kind.SECONDARY);
    }

    public static JButton quiet(String text) {
        return new Skin(text, Kind.QUIET);
    }

    public static JButton ghostMaroon(String text) {
        return new Skin(text, Kind.GHOST);
    }

    private enum Kind { PRIMARY, SECONDARY, QUIET, GHOST }

    private static final class Skin extends JButton {
        private final Kind kind;
        private final Motion motion;

        private Skin(String label, Kind kind) {
            super(label);
            this.kind = kind;
            this.motion = motionOf(this);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setRolloverEnabled(true);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(tracked(11, Font.BOLD, 0.02f));
            setForeground(kind == Kind.PRIMARY ? CREAM : kind == Kind.GHOST ? MAROON : INK);
            int height = (kind == Kind.QUIET || kind == Kind.GHOST) ? 36 : 40;
            int side = (kind == Kind.QUIET || kind == Kind.GHOST) ? 13 : 18;
            setBorder(pad(0, side, 0, side));
            setPreferredSize(new Dimension(getPreferredSize().width, height));
            hoverable(this);
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            int height = (kind == Kind.QUIET || kind == Kind.GHOST) ? 36 : 40;
            return new Dimension(Math.max(size.width, 84), height);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            float hover = motion.hover();
            float press = motion.press();
            g.translate(0, Math.round(press * 1f));
            RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 7f, 7f);
            Color text = getForeground();
            switch (kind) {
                case PRIMARY -> {
                    Color base = mix(MAROON, MAROON_SOFT, hover);
                    if (press > 0.01f) {
                        base = mix(base, MAROON_DEEP, press * 0.5f);
                    }
                    g.setColor(base);
                    g.fill(shape);
                    text = CREAM;
                }
                case SECONDARY -> {
                    g.setColor(hover > 0.02f ? mix(PAPER_LIFT, Color.WHITE, hover) : PAPER_LIFT);
                    g.fill(shape);
                    g.setColor(mix(FRAME, FRAME_HOVER, hover));
                    g.setStroke(new BasicStroke(2f));
                    g.draw(new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 7f, 7f));
                    text = INK;
                }
                case QUIET -> {
                    if (hover > 0.02f) {
                        g.setColor(alpha(INK, 0.05f * hover));
                        g.fill(shape);
                    }
                    text = mix(MUTED, INK, hover);
                }
                case GHOST -> {
                    if (hover > 0.02f) {
                        g.setColor(alpha(MAROON, 0.08f * hover));
                        g.fill(shape);
                    }
                    text = mix(MAROON, MAROON_DEEP, hover);
                }
            }
            if (isFocusOwner()) {
                g.setColor(alpha(MAROON, 0.55f));
                g.setStroke(new BasicStroke(2f));
                g.draw(new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 7f, 7f));
            }
            if (!isEnabled()) {
                text = FAINT;
            }
            String label = getText();
            if (label != null && !label.isEmpty() && !label.startsWith("<html>")) {
                paintCentred(g, label, w / 2, h / 2, getFont(), text);
            }
            g.dispose();
        }
    }

    // ---- segmented control ---------------------------------------------------------------
    public static Chip chip(String text, boolean active) {
        Chip chip = new Chip(text);
        chip.setActive(active);
        return chip;
    }

    public static final class Chip extends JButton {
        private final Motion motion = motionOf(this);
        private boolean active;

        public Chip(String text) {
            super(text);
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setFont(tracked(11, Font.BOLD, 0.02f));
            setForeground(MUTED);
            setBorder(pad(0, 13, 0, 13));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            hoverable(this);
        }

        public void setActive(boolean active) {
            if (this.active == active) {
                return;
            }
            this.active = active;
            if (!isDisplayable()) {
                motion.selectNow(active);
            } else {
                motion.select(active);
            }
            setForeground(active ? INK : MUTED);
            repaint();
        }

        public boolean isActive() {
            return active;
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            return new Dimension(Math.max(size.width, 48), 36);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 7f, 7f);
            float hover = motion.hover();
            float sel = motion.select();
            if (sel > 0.01f) {
                g.setColor(mix(PAPER_CARD, PAPER_LIFT, sel));
                g.fill(shape);
                g.setColor(alpha(FRAME, sel));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new RoundRectangle2D.Float(1.5f, 1.5f, w - 3f, h - 3f, 7f, 7f));
            }
            if (hover > 0.01f) {
                g.setColor(alpha(INK, 0.05f * hover * (1f - sel)));
                g.fill(shape);
            }
            String label = getText();
            if (label != null && !label.isEmpty()) {
                paintCentred(g, label, w / 2, h / 2, getFont(),
                        mix(MUTED, INK, Math.max(sel, hover * 0.6f)));
            }
            g.dispose();
        }
    }

    /** A compact square control for the quantity steppers. */
    public static JButton step(String text) {
        JButton button = new JButton(text) {
            private final Motion motion = motionOf(this);

            @Override
            public Dimension getPreferredSize() {
                return new Dimension(26, 26);
            }

            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int w = getWidth();
                int h = getHeight();
                RoundRectangle2D shape = new RoundRectangle2D.Float(0.5f, 0.5f, w - 1f, h - 1f, 5f, 5f);
                g.setColor(mix(TILE, PAPER_LIFT, motion.hover()));
                g.fill(shape);
                g.setColor(mix(FRAME, FRAME_HOVER, motion.hover()));
                g.setStroke(new BasicStroke(1.6f));
                g.draw(new RoundRectangle2D.Float(1.2f, 1.2f, w - 2.4f, h - 2.4f, 6f, 6f));
                if ("+".equals(getText())) {
                    icon(g, "plus", w / 2 - 6, h / 2 - 6, 12, INK);
                } else {
                    icon(g, "minus", w / 2 - 6, h / 2 - 6, 12, INK);
                }
                g.dispose();
            }
        };
        button.setOpaque(false);
        button.setContentAreaFilled(false);
        button.setBorderPainted(false);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createEmptyBorder());
        hoverable(button);
        return button;
    }

    /** A dish row in the point of sale: name, meta, price. */
    public static final class Tile extends JButton {
        private final String title;
        private final String meta;
        private final String price;
        private final Motion motion = motionOf(this);

        public Tile(String title, String meta, String price) {
            super(title);
            this.title = title;
            this.meta = meta;
            this.price = price;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder());
            hoverable(this);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(210, 70);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            float hover = motion.hover();
            float press = motion.press();
            int lift = Math.round(hover * 2f - press);
            int top = 1 - lift;
            RoundRectangle2D shape = new RoundRectangle2D.Float(1f, top, w - 2f, h - 4f, 9f, 9f);
            int shadow = 9 + Math.round(hover * 20f);
            for (int layer = 3; layer >= 1; layer--) {
                g.setColor(new Color(58, 32, 18, Math.max(4, shadow / layer)));
                g.fill(new RoundRectangle2D.Float(1f, top + layer + 1f, w - 2f, h - 4f, 9f, 9f));
            }
            g.setColor(mix(TILE, PAPER_LIFT, hover * 0.8f));
            g.fill(shape);
            if (press > 0.02f) {
                g.setColor(alpha(MAROON, 0.05f * press));
                g.fill(shape);
            }
            g.setColor(mix(FRAME, MAROON_SOFT, hover));
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(2f, top + 1f, w - 4f, h - 6f, 9f, 9f));
            g.setFont(mono(15, Font.BOLD));
            java.awt.FontMetrics metrics = g.getFontMetrics();
            int priceWidth = metrics.stringWidth(price);
            int nameWidth = Math.max(40, w - 15 - priceWidth - 24);
            g.setFont(semi(15));
            g.setColor(INK);
            g.drawString(clip(g, title, nameWidth), 15, top + 29);
            g.setFont(font(10, Font.PLAIN));
            g.setColor(mix(MUTED, INK, 0.5f));
            g.drawString(clip(g, meta, nameWidth), 15, top + 51);
            g.setFont(mono(15, Font.BOLD));
            g.setColor(INK);
            g.drawString(price, w - 15 - priceWidth, top + 31);
            g.dispose();
        }

        private static String clip(Graphics2D g, String text, int width) {
            java.awt.FontMetrics metrics = g.getFontMetrics();
            if (metrics.stringWidth(text) <= width) {
                return text;
            }
            String ellipsis = "\u2026";
            StringBuilder builder = new StringBuilder();
            for (char c : text.toCharArray()) {
                if (metrics.stringWidth(builder.toString() + c + ellipsis) > width) {
                    break;
                }
                builder.append(c);
            }
            return builder + ellipsis;
        }
    }

    /** Shortens text with an ellipsis so it can never run into a number beside it. */
    public static String ellipsize(Graphics2D g, String text, int width) {
        java.awt.FontMetrics metrics = g.getFontMetrics();
        if (metrics.stringWidth(text) <= width) {
            return text;
        }
        String ellipsis = "\u2026";
        StringBuilder builder = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (metrics.stringWidth(builder.toString() + c + ellipsis) > width) {
                break;
            }
            builder.append(c);
        }
        return builder + ellipsis;
    }

    /** A label that shortens itself with an ellipsis instead of being cut off. */
    public static JLabel ellipsisLabel(String text, Font font) {
        JLabel label = new JLabel(text) {
            @Override
            protected void paintComponent(Graphics graphics) {
                Graphics2D g = (Graphics2D) graphics.create();
                g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                        RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
                g.setFont(getFont());
                g.setColor(getForeground());
                java.awt.FontMetrics metrics = g.getFontMetrics();
                String shown = ellipsize(g, getText(), Math.max(8, getWidth() - 6));
                g.drawString(shown, 0, (getHeight() + metrics.getAscent() - metrics.getDescent()) / 2);
                g.dispose();
            }
        };
        label.setFont(font);
        label.setOpaque(false);
        return label;
    }

    // ---- wrapping -----------------------------------------------------------------------
    /**
     * A flow of small controls that wraps onto as many lines as the width needs. It never
     * scrolls sideways: the parent grows to whatever height the rows end up taking.
     */
    public static final class WrapPanel extends JPanel {
        private final int hgap;
        private final int vgap;
        private int lastWidth = -1;
        private int passes;

        public WrapPanel(int hgap, int vgap) {
            super(null);
            this.hgap = hgap;
            this.vgap = vgap;
            setOpaque(false);
        }

        @Override
        public Dimension getPreferredSize() {
            return measure(availableWidth(), false);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        public void doLayout() {
            measure(availableWidth(), true);
        }

        @Override
        public void setBounds(int x, int y, int w, int h) {
            super.setBounds(x, y, w, h);
            if (w <= 0 || passes > 4) {
                return;
            }
            lastWidth = w;
            Insets in = getInsets();
            int needed = measure(Math.max(10, w - in.left - in.right), false).height;
            if (needed != h) {
                passes++;
                java.awt.Container parent = getParent();
                if (parent != null) {
                    parent.revalidate();
                }
            } else {
                passes = 0;
            }
        }

        /** The width this panel will really get: walk up to the first laid out ancestor. */
        private int availableWidth() {
            if (getWidth() > 0) {
                Insets in = getInsets();
                return Math.max(10, getWidth() - in.left - in.right);
            }
            int reserved = 0;
            java.awt.Container parent = getParent();
            while (parent != null) {
                Insets in = parent.getInsets();
                reserved += in.left + in.right;
                if (parent.getWidth() > 0) {
                    return Math.max(10, parent.getWidth() - reserved);
                }
                parent = parent.getParent();
            }
            return 900;
        }

        private Dimension measure(int width, boolean place) {
            Insets in = getInsets();
            int x = in.left;
            int y = in.top;
            int rowHeight = 0;
            int widest = 0;
            for (Component component : getComponents()) {
                if (!component.isVisible()) {
                    continue;
                }
                Dimension size = component.getPreferredSize();
                if (x > in.left && x + size.width > in.left + width) {
                    x = in.left;
                    y += rowHeight + vgap;
                    rowHeight = 0;
                }
                if (place) {
                    component.setBounds(x, y, size.width, size.height);
                }
                x += size.width + hgap;
                rowHeight = Math.max(rowHeight, size.height);
                widest = Math.max(widest, x - hgap - in.left);
            }
            int height = y + rowHeight + in.bottom;
            return new Dimension(widest + in.left + in.right, height);
        }
    }

    // ---- surfaces -----------------------------------------------------------------------
    /** A product card: a two pixel frame, a soft shadow, and a top highlight so it lifts. */
    public static final class Card extends JPanel {
        private final int radius;
        private final boolean dark;

        public Card(LayoutManager layout) {
            this(layout, 18);
        }

        public Card(LayoutManager layout, int radius) {
            this(layout, radius, false);
        }

        public Card(LayoutManager layout, int radius, boolean dark) {
            super(layout);
            this.radius = radius;
            this.dark = dark;
            setOpaque(false);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            for (int layer = 6; layer >= 1; layer--) {
                g.setColor(new Color(58, 32, 18, 7 + (6 - layer) * 3));
                g.fill(new RoundRectangle2D.Float(1f, 1f + layer * 1.6f, w - 2f, h - 2f, radius, radius));
            }
            g.setColor(dark ? MAROON : PAPER_CARD);
            g.fill(new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, radius, radius));
            g.setColor(alpha(Color.WHITE, dark ? 0.10f : 0.30f));
            g.drawLine(radius / 2, 2, w - radius / 2, 2);
            g.dispose();
            super.paintComponent(graphics);
        }

        @Override
        protected void paintChildren(Graphics graphics) {
            super.paintChildren(graphics);
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(dark ? DARK_HAIR : FRAME);
            g.setStroke(new BasicStroke(2f));
            g.draw(new RoundRectangle2D.Float(2f, 2f, getWidth() - 4f, getHeight() - 4f, radius, radius));
            g.dispose();
        }
    }

    // ---- sidebar navigation -------------------------------------------------------------
    public static final class Nav extends JButton {
        private final String glyph;
        private final Motion motion = motionOf(this);
        private boolean active;

        public Nav(String glyph, String label) {
            super(label);
            this.glyph = glyph;
            setOpaque(false);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setHorizontalAlignment(LEFT);
            setFont(semi(12));
            setForeground(DARK_MUTED);
            setBorder(pad(0, 12, 0, 12));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            hoverable(this);
        }

        public void setActive(boolean active) {
            if (this.active == active) {
                return;
            }
            this.active = active;
            if (!isDisplayable()) {
                motion.selectNow(active);
            } else {
                motion.select(active);
            }
            setForeground(active ? INK : DARK_MUTED);
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(190, 40);
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, 40);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            int w = getWidth();
            int h = getHeight();
            float hover = motion.hover();
            float sel = motion.select();
            RoundRectangle2D shape = new RoundRectangle2D.Float(1f, 1f, w - 2f, h - 2f, 7f, 7f);
            if (sel > 0.01f) {
                g.setColor(alpha(CREAM, sel));
                g.fill(shape);
            }
            if (hover > 0.01f) {
                g.setColor(alpha(Color.WHITE, 0.08f * hover * (1f - sel)));
                g.fill(shape);
            }
            Color content = mix(DARK_MUTED, DARK_TEXT, hover);
            content = mix(content, INK, sel);
            icon(g, glyph, 12, h / 2 - 8, 16, content);
            g.setFont(getFont());
            g.setColor(content);
            java.awt.FontMetrics metrics = g.getFontMetrics();
            g.drawString(getText(), 38, (h + metrics.getAscent() - metrics.getDescent()) / 2f);
            g.dispose();
        }
    }

    // ---- tables -------------------------------------------------------------------------
    public static JTable table(DefaultTableModel model) {
        JTable table = new JTable(model);
        table.setFillsViewportHeight(true);
        table.setRowHeight(44);
        table.setShowGrid(false);
        table.setShowVerticalLines(false);
        table.setShowHorizontalLines(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setBackground(TILE);
        table.setForeground(INK);
        table.setSelectionBackground(SELECT);
        table.setSelectionForeground(INK);
        table.setFont(semi(12));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_ALL_COLUMNS);
        table.setDefaultRenderer(Object.class, new Cell());
        RowHover hover = new RowHover(table);
        table.putClientProperty("rowHover", hover);
        ROW_HOVERS.add(hover);
        table.addMouseMotionListener(new java.awt.event.MouseMotionAdapter() {
            @Override
            public void mouseMoved(MouseEvent event) {
                hover.move(table.rowAtPoint(event.getPoint()));
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseExited(MouseEvent event) {
                hover.move(-1);
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setPreferredSize(new Dimension(0, 38));
        header.setBackground(TILE);
        header.setForeground(MUTED);
        header.setFont(EYEBROW);
        header.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, SEP_STRONG));
        header.setDefaultRenderer(new Head());
        header.setReorderingAllowed(false);
        return table;
    }

    /** Tighter side insets, for a table that has to fit three columns in a narrow card. */
    public static JTable compactTable(JTable table) {
        table.setDefaultRenderer(Object.class, new Cell(7));
        table.getTableHeader().setDefaultRenderer(new Head(7));
        return table;
    }

    private static boolean numeric(Object value) {
        if (value == null) {
            return false;
        }
        String text = value.toString().trim();
        return text.matches("[-+]?[0-9][0-9.,]*");
    }

    private static final class Cell extends DefaultTableCellRenderer {
        private final int inset;

        private Cell() {
            this(11);
        }

        private Cell(int inset) {
            this.inset = inset;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            boolean numeric = numeric(value);
            setHorizontalAlignment(numeric ? RIGHT : LEFT);
            setFont(numeric ? mono(12, Font.BOLD) : semi(12));
            setOpaque(true);
            if (selected) {
                setBackground(SELECT);
            } else {
                setBackground(mix(row % 2 == 1 ? ZEBRA : TILE, SELECT, rowHover(table, row)));
            }
            setForeground(INK);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, SEP),
                    pad(0, inset, 0, inset)));
            return this;
        }
    }

    private static final class Head extends DefaultTableCellRenderer {
        private final int inset;

        private Head() {
            this(11);
        }

        private Head(int inset) {
            this.inset = inset;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            super.getTableCellRendererComponent(table, value, selected, focus, row, column);
            String text = value == null ? "" : value.toString().toUpperCase();
            setHorizontalAlignment(numeric(value) ? RIGHT : LEFT);
            setOpaque(true);
            setBackground(TILE);
            setForeground(MUTED);
            setFont(EYEBROW);
            setText(text);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, SEP_STRONG),
                    pad(0, inset, 0, inset)));
            return this;
        }
    }

    /** Status as a small tonal badge that paints its own row background. */
    public static final class Status extends JPanel implements javax.swing.table.TableCellRenderer {
        private final JLabel label = new JLabel();
        private Color fill = SELECT;
        private Color text = MUTED;
        private Color rowBackground = PAPER_CARD;

        public Status() {
            super(null);
            setOpaque(true);
            label.setFont(tracked(9, Font.BOLD, 0.06f));
            label.setOpaque(false);
            add(label);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean selected,
                                                       boolean focus, int row, int column) {
            String text = value == null ? "" : value.toString().toUpperCase();
            switch (text) {
                case "OPEN" -> {
                    fill = alpha(MAROON, 0.15f);
                    this.text = MAROON;
                }
                case "PAID", "COMPLETED", "AVAILABLE" -> {
                    fill = alpha(INK, 0.10f);
                    this.text = INK;
                }
                default -> {
                    fill = alpha(FAINT, 0.14f);
                    this.text = MUTED;
                }
            }
            rowBackground = selected ? SELECT
                    : mix(row % 2 == 1 ? ZEBRA : PAPER_CARD, SELECT, rowHover(table, row));
            label.setText(text);
            label.setForeground(this.text);
            setBackground(rowBackground);
            setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, SEP),
                    pad(0, 0, 0, 0)));
            return this;
        }

        @Override
        public void doLayout() {
            java.awt.FontMetrics metrics = getFontMetrics(label.getFont());
            int w = metrics.stringWidth(label.getText()) + 18;
            int h = 20;
            int y = (getHeight() - h) / 2;
            label.setBounds(14 + 9, y, Math.max(w, 10), h);
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            graphics.setColor(rowBackground);
            graphics.fillRect(0, 0, getWidth(), getHeight());
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            java.awt.FontMetrics metrics = getFontMetrics(label.getFont());
            int w = metrics.stringWidth(label.getText()) + 18;
            int h = 20;
            g.setColor(fill);
            g.fillRoundRect(14, (getHeight() - h) / 2, w, h, 10, 10);
            g.setColor(SEP);
            g.drawLine(0, getHeight() - 1, getWidth(), getHeight() - 1);
            g.dispose();
        }
    }

    // ---- scrolling ----------------------------------------------------------------------
    public static JScrollPane scroll(Component view) {
        JScrollPane pane = new JScrollPane(view);
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setOpaque(false);
        pane.getViewport().setOpaque(true);
        pane.getViewport().setBackground(PAPER_CARD);
        pane.setBackground(PAPER_CARD);
        pane.getVerticalScrollBar().setUI(new ThinBar());
        pane.getHorizontalScrollBar().setUI(new ThinBar());
        pane.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));
        pane.getHorizontalScrollBar().setPreferredSize(new Dimension(0, 10));
        pane.getVerticalScrollBar().setUnitIncrement(24);
        return pane;
    }

    public static javax.swing.plaf.ScrollBarUI thinBar() {
        return new ThinBar();
    }

    private static final class ThinBar extends BasicScrollBarUI {
        @Override
        protected void configureScrollBarColors() {
            thumbColor = TRACK;
            trackColor = PAPER_CARD;
        }

        @Override
        protected JButton createDecreaseButton(int orientation) {
            return zeroButton();
        }

        @Override
        protected JButton createIncreaseButton(int orientation) {
            return zeroButton();
        }

        private JButton zeroButton() {
            JButton button = new JButton();
            Dimension zero = new Dimension(0, 0);
            button.setPreferredSize(zero);
            button.setMinimumSize(zero);
            button.setMaximumSize(zero);
            return button;
        }

        @Override
        protected void paintTrack(Graphics graphics, JComponent component, Rectangle bounds) {
            graphics.setColor(PAPER_CARD);
            graphics.fillRect(bounds.x, bounds.y, bounds.width, bounds.height);
        }

        @Override
        protected void paintThumb(Graphics graphics, JComponent component, Rectangle bounds) {
            if (bounds.isEmpty()) {
                return;
            }
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g.setColor(TRACK);
            if (scrollbar != null && scrollbar.getOrientation() == VERTICAL) {
                g.fillRoundRect(bounds.x + 3, bounds.y + 2, bounds.width - 6, bounds.height - 4, 6, 6);
            } else {
                g.fillRoundRect(bounds.x + 2, bounds.y + 3, bounds.width - 4, bounds.height - 6, 6, 6);
            }
            g.dispose();
        }
    }

    // ---- fields -------------------------------------------------------------------------
    /** A boxed input: labelled, one hairline border, an accent ring while focused. */
    public static void field(JTextField field) {
        field.setOpaque(true);
        field.setBackground(PAPER_LIFT);
        field.setFont(font(12, Font.PLAIN));
        field.setForeground(INK);
        field.setCaretColor(MAROON);
        field.setSelectionColor(alpha(MAROON, 0.22f));
        field.setSelectedTextColor(INK);
        field.setDisabledTextColor(FAINT);
        if (field instanceof javax.swing.JPasswordField password) {
            // Monospaced echo: every masked character reads as the same clear dot.
            password.setFont(mono(14, Font.BOLD));
        }
        field.setBorder(new InputBorder(false));
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                field.setBorder(new InputBorder(true));
                field.repaint();
            }

            @Override
            public void focusLost(FocusEvent event) {
                field.setBorder(new InputBorder(false));
                field.repaint();
            }
        });
    }

    private static final class InputBorder implements Border {
        private final boolean focused;

        private InputBorder(boolean focused) {
            this.focused = focused;
        }

        @Override
        public Insets getBorderInsets(Component c) {
            return new Insets(8, 11, 8, 11);
        }

        @Override
        public boolean isBorderOpaque() {
            return false;
        }

        @Override
        public void paintBorder(Component c, Graphics graphics, int x, int y, int w, int h) {
            // Stroke only: the field paints its own background, so the value stays visible.
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            RoundRectangle2D shape = new RoundRectangle2D.Float(x + 1f, y + 1f, w - 2f, h - 2f, 7f, 7f);
            if (focused) {
                g.setColor(alpha(MAROON, 0.20f));
                g.setStroke(new BasicStroke(4f));
                g.draw(new RoundRectangle2D.Float(x + 1.5f, y + 1.5f, w - 3f, h - 3f, 8f, 8f));
                g.setColor(MAROON);
                g.setStroke(new BasicStroke(1.8f));
            } else {
                g.setColor(FRAME);
                g.setStroke(new BasicStroke(2f));
            }
            g.draw(shape);
            g.dispose();
        }
    }

    // ---- sound --------------------------------------------------------------------------
    // The three interface sounds travel inside the source, base64 encoded, so a build that
    // never copies src\main\resources still has them. No resource path, no missing file.
    private static final String HOVER_DATA = "UklGRoQBAABXQVZFZm10IBAAAAABAAEAIlYAAESsAAACABAAZGF0YWABAAC0/ggLlAmS9Kjy0f42CqAIj/Tx8Xj8UAogCIX6vu9n/QwO/wvt+MLxnwK4CW4LFvcB8Ev8cQs0C4r2K/PP/74LYQnx9Ynvk/y/DZ4I8PdJ8yL+6wpCC9b69vDL/lMM4QtA+1XxZwFcCcwIo/t48Nr9rAiTCuP7afNNAGMK0gru+oTzSv3GDY0MU/ol9Hr6qgybCv/9QfXT+2MKzAq/9+3y5/pzCNMG4fzQ8Ej7GAo3DJL4/vIb/SMN6Avh/ffxFvyOCVwMqv478Wf6kwg1CND7IfTT+vYGcQlF+xD0E/8qCxcKCv3X9D/5TAzJC9f+rvU/+/sIlAeD/S3xGPmiB/0H4Ps58ZH4HgenBzb8K/HS/cwJ+ge4+z/zkvqhBkQMaAAR9C77QAbDB6b89PIi/Y0GUQd5AKP07virCF8HH/5o9xT9ZwnICFf9tPJq/EMI1wtN/Sbzh/y8CkIMQQC69v77";
    private static final String CLICK_DATA = "UklGRkoPAABXQVZFZm10IBAAAAABAAEAIlYAAESsAAACABAAZGF0YSYPAADt/IYSwAsy8ijnw/eaDBETLgJq7Ob5XhD5F2MBJOzd7VgC+g+5CVH32vHH/4QTTBAr87bu2f72ETET7/wE6nX42QitFeYHje448FgKJBWaBETv2+pSBKQU6Ahm+5DyM/zqDI4QWPnd6JP69Qs5EksHae+Q9c8INw9VBXDxV+zmAGoOgQtR9DHyKfmvDXoQegGm7Sv6HwrMEegCm+tv8QYCtQzBCpjwOO9HAgoRQwqH+PvurP3KCdAP3vqx7N746wmgES8FCPXZ8TsGWBGiByX2dO9TANIPCxCA+pTySP8IC2MPxwGw8uDy5wUAEGP+0O6k7p4GkxMkCznxbPKJATEMDw82/ansZv8QDEsOLQL48nPzrghGEPEA2O5p8fAG4AuhB0v0QOxt/lwQNQvg9En05P0QEWAKbPv863v5+AZLDK4B3fVi9oMCwQzDCsn1/PJE/MgKgwxx+FXsTf+RDWMQ5/nc80DzGgzgDuUA7vKZ94cCPQz+BhvzFu4B/W8K4gek9+buv/0vCk8N5PoAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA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";
    private static final String TICK_DATA = "UklGRpwJAABXQVZFZm10IBAAAAABAAEAIlYAAESsAAACABAAZGF0YXgJAAC//cgA4AtgCNcQ6A/TC9gPUAe8CGYA2/yT/eH/0PWf9jP8uAG3/2EABgqAAbcMxwarBMgCVgKrBGL5zPmM9krw/++A6b3p8ezr9MP1uvgVANECwgTTDG4NCgntC8gJIwvYBmj/IAQ5+T37kv4i+T3+9fsHBbkIOgkYDnYJOw0dC9UIngTCBNwBb/nT90jvqPNz8i/2D/Zj82D3YP2x+sgBeAGbAsUCBgkpApABzQD2Au75vfvS+8T+Cf8JASz+BgJRBHQLNw6+CIYJlgk6CBsIEAYCAGv6mfpk9+n21Phf9o31x/dC+qf34QA3AtUEfgXcArsCkf9EAhb8RPqi+fH3ivhS9qj2Q/n8+nn/t/+uCCMJkgd0CW8K+wnaBv8JdQjlAT7/6vkA+Ez4GPcY+zz3mfei/4j+pP28ATD/6AKjBfsDfwHs/Mz7wvhK+8r4E/qP9/f3c/29AGICpwQjB64I9gaYCawIBwbDBIwEXQLWAmMCl/1F/97+j/6F+5r75fwe/oL/DQNcBTkF0QLvAm4Ct/wi/rj9Z/sF+tb3IvYW+sb4B/0AABv/VgFABqgGyQQRBRkFaQjGBuYB4AMiAyEAk/0L/tr7q/tNAcMAXgGZBB4D+AX8BbcCLAIuAWH/Sv/m+/r6Mvjq+s33Y/id+T78fvuK/27/SQG4AoUBGAQaAwIC5QQdAVUBUQGV/9f9UP6A/uz/xv3IAKMA9gEhBcsEbwU8Bl8GegPhAuEAO/9S/t37B/sK+pz7zvoh/F/95vt0/k8BGgJNANoAUwK/AOsAjf/yAHsAHAC8/JD+bP7u/G4AwgExABoEOAN6BOsGlwYCBGQEvgPjAfv/9/4C/2P7X/x3++T5OfvN/D/9s/zNAAsBYQL1/6gAxf/HAXb/Of5e/jj/W/5C/O37uf5G/pz/zP7m/woDQQP2Ah8GUQWYBdQCUQTfABwCvf9e/i3+uf6G/C38rf1j/bX9mP72/vH/lwCoAMIBAQD3/03++P1N/FT8Sfsh/c/8TvzS/QAA2v7bAdoB5AJsBJwD8wMqBGgEBgJxAj4BPQD4/lf+Wv2M/aH9uP8O/2r/x/8TAmoC+QHYAFYA2/+C//r93v2+/N39mP2S/B38Sf58/Xb+lf5gAGoBJQLqAc0CpAHzARsBNQHL/yX/Pv+5/k3/M//j/w4AqwCMAQcBUwH7AlMBZALhARwADQFlABH/jf4Y/lD84fze/Mn9MP7a/hn/cQC8AFoB5gDGAAYBUwGLAIQBhwAzAM//o/8p/1L+AABHAE4A5gCmAQsBlgLlAZABsAEaAp8A4wCVAAv/Ov7l/ez97/2//Qv+fv0f/tv+NgD4/8UAFQA6AHsA6gCfADgAOv9E//T+3f5f/s3/Ef+9ADIBUAB+AXUC9AJFAu0BmAFNAq8ApgBk/2P/iP/3/cP+Qv7q/uP+jP7l/7X/av+q/4QAfwAzAMX/wv9g/77/R/4R/xH/Hf5c/17/BgCz/1MA3AAaAugB0gH5Aa4BJwHfAF8BMgCNAET/9f4L/47+0f6v/9T/BgAaALcA9QCaANAA6v+EAOX/6P9s/6v+IP75/v/9ef6I/sz+tf9tABYA+ADwAH8BdwE8AR8B9gBuAaQA/f9mADoAdf8L/x7/IP+U/43/9f80ALUAIwH/AI4AXQAzALn/U/+z/p3+E/8c/nj+sv4i/83+OP+W/x0AgQBDAVgBcwGfAIUA9wDmAD8AHABf/5j/BgD2/xgAXwDx/w0AUQDTABUBVwEWAd0AuwAqAOr/Iv90/7n+H//M/oX+ev7G/lr/s/+F/8b/YgCbAIsAbQCqABAAHwAPAEQA3v/0/5n/c/+S/0oATwA9AEEA0gAaAfwA2gARARYBUwDn/9P/lv+E//T+QP8n/wP/5/6c/1r/7/+9/+z/cAAyAKoATAD9/97/1//Z/+j/Rv9p/1P/7v+K/7D/7f9hAO0AFwEdAVUBQgHGAIQAxgBoALb/3/9+/1f/O/8d/w//Vf+E/wkAs/9YAAAAJABsAF4ACgCv/8f/kP+//zr/R/+Y/y3/hv/t/xsA7v8kAFkA+QCzAP8ACgGkAHUApgBFAOT/9/+f/4T/V//C/+j/3P8jAMr/AQA1AH4AfAAkAPv/8P/R/+D/XP+M/3H/dv94/3r/ev+l/9z/QQAbAFEAsQCEAHEAYgCKAFAAeQBJADQAxv+f/5r/zf/z/+v/7f8cAEwAZAB2AIAAYAANADwA3P/R/5X/m/9I/z7/PP89/6H/of+t/97/RAA2ADYAhAB8AJwANQBGAFAANwAmALz/yP+z/7//GQAIAEMAJwBwAFsAVgCKAJMAMgBFACYA3f/F/47/d/9n/33/gv9k/2f/n//d/9H/+v8IAE4AQQAXABMAHgAYAAsAyv/B/+T/yv/F/9X/HwACADIAOwBWAIsAngBqAFIAagAmAPn/HgDZ/9z/pf+7/5T/gP+A/7v/1/8CANv/FQAQACEABwAKABAAHQDQ/9v/4//m/6v/q//y/wUA+//2/04AQAB4AHEAhQBUAHQAPAAxADUAGQDW/8P/wP/A/7X/qf+9/+v/BgDg/w8AJQD9/y4A+v8MAPr/7f/H/8D/v/+w/8D/vP/K/8T/AAAQABgATQBeAFUASABVADYAKAAnAAAAAADz/8v/5f/C/+r/9f/x/+T/CQAOADYADAAyADIAGAANANv/9P/J/9X/yv+g/8T/1f+3/9j/AQD5/zIAIgBKAC8AQgBSACUAGwAZAAEA5//k/9z/AAD3/wcA7/8XAAIAIQAtACQAOwAnAB0AHQDq/wAA3//G/83/r//P/8D/wP/f/+H/5v8PAAAALQAcADAAPQAmACEACADx/+j/5f/1/+z/8/8IAPP/AgAfABAAGAArACMAKQAcAB8AEQDz//T/3//F/9z/vf+5/7z/2f/t//b/9P/7//z/GQAZABEAGAAKABQABADr//3/2v/r/+r/6//u/xEAAgAgADgAIwApADcALwAsACYABAD8/+7/2v/s/+P/3v/I/+j/7P/r//7//f/+////BAD//wMACwACAP//9P/g/+X/4f/u/+v/7P8AABYACwApABgAJQAnADQANgApABMAGAD+//L//P/u/+3/6//3/+3//v8AAAsABQAQAA0ABQAAAAQA8P/+/+L/2f/W/+r/2//Z/93/5v8AAAkAFAAeABQAJgAhACsAJwAjAAcAEgALAAUA7P/s/+n/6f8AAAMABAAOAA4ACQA=";

    private static final Preferences PREFS = preferences();
    private static boolean soundOn = readSoundPreference();
    private static Clip[] hoverClips = new Clip[0];
    private static Clip[] clickClips = new Clip[0];
    private static Clip[] tickClips = new Clip[0];
    private static int tickIndex;
    private static int hoverIndex;
    private static int clickIndex;
    private static long lastHover;
    private static long lastClick;
    private static Component lastHoverSource;

    private static Preferences preferences() {
        try {
            return Preferences.userNodeForPackage(UiKit.class);
        } catch (Throwable ignored) {
            return null;
        }
    }

    private static boolean readSoundPreference() {
        try {
            return PREFS == null || PREFS.getBoolean("sound", true);
        } catch (Throwable ignored) {
            return true;
        }
    }

    public static boolean soundEnabled() {
        return soundOn;
    }

    public static void setSoundEnabled(boolean enabled) {
        soundOn = enabled;
        try {
            if (PREFS != null) {
                PREFS.putBoolean("sound", enabled);
                PREFS.flush();
            }
        } catch (Throwable ignored) {
            // A locked-down preferences store must never stop the till from working.
        }
    }

    public static void installSound() {
        hoverClips = load(HOVER_DATA, "/ui-hover.wav", 3);
        clickClips = load(CLICK_DATA, "/ui-click.wav", 3);
        tickClips = load(TICK_DATA, "/ui-tick.wav", 4);
        Toolkit.getDefaultToolkit().addAWTEventListener(new AWTEventListener() {
            @Override
            public void eventDispatched(AWTEvent event) {
                if (!soundOn || !(event instanceof MouseEvent mouse)) {
                    return;
                }
                Object source = mouse.getSource();
                switch (mouse.getID()) {
                    case MouseEvent.MOUSE_ENTERED -> {
                        if (isHoverTarget(source) && source != lastHoverSource) {
                            long now = System.currentTimeMillis();
                            if (now - lastHover >= 120) {
                                lastHover = now;
                                lastHoverSource = (Component) source;
                                play(hoverClips, true);
                            }
                        }
                    }
                    case MouseEvent.MOUSE_PRESSED -> {
                        if (isClickTarget(source)) {
                            long now = System.currentTimeMillis();
                            if (now - lastClick >= 90) {
                                lastClick = now;
                                play(clickClips, false);
                            }
                        }
                    }
                    default -> {
                    }
                }
            }
        }, AWTEvent.MOUSE_EVENT_MASK);
    }

    /** A quiet tick, for the moments that move rather than click. */
    public static void tick() {
        if (!soundOn || tickClips.length == 0) {
            return;
        }
        try {
            Clip clip = tickClips[tickIndex++ % tickClips.length];
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        } catch (Throwable ignored) {
            // A machine without audio must still take orders.
        }
    }

    private static boolean isHoverTarget(Object source) {
        return source instanceof JButton || source instanceof JTable || source instanceof JComboBox;
    }

    private static boolean isClickTarget(Object source) {
        return source instanceof JButton || source instanceof JTable
                || source instanceof JComboBox || source instanceof JSpinner;
    }

    private static void play(Clip[] clips, boolean hover) {
        if (clips.length == 0) {
            return;
        }
        try {
            Clip clip;
            if (hover) {
                clip = clips[hoverIndex % clips.length];
                hoverIndex++;
            } else {
                clip = clips[clickIndex % clips.length];
                clickIndex++;
            }
            clip.stop();
            clip.setFramePosition(0);
            clip.start();
        } catch (Throwable ignored) {
            // Silence is better than a crash when the machine has no audio output.
        }
    }

    private static Clip[] load(String base64, String resource, int copies) {
        try {
            byte[] data;
            javax.sound.sampled.AudioFormat format;
            if (base64 != null && !base64.isEmpty()) {
                data = java.util.Base64.getDecoder().decode(base64);
                try (AudioInputStream stream = AudioSystem.getAudioInputStream(
                        new java.io.ByteArrayInputStream(data))) {
                    format = stream.getFormat();
                }
            } else {
                URL url = UiKit.class.getResource(resource);
                if (url == null) {
                    return new Clip[0];
                }
                try (AudioInputStream stream = AudioSystem.getAudioInputStream(url)) {
                    data = stream.readAllBytes();
                    format = stream.getFormat();
                }
            }
            if (data.length == 0) {
                return new Clip[0];
            }
            List<Clip> clips = new ArrayList<>();
            for (int i = 0; i < copies; i++) {
                Clip clip = AudioSystem.getClip();
                clip.open(format, data, 0, data.length);
                clips.add(clip);
            }
            return clips.toArray(new Clip[0]);
        } catch (Throwable ignored) {
            return new Clip[0];
        }
    }

    /** Diagnostic for the build check: how many of each clip decoded. */
    public static String soundStatus() {
        return "hover=" + hoverClips.length + " click=" + clickClips.length
                + " tick=" + tickClips.length;
    }

    /** Text is drawn plainly: hierarchy comes from size and weight, never from a shadow. */
    public static final class ShadowLabelUI extends javax.swing.plaf.basic.BasicLabelUI {
        @Override
        protected void paintEnabledText(JLabel label, Graphics graphics, String text,
                                        int textX, int textY) {
            Graphics2D g = (Graphics2D) graphics.create();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING,
                    RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.dispose();
            super.paintEnabledText(label, graphics, text, textX, textY);
        }
    }

    // ---- look and feel ------------------------------------------------------------------
    public static void install() {
        Font body = font(12, Font.PLAIN);
        UIManager.put("Panel.background", PAPER);
        UIManager.put("OptionPane.background", PAPER_CARD);
        UIManager.put("OptionPane.messageForeground", INK);
        UIManager.put("OptionPane.messageFont", font(12, Font.PLAIN));
        UIManager.put("OptionPane.buttonFont", font(12, Font.BOLD));
        UIManager.put("Label.font", body);
        UIManager.put("LabelUI", ShadowLabelUI.class.getName());
        UIManager.put("Label.foreground", INK);
        UIManager.put("Button.font", font(12, Font.BOLD));
        UIManager.put("Button.background", PAPER_LIFT);
        UIManager.put("Button.foreground", INK);
        UIManager.put("Button.select", SELECT);
        UIManager.put("Button.gradient", null);
        UIManager.put("Button.border", BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(HAIR), pad(7, 14, 7, 14)));
        UIManager.put("Button.focus", BorderFactory.createEmptyBorder());
        UIManager.put("Button.disabledText", FAINT);
        UIManager.put("TextField.font", body);
        UIManager.put("TextField.background", PAPER_LIFT);
        UIManager.put("TextField.foreground", INK);
        UIManager.put("TextField.caretForeground", MAROON);
        UIManager.put("PasswordField.font", body);
        UIManager.put("Spinner.font", body);
        UIManager.put("ComboBox.font", body);
        UIManager.put("ComboBox.background", PAPER_LIFT);
        UIManager.put("Table.font", font(12, Font.PLAIN));
        UIManager.put("Table.background", PAPER_CARD);
        UIManager.put("Table.foreground", INK);
        UIManager.put("Table.selectionBackground", SELECT);
        UIManager.put("Table.selectionForeground", INK);
        UIManager.put("TableHeader.font", EYEBROW);
        UIManager.put("TableHeader.background", PAPER_CARD);
        UIManager.put("TableHeader.foreground", MUTED);
        UIManager.put("ToolTip.font", font(11, Font.PLAIN));
        UIManager.put("ToolTip.background", INK);
        UIManager.put("ToolTip.foreground", CREAM);
        UIManager.put("ToolTip.border", pad(5, 8, 5, 8));
        UIManager.put("ScrollPane.background", PAPER_CARD);
        UIManager.put("Viewport.background", PAPER_CARD);
        UIManager.put("List.font", body);
        UIManager.put("List.background", PAPER_LIFT);
        UIManager.put("List.selectionBackground", SELECT);
        UIManager.put("CheckBox.font", body);
        UIManager.put("RadioButton.font", body);
        UIManager.put("Slider.background", PAPER);
        installSound();
    }

    private UiKit() {
    }

    static {
        SwingUtilities.invokeLater(() -> {
            // Warm the family lookups once so the first frame does not stall on font queries.
            font(12, Font.PLAIN);
        });
    }
}
