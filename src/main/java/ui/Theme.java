package ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.border.Border;

public final class Theme {

    // ── Mode ──────────────────────────────────────────────────────────
    public enum Mode { DARK, LIGHT }
    private static Mode mode = Mode.DARK;

    public static Mode  getMode()  { return mode; }
    public static boolean isDark() { return mode == Mode.DARK; }

    public static void setMode(Mode m) { mode = m; sync(); }
    public static void toggleMode()    { setMode(isDark() ? Mode.LIGHT : Mode.DARK); }

    // ── Dark palette (deep blue-black base) ───────────────────────────
    private static final Color D_BG_APP      = new Color(10,  11,  18);
    private static final Color D_BG_SIDEBAR  = new Color(13,  14,  22);
    private static final Color D_BG_CONTENT  = new Color(10,  11,  18);
    private static final Color D_BG_CARD     = new Color(18,  20,  32);
    private static final Color D_BG_CARD2    = new Color(24,  26,  40);
    private static final Color D_BG_INPUT    = new Color(28,  30,  46);
    private static final Color D_BG_HOVER    = new Color(34,  36,  56);
    private static final Color D_BG_SEL      = new Color(79, 140, 255, 35);
    private static final Color D_BG_ROW_ALT  = new Color(14,  16,  26);
    private static final Color D_TXT_PRI     = new Color(232, 234, 248);
    private static final Color D_TXT_SEC     = new Color(152, 158, 196);
    private static final Color D_TXT_MUT     = new Color(80,  86,  126);
    private static final Color D_TXT_DIS     = new Color(44,  48,  72);
    private static final Color D_BORDER      = new Color(34,  36,  58);

    // ── Light palette ─────────────────────────────────────────────────
    private static final Color L_BG_APP      = new Color(244, 245, 252);
    private static final Color L_BG_SIDEBAR  = new Color(255, 255, 255);
    private static final Color L_BG_CONTENT  = new Color(238, 240, 252);
    private static final Color L_BG_CARD     = new Color(255, 255, 255);
    private static final Color L_BG_CARD2    = new Color(248, 249, 255);
    private static final Color L_BG_INPUT    = new Color(234, 236, 252);
    private static final Color L_BG_HOVER    = new Color(218, 224, 250);
    private static final Color L_BG_SEL      = new Color(79, 140, 255, 28);
    private static final Color L_BG_ROW_ALT  = new Color(246, 247, 254);
    private static final Color L_TXT_PRI     = new Color(12,  14,  34);
    private static final Color L_TXT_SEC     = new Color(52,  58,  100);
    private static final Color L_TXT_MUT     = new Color(108, 116, 162);
    private static final Color L_TXT_DIS     = new Color(170, 176, 214);
    private static final Color L_BORDER      = new Color(204, 208, 236);

    // ── Live fields ───────────────────────────────────────────────────
    public static Color BG_APP      = D_BG_APP;
    public static Color BG_SIDEBAR  = D_BG_SIDEBAR;
    public static Color BG_CONTENT  = D_BG_CONTENT;
    public static Color BG_CARD     = D_BG_CARD;
    public static Color BG_CARD2    = D_BG_CARD2;
    public static Color BG_INPUT    = D_BG_INPUT;
    public static Color BG_HOVER    = D_BG_HOVER;
    public static Color BG_SELECTED = D_BG_SEL;
    public static Color BG_ROW_ALT  = D_BG_ROW_ALT;
    public static Color TEXT_PRIMARY   = D_TXT_PRI;
    public static Color TEXT_SECONDARY = D_TXT_SEC;
    public static Color TEXT_MUTED     = D_TXT_MUT;
    public static Color TEXT_DISABLED  = D_TXT_DIS;
    public static Color BORDER         = D_BORDER;

