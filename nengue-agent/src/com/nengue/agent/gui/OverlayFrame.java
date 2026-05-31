package com.nengue.agent.gui;

import com.nengue.agent.config.NengueConfig;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.RoundRectangle2D;

/**
 * Transparent Swing overlay — always visible on top of MC regardless of GL state.
 * Works with any client / obfuscation level. Toggle with F6 / RSHIFT.
 */
public final class OverlayFrame {

    // ── Layout ────────────────────────────────────────────────────────────────
    private static final int W     = 230;
    private static final int ROW_H = 28;
    private static final int PAD   = 14;

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color C_BG       = new Color(6,  7,  18, 225);
    private static final Color C_HEADER   = new Color(15, 12, 38, 245);
    private static final Color C_BORDER   = new Color(80, 40, 200, 180);
    private static final Color C_TITLE    = new Color(170, 110, 255);
    private static final Color C_SUB      = new Color(90,  90, 130);
    private static final Color C_ON       = new Color(60,  220, 100);
    private static final Color C_OFF      = new Color(200,  55,  55);
    private static final Color C_LABEL    = new Color(200, 200, 230);
    private static final Color C_SUBLABEL = new Color(120, 120, 160);
    private static final Color C_ROW_HOVER= new Color(255, 255, 255, 18);
    private static final Color C_ACCENT   = new Color(100, 50, 255);

    private static JWindow  window;
    private static JPanel   rootPanel;
    private static boolean  swingReady;
    private static boolean  visible;
    private static int      dragX, dragY;

    private OverlayFrame() {}

    // ── Public API ────────────────────────────────────────────────────────────

    public static void toggle() {
        if (visible) close(); else open();
    }

    public static void open() {
        visible = true;
        ensureInit();
        SwingUtilities.invokeLater(() -> {
            if (window != null) {
                rebuildRows();
                window.setVisible(true);
                window.toFront();
            }
        });
    }

    public static void close() {
        visible = false;
        if (window != null) {
            SwingUtilities.invokeLater(() -> window.setVisible(false));
        }
    }

    public static boolean isOpen() {
        return visible;
    }

    /** Call from the tick thread; rebuilds labels so values stay current. */
    public static void refresh() {
        if (visible && swingReady) {
            SwingUtilities.invokeLater(OverlayFrame::rebuildRows);
        }
    }

    // ── Init ──────────────────────────────────────────────────────────────────