    private static void sync() {
        boolean d = isDark();
        BG_APP      = d ? D_BG_APP     : L_BG_APP;
        BG_SIDEBAR  = d ? D_BG_SIDEBAR : L_BG_SIDEBAR;
        BG_CONTENT  = d ? D_BG_CONTENT : L_BG_CONTENT;
        BG_CARD     = d ? D_BG_CARD    : L_BG_CARD;
        BG_CARD2    = d ? D_BG_CARD2   : L_BG_CARD2;
        BG_INPUT    = d ? D_BG_INPUT   : L_BG_INPUT;
        BG_HOVER    = d ? D_BG_HOVER   : L_BG_HOVER;
        BG_SELECTED = d ? D_BG_SEL     : L_BG_SEL;
        BG_ROW_ALT  = d ? D_BG_ROW_ALT : L_BG_ROW_ALT;
        TEXT_PRIMARY   = d ? D_TXT_PRI : L_TXT_PRI;
        TEXT_SECONDARY = d ? D_TXT_SEC : L_TXT_SEC;
        TEXT_MUTED     = d ? D_TXT_MUT : L_TXT_MUT;
        TEXT_DISABLED  = d ? D_TXT_DIS : L_TXT_DIS;
        BORDER         = d ? D_BORDER  : L_BORDER;
        for (Window w : Window.getWindows()) { SwingUtilities.updateComponentTreeUI(w); w.repaint(); }
    }

    // ── Accent / semantic colors ───────────────────────────────────────
    public static final Color ACCENT         = new Color(79,  140, 255);
    public static final Color ACCENT_HOVER   = new Color(100, 158, 255);
    public static final Color ACCENT_LIGHT   = new Color(140, 188, 255);
    public static final Color ACCENT_DIM     = new Color(79,  140, 255, 28);
    public static final Color SUCCESS        = new Color(32,  148, 52);
    public static final Color SUCCESS_FG     = new Color(72,  210, 100);
    public static final Color SUCCESS_DIM    = new Color(32,  148, 52,  28);
    public static final Color DANGER         = new Color(215, 50,  50);
    public static final Color DANGER_FG      = new Color(255, 100, 88);
    public static final Color DANGER_DIM     = new Color(215, 50,  50,  28);
    public static final Color WARNING        = new Color(205, 138, 0);
    public static final Color WARNING_FG     = new Color(255, 196, 52);
    public static final Color WARNING_DIM    = new Color(205, 138, 0,   28);
    public static final Color PURPLE         = new Color(118, 80,  200);
    public static final Color PURPLE_FG      = new Color(180, 150, 255);
    public static final Color PURPLE_DIM     = new Color(118, 80,  200, 28);
    public static final Color TEAL           = new Color(20,  184, 166);
    public static final Color TEAL_FG        = new Color(72,  218, 202);

    public static final Color PRIORITY_HIGH_BG   = new Color(215, 50,  50,  38);
    public static final Color PRIORITY_HIGH_FG   = new Color(255, 100, 88);
    public static final Color PRIORITY_MED_BG    = new Color(205, 138, 0,   38);
    public static final Color PRIORITY_MED_FG    = new Color(255, 196, 52);
    public static final Color PRIORITY_LOW_BG    = new Color(79,  140, 255, 38);
    public static final Color PRIORITY_LOW_FG    = new Color(140, 188, 255);
    public static final Color STATUS_PENDING_BG  = new Color(205, 138, 0,   28);
    public static final Color STATUS_PENDING_FG  = new Color(255, 196, 52);
    public static final Color STATUS_DONE_BG     = new Color(32,  148, 52,  28);
    public static final Color STATUS_DONE_FG     = new Color(72,  210, 100);
    public static final Color STATUS_COMPLETED_BG = STATUS_DONE_BG;
    public static final Color STATUS_COMPLETED_FG = STATUS_DONE_FG;

    // ── Typography ────────────────────────────────────────────────────
    public static final Font FONT_DISPLAY = new Font("Segoe UI", Font.BOLD,  30);
    public static final Font FONT_TITLE   = new Font("Segoe UI", Font.BOLD,  22);
    public static final Font FONT_H1      = new Font("Segoe UI", Font.BOLD,  17);
    public static final Font FONT_H2      = new Font("Segoe UI", Font.BOLD,  14);
    public static final Font FONT_H3      = new Font("Segoe UI", Font.BOLD,  12);
    public static final Font FONT_BODY    = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_SMALL   = new Font("Segoe UI", Font.PLAIN, 11);
    public static final Font FONT_LABEL   = new Font("Segoe UI", Font.BOLD,  11);
    public static final Font FONT_MONO    = new Font("Consolas",  Font.PLAIN, 12);
    public static final Font FONT_NAV     = new Font("Segoe UI", Font.PLAIN, 13);
    public static final Font FONT_TASK    = new Font("Segoe UI", Font.PLAIN, 13);

    // ── Spacing (8-px grid) ───────────────────────────────────────────
    public static final int SIDEBAR_W  = 232;
    public static final int HEADER_H   = 60;
    public static final int ROW_H      = 52;
    public static final int PAD_XS     = 4;
    public static final int PAD_SM     = 8;
    public static final int PAD        = 16;
    public static final int PAD_LG     = 24;
    public static final int PAD_XL     = 32;
    public static final int RADIUS_SM  = 6;
    public static final int RADIUS     = 10;
    public static final int RADIUS_LG  = 14;

    private Theme() {}

    // ── Button factories ──────────────────────────────────────────────
    public static JButton primaryButton(String text) {
        return gradientBtn(text, ACCENT, ACCENT_HOVER, Color.WHITE);
    }
    public static JButton dangerButton(String text) {
        return gradientBtn(text, DANGER, new Color(235, 65, 65), Color.WHITE);
    }
    public static JButton successButton(String text) {
        return gradientBtn(text, SUCCESS, new Color(40, 168, 60), Color.WHITE);
    }