    private static void ensureInit() {
        if (swingReady) return;
        swingReady = true;
        SwingUtilities.invokeLater(() -> {
            try {
                // Nimbus keeps the per-pixel transparency working
                for (UIManager.LookAndFeelInfo laf : UIManager.getInstalledLookAndFeels()) {
                    if ("Nimbus".equals(laf.getName())) {
                        UIManager.setLookAndFeel(laf.getClassName());
                        break;
                    }
                }
            } catch (Throwable ignored) {}

            window = new JWindow();
            window.setBackground(new Color(0, 0, 0, 0));
            window.setAlwaysOnTop(true);
            window.setFocusableWindowState(false); // never steal focus from MC

            rootPanel = buildRoot();
            window.setContentPane(rootPanel);
            window.setSize(W, rootPanel.getPreferredSize().height);

            // Drag support — grab title bar
            MouseAdapter drag = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e)  { dragX = e.getX(); dragY = e.getY(); }
                @Override public void mouseDragged(MouseEvent e)  {
                    Point loc = window.getLocation();
                    window.setLocation(loc.x + e.getX() - dragX, loc.y + e.getY() - dragY);
                }
            };
            rootPanel.addMouseListener(drag);
            rootPanel.addMouseMotionListener(drag);

            // Initial position — top-left with small margin
            window.setLocation(12, 60);
        });
    }

    // ── UI construction ───────────────────────────────────────────────────────

    private static JPanel buildRoot() {
        JPanel root = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                int w = getWidth(), h = getHeight();

                // Drop shadow
                for (int i = 4; i >= 1; i--) {
                    g2.setColor(new Color(0, 0, 0, 30));
                    g2.fillRoundRect(i, i, w - 1, h - 1, 16, 16);
                }

                // Main background
                g2.setColor(C_BG);
                g2.fillRoundRect(0, 0, w - 1, h - 1, 14, 14);

                // Header background
                g2.setColor(C_HEADER);
                g2.fillRoundRect(0, 0, w - 1, 48, 14, 14);
                g2.fillRect(0, 34, w - 1, 14);

                // Accent bar below header
                GradientPaint gp = new GradientPaint(0, 48, C_ACCENT, w, 48, new Color(200, 80, 255));
                g2.setPaint(gp);
                g2.fillRect(0, 46, w - 1, 3);

                // Border
                g2.setPaint(new GradientPaint(0, 0, C_BORDER, 0, h, new Color(40, 20, 100, 80)));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, w - 2, h - 2, 14, 14);

                g2.dispose();
            }
        };
        root.setLayout(new BoxLayout(root, BoxLayout.Y_AXIS));
        root.setOpaque(false);

        root.add(buildHeader());
        root.add(Box.createVerticalStrut(6));

        // Module rows
        root.add(buildToggleRow("Reach",     () -> NengueConfig.reachEnabled,
                v -> { NengueConfig.reachEnabled = v; NengueConfig.save(); }));
        root.add(buildValueRow("  dist",
                () -> String.format("%.1f", NengueConfig.reach),
                () -> { NengueConfig.reach = NengueConfig.reach >= 6 ? 3 : NengueConfig.reach + 0.5; NengueConfig.save(); }));

        root.add(buildSpacer());

        root.add(buildToggleRow("Velocity",  () -> NengueConfig.velocityEnabled,
                v -> { NengueConfig.velocityEnabled = v; NengueConfig.save(); }));
        root.add(buildValueRow("  horiz",
                () -> (int) NengueConfig.velocityHorizontal + "%",
                () -> { NengueConfig.velocityHorizontal = (NengueConfig.velocityHorizontal + 10) % 110; NengueConfig.save(); }));
        root.add(buildValueRow("  vert",
                () -> (int) NengueConfig.velocityVertical + "%",
                () -> { NengueConfig.velocityVertical = (NengueConfig.velocityVertical + 10) % 110; NengueConfig.save(); }));

        root.add(buildSpacer());

        root.add(buildToggleRow("Speed",     () -> NengueConfig.speedEnabled,
                v -> { NengueConfig.speedEnabled = v; NengueConfig.save(); }));
        root.add(buildValueRow("  mult",
                () -> String.format("%.1fx", NengueConfig.speedMult),
                () -> { NengueConfig.speedMult = NengueConfig.speedMult >= 3 ? 1 : NengueConfig.speedMult + 0.2; NengueConfig.save(); }));

        root.add(buildSpacer());

        root.add(buildToggleRow("Fly",        () -> NengueConfig.flyEnabled,
                v -> { NengueConfig.flyEnabled = v; NengueConfig.save(); }));
        root.add(buildValueRow("  speed",
                () -> String.format("%.1f", NengueConfig.flySpeed),
                () -> { NengueConfig.flySpeed = NengueConfig.flySpeed >= 2 ? 0.4 : NengueConfig.flySpeed + 0.2; NengueConfig.save(); }));

        root.add(buildSpacer());

        root.add(buildToggleRow("AutoClick", () -> NengueConfig.autoClickEnabled,
                v -> { NengueConfig.autoClickEnabled = v; NengueConfig.save(); }));

        root.add(Box.createVerticalStrut(10));
        root.add(buildFooter());
        root.add(Box.createVerticalStrut(8));

        return root;
    }

    private static JPanel buildHeader() {
        JPanel p = new JPanel(new BorderLayout(0, 2));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 50));
        p.setBorder(BorderFactory.createEmptyBorder(10, PAD, 4, PAD));

        JLabel title = new JLabel("NENGUE CLIENT");
        title.setFont(new Font("Segoe UI", Font.BOLD, 13));
        title.setForeground(C_TITLE);

        JLabel hint = new JLabel("F6 / RSHIFT · arrastar para mover");
        hint.setFont(new Font("Segoe UI", Font.PLAIN, 9));
        hint.setForeground(C_SUB);

        p.add(title, BorderLayout.NORTH);
        p.add(hint,  BorderLayout.SOUTH);
        return p;
    }

    private static JPanel buildToggleRow(String label,
                                          BoolSupplier getter, BoolConsumer setter) {
        JPanel row = new JPanel(new BorderLayout()) {
            boolean hovered = false;
            { addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
                @Override public void mouseExited (MouseEvent e) { hovered = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) {
                    setter.accept(!getter.getAsBoolean());
                    repaint();
                    rebuildRows();
                }
            }); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
            @Override protected void paintComponent(Graphics g) {
                if (hovered) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(C_ROW_HOVER);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, ROW_H));
        row.setBorder(BorderFactory.createEmptyBorder(0, PAD, 0, PAD - 2));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(C_LABEL);
        lbl.setOpaque(false);

        JPanel pill = buildPill(getter);

        row.add(lbl,  BorderLayout.WEST);
        row.add(pill, BorderLayout.EAST);
        return row;
    }

    private static JPanel buildValueRow(String label, StringSupplier getter, Runnable onClick) {
        JPanel row = new JPanel(new BorderLayout()) {
            boolean hovered = false;
            { addMouseListener(new MouseAdapter() {
                @Override public void mouseEntered(MouseEvent e) { hovered = true;  repaint(); }
                @Override public void mouseExited (MouseEvent e) { hovered = false; repaint(); }
                @Override public void mouseClicked(MouseEvent e) { onClick.run(); rebuildRows(); }
            }); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); }
            @Override protected void paintComponent(Graphics g) {
                if (hovered) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(C_ROW_HOVER);
                    g2.fillRoundRect(0, 0, getWidth(), getHeight(), 6, 6);
                    g2.dispose();
                }
                super.paintComponent(g);
            }
        };
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        row.setBorder(BorderFactory.createEmptyBorder(0, PAD, 0, PAD - 2));

        JLabel lbl = new JLabel(label);
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        lbl.setForeground(C_SUBLABEL);

        JLabel val = new JLabel(getter.get());
        val.setFont(new Font("Segoe UI", Font.BOLD, 10));
        val.setForeground(new Color(160, 130, 255));

        row.add(lbl, BorderLayout.WEST);
        row.add(val, BorderLayout.EAST);
        return row;
    }

    private static JPanel buildPill(BoolSupplier getter) {
        JPanel pill = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean on = getter.getAsBoolean();
                Color bg = on ? C_ON : C_OFF;
                g2.setColor(new Color(bg.getRed(), bg.getGreen(), bg.getBlue(), 50));
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.setColor(bg);
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, getHeight(), getHeight());
                g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                String txt = on ? "ON" : "OFF";
                FontMetrics fm = g2.getFontMetrics();
                g2.setColor(on ? C_ON : C_OFF);
                g2.drawString(txt,
                        (getWidth()  - fm.stringWidth(txt)) / 2,
                        (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
        };
        pill.setOpaque(false);
        pill.setPreferredSize(new Dimension(38, 18));
        return pill;
    }

    private static Component buildSpacer() {
        JPanel sep = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(new Color(80, 60, 140, 60));
                g.fillRect(PAD, getHeight() / 2, getWidth() - PAD * 2, 1);
            }
        };
        sep.setOpaque(false);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));
        return sep;
    }

    private static JPanel buildFooter() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.CENTER, 0, 0));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        JLabel lbl = new JLabel("v14 · github.com/nengue");
        lbl.setFont(new Font("Segoe UI", Font.PLAIN, 8));
        lbl.setForeground(new Color(60, 60, 90));
        p.add(lbl);
        return p;
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    /** Rebuild all rows to reflect current config values. Must run on EDT. */
    private static void rebuildRows() {
        if (window == null || rootPanel == null) return;
        rootPanel.removeAll();

        // Re-populate (same structure as buildRoot)
        JPanel fresh = buildRoot();
        window.setContentPane(fresh);
        rootPanel = fresh;

        MouseAdapter drag = new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e)  { dragX = e.getX(); dragY = e.getY(); }
            @Override public void mouseDragged(MouseEvent e)  {
                Point loc = window.getLocation();
                window.setLocation(loc.x + e.getX() - dragX, loc.y + e.getY() - dragY);
            }
        };
        rootPanel.addMouseListener(drag);
        rootPanel.addMouseMotionListener(drag);

        window.setSize(W, rootPanel.getPreferredSize().height);
        window.revalidate();
        window.repaint();
    }

    // ── Functional interfaces (Java 8 compatible) ─────────────────────────────

    interface BoolSupplier { boolean getAsBoolean(); }
    interface BoolConsumer { void accept(boolean value); }
    interface StringSupplier { String get(); }
}