    public static JButton ghostButton(String text) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean hov = getModel().isRollover();
                g2.setColor(hov ? BG_HOVER : new Color(0,0,0,0));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),RADIUS,RADIUS));
                g2.setColor(alpha(BORDER, hov ? 255 : 180));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-1,getHeight()-1,RADIUS,RADIUS));
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        b.setForeground(TEXT_SECONDARY); b.setFont(FONT_BODY);
        b.setContentAreaFilled(false); b.setOpaque(false);
        b.setBorderPainted(false); b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Dimension d = b.getPreferredSize();
        b.setPreferredSize(new Dimension(d.width + 24, 36));
        return b;
    }

    private static JButton gradientBtn(String text, Color bg, Color hover, Color fg) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean h = getModel().isRollover(), p = getModel().isPressed();
                Color top = p ? bg.darker() : h ? hover : mix(bg, Color.WHITE, 0.05f);
                Color bot = p ? bg.darker().darker() : h ? bg : bg;
                g2.setPaint(new GradientPaint(0, 0, top, 0, getHeight(), bot));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),RADIUS,RADIUS));
                if (!p) {
                    g2.setColor(new Color(255,255,255, h ? 12 : 20));
                    g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight()/2f,RADIUS,RADIUS));
                }
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        b.setForeground(fg); b.setFont(FONT_BODY);
        b.setContentAreaFilled(false); b.setOpaque(false);
        b.setBorderPainted(false); b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Dimension d = b.getPreferredSize();
        b.setPreferredSize(new Dimension(d.width + 28, 36));
        return b;
    }

    // ── Input factories ───────────────────────────────────────────────
    public static JTextField styledField(String ph) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean foc = hasFocus();
                g2.setColor(BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),RADIUS,RADIUS));
                g2.setColor(foc ? ACCENT : BORDER);
                g2.setStroke(new BasicStroke(foc ? 1.5f : 1f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-1,getHeight()-1,RADIUS,RADIUS));
                g2.dispose(); super.paintComponent(g);
            }
        };
        f.setOpaque(false); f.setForeground(TEXT_PRIMARY); f.setCaretColor(ACCENT_LIGHT); f.setFont(FONT_BODY);
        f.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        if (ph != null) {
            f.setText(ph); f.setForeground(TEXT_MUTED);
            f.addFocusListener(new java.awt.event.FocusAdapter() {
                public void focusGained(java.awt.event.FocusEvent e) {
                    if (f.getText().equals(ph)) { f.setText(""); f.setForeground(TEXT_PRIMARY); }
                    f.repaint();
                }
                public void focusLost(java.awt.event.FocusEvent e) {
                    if (f.getText().isBlank()) { f.setText(ph); f.setForeground(TEXT_MUTED); }
                    f.repaint();
                }
            });
        }
        return f;
    }

    public static JTextArea styledArea(int rows) {
        JTextArea a = new JTextArea(rows, 1);
        a.setFont(FONT_BODY); a.setForeground(TEXT_PRIMARY); a.setBackground(BG_INPUT);
        a.setCaretColor(ACCENT_LIGHT); a.setLineWrap(true); a.setWrapStyleWord(true);
        a.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(8, 12, 8, 12)));
        return a;
    }

    public static JComboBox<String> styledCombo(String[] items) {
        JComboBox<String> box = new JComboBox<>(items);
        box.setBackground(BG_INPUT); box.setForeground(TEXT_PRIMARY); box.setFont(FONT_BODY);
        box.setBorder(BorderFactory.createLineBorder(BORDER, 1, true));
        box.setRenderer(new DefaultListCellRenderer() {
            public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean s, boolean f) {
                super.getListCellRendererComponent(l, v, i, s, f);
                setBackground(s ? ACCENT : BG_INPUT); setForeground(s ? Color.WHITE : TEXT_PRIMARY);
                setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12)); return this;
            }
        });
        return box;
    }

    // ── Component factories ───────────────────────────────────────────
    public static JLabel badge(String text, Color fg, Color bg) {
        JLabel lbl = new JLabel(text, SwingConstants.CENTER) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Pill background
                g2.setColor(bg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                // Subtle border
                g2.setColor(new Color(fg.getRed(), fg.getGreen(), fg.getBlue(), 60));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth()-1, getHeight()-1, getHeight(), getHeight()));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 11));
        lbl.setForeground(fg);
        lbl.setBorder(BorderFactory.createEmptyBorder(3, 12, 3, 12));
        lbl.setOpaque(false);
        lbl.setHorizontalAlignment(SwingConstants.CENTER);
        return lbl;
    }

    /** Card panel with soft shadow, rounded corners */
    public static JPanel card() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                g2.setColor(new Color(0, 0, 0, isDark() ? 55 : 18));
                g2.fill(new RoundRectangle2D.Float(2, 3, getWidth()-4, getHeight()-2, RADIUS_LG, RADIUS_LG));
                // Card body
                g2.setColor(BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth()-2, getHeight()-3, RADIUS_LG, RADIUS_LG));
                // Edge highlight
                g2.setColor(new Color(BORDER.getRed(), BORDER.getGreen(), BORDER.getBlue(), 100));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth()-3, getHeight()-4, RADIUS_LG, RADIUS_LG));
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(BorderFactory.createEmptyBorder(PAD_LG, PAD_LG, PAD_LG, PAD_LG));
        return p;
    }

    public static Border inputBorder() {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER, 1, true),
            BorderFactory.createEmptyBorder(6, 12, 6, 12));
    }

    // ── Utilities ─────────────────────────────────────────────────────
    public static Color alpha(Color c, int a) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), a);
    }
    public static Color mix(Color a, Color b, float t) {
        return new Color(
            Math.min(255, (int)(a.getRed()   * (1-t) + b.getRed()   * t)),
            Math.min(255, (int)(a.getGreen() * (1-t) + b.getGreen() * t)),
            Math.min(255, (int)(a.getBlue()  * (1-t) + b.getBlue()  * t)));
    }

    public static Component vgap(int h) { return Box.createVerticalStrut(h); }
    public static Component hgap(int w) { return Box.createHorizontalStrut(w); }
}