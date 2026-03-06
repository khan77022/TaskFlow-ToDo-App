package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import dao.DatabaseConnection;

public class LoginFrame extends JFrame {

    private JTextField     usernameField;
    private JPasswordField passwordField;
    private JLabel         statusLabel;
    private JButton        actionBtn;
    private boolean        showPass = false;
    private boolean        regMode  = false;

    public LoginFrame() {
        setTitle("TaskFlow");
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        ensureUsersTable();
        buildUI();
    }

    private void buildUI() {
        getContentPane().removeAll();

        // ── Outer transparent screen-fill panel ──────────────────────
        // We use a full-screen layered approach: a transparent panel that
        // centres the card using GridBagLayout.
        JPanel screen = new JPanel(new GridBagLayout()) {
            @Override protected void paintComponent(Graphics g) {
                // dim background slightly in light mode
                if (!Theme.isDark()) {
                    g.setColor(new Color(0, 0, 0, 18));
                    g.fillRect(0, 0, getWidth(), getHeight());
                }
                super.paintComponent(g);
            }
        };
        screen.setOpaque(false);

        // ── Card ──────────────────────────────────────────────────────
        JPanel card = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                g2.setColor(new Color(0,0,0, Theme.isDark() ? 80 : 20));
                g2.fill(new RoundRectangle2D.Float(4,6,getWidth()-8,getHeight()-4,22,22));
                GradientPaint gp = Theme.isDark()
                    ? new GradientPaint(0, 0, new Color(12, 13, 22), 0, getHeight(), new Color(18, 20, 32))
                    : new GradientPaint(0, 0, new Color(252, 253, 255), 0, getHeight(), new Color(246, 248, 255));
                g2.setPaint(gp);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                // Top accent shimmer
                g2.setColor(new Color(255,255,255, Theme.isDark() ? 6 : 35));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),44,20,20));
                // Border ring (accent-tinted)
                g2.setColor(Theme.alpha(Theme.ACCENT, Theme.isDark() ? 60 : 40));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new RoundRectangle2D.Float(0.6f, 0.6f, getWidth()-1.2f, getHeight()-1.2f, 20, 20));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setPreferredSize(new Dimension(440, regMode ? 570 : 520));

        // Drag via card
        final Point[] drag = {null};
        card.addMouseListener(new MouseAdapter() {
            public void mousePressed(MouseEvent e) { drag[0] = e.getPoint(); }
        });
        card.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseDragged(MouseEvent e) {
                if (drag[0] != null) {
                    Point loc = getLocation();
                    setLocation(loc.x + e.getX() - drag[0].x, loc.y + e.getY() - drag[0].y);
                }
            }
        });

        // ── Top control row ───────────────────────────────────────────
        JPanel topRow = new JPanel(new BorderLayout());
        topRow.setOpaque(false);
        topRow.setBorder(new EmptyBorder(14, 18, 0, 18));

        // Theme toggle — plain label, no background box
        JLabel themeBtn = new JLabel(Theme.isDark() ? "[::]  Light mode" : "[::]  Dark mode");
        themeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        themeBtn.setForeground(Theme.TEXT_MUTED);
        themeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        themeBtn.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { Theme.toggleMode(); buildUI(); }
            public void mouseEntered(MouseEvent e) { themeBtn.setForeground(Theme.TEXT_SECONDARY); }
            public void mouseExited (MouseEvent e) { themeBtn.setForeground(Theme.TEXT_MUTED); }
        });

        // Close — just a plain ✕ label, no box
        JLabel closeBtn = new JLabel("X");
        closeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        closeBtn.setForeground(new Color(100, 100, 110));
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.setBorder(new EmptyBorder(0, 0, 0, 2));
        closeBtn.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { System.exit(0); }
            public void mouseEntered(MouseEvent e) { closeBtn.setForeground(Theme.DANGER_FG); }
            public void mouseExited (MouseEvent e) { closeBtn.setForeground(new Color(100, 100, 110)); }
        });

        topRow.add(themeBtn, BorderLayout.WEST);
        topRow.add(closeBtn, BorderLayout.EAST);

        // ── Form body ─────────────────────────────────────────────────
        JPanel form = new JPanel() {
            @Override public Dimension getMaximumSize() {
                return new Dimension(440, super.getMaximumSize().height);
            }
        };
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(10, 44, 36, 44));

        // Logo
        JLabel logo = new JLabel("TF") {
            private float pulse = 0;
            { new Timer(22, e -> { pulse = (pulse + 1.5f) % 360; repaint(); }).start(); }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int cx = getWidth()/2, cy = getHeight()/2, r = 32;
                float a = 0.18f + 0.13f * (float)Math.sin(Math.toRadians(pulse));
                g2.setPaint(new RadialGradientPaint(cx, cy, r, new float[]{0f, 1f},
                    new Color[]{new Color(0, 120, 212, (int)(a * 310)), new Color(0, 0, 0, 0)}));
                g2.fillOval(cx - r, cy - r, r * 2, r * 2);
                g2.dispose();
                super.paintComponent(g);
            }
        };
        logo.setFont(new Font("Segoe UI", Font.BOLD, 34));
        logo.setForeground(Theme.ACCENT_LIGHT);
        logo.setAlignmentX(CENTER_ALIGNMENT);
        logo.setHorizontalAlignment(SwingConstants.CENTER);
        logo.setMaximumSize(new Dimension(Integer.MAX_VALUE, 80));
        logo.setPreferredSize(new Dimension(80, 80));

        JLabel appName = new JLabel("TaskFlow");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 26));
        appName.setForeground(Theme.TEXT_PRIMARY);
        appName.setAlignmentX(CENTER_ALIGNMENT);

        JLabel tagline = new JLabel(regMode ? "Create your account" : "Sign in to continue");
        tagline.setFont(Theme.FONT_BODY);
        tagline.setForeground(Theme.TEXT_MUTED);
        tagline.setAlignmentX(CENTER_ALIGNMENT);

        // thin divider
        JPanel divider = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.BORDER);
                g.fillRect(0, getHeight()/2, getWidth(), 1);
            }
        };
        divider.setOpaque(false);
        divider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 18));
        divider.setAlignmentX(CENTER_ALIGNMENT);

        // Fields
        usernameField = buildTextField("Enter username");
        passwordField = buildPassField();
        JTextField emailField = regMode ? buildTextField("Optional — for recovery") : null;
        JPanel passRow = buildPassRow();

        statusLabel = new JLabel(" ");
        statusLabel.setFont(Theme.FONT_SMALL);
        statusLabel.setForeground(Theme.DANGER_FG);
        statusLabel.setAlignmentX(CENTER_ALIGNMENT);

        actionBtn = buildActionButton(regMode ? "Create Account" : "Sign In");
        actionBtn.addActionListener(e -> { if (regMode) doRegister(); else doLogin(); });

        JButton switchBtn = new JButton(regMode ? "← Already have an account? Sign in" : "New to TaskFlow? Create a free account");
        switchBtn.setFont(Theme.FONT_SMALL);
        switchBtn.setForeground(Theme.ACCENT_LIGHT);
        switchBtn.setContentAreaFilled(false); switchBtn.setBorderPainted(false);
        switchBtn.setFocusPainted(false);
        switchBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        switchBtn.setAlignmentX(CENTER_ALIGNMENT);
        switchBtn.addActionListener(e -> { regMode = !regMode; buildUI(); });
        switchBtn.addMouseListener(new MouseAdapter(){
            public void mouseEntered(MouseEvent e){ switchBtn.setForeground(Theme.ACCENT); }
            public void mouseExited (MouseEvent e){ switchBtn.setForeground(Theme.ACCENT_LIGHT); }
        });

        // Assemble form
        form.add(logo);      form.add(vgap(4));
        form.add(appName);   form.add(vgap(3));
        form.add(tagline);   form.add(vgap(16));
        form.add(divider);   form.add(vgap(16));
        form.add(fLabel("Username")); form.add(vgap(5));
        form.add(usernameField);      form.add(vgap(13));
        if (regMode && emailField != null) {
            form.add(fLabel("Email (optional)")); form.add(vgap(5));
            form.add(emailField);                 form.add(vgap(13));
        }
        form.add(fLabel("Password")); form.add(vgap(5));
        form.add(passRow);            form.add(vgap(5));
        form.add(statusLabel);        form.add(vgap(14));
        form.add(actionBtn);          form.add(vgap(10));
        form.add(switchBtn);
        if (!regMode) {
            form.add(vgap(12));
            JLabel hint = new JLabel("Default: admin / admin123");
            hint.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            hint.setForeground(Theme.TEXT_DISABLED);
            hint.setAlignmentX(CENTER_ALIGNMENT);
            form.add(hint);
        }

        card.add(topRow, BorderLayout.NORTH);
        card.add(form,   BorderLayout.CENTER);

        screen.add(card);

        // Size the window to screen, transparent
        Dimension screen_sz = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(screen_sz.width, screen_sz.height);
        setExtendedState(JFrame.MAXIMIZED_BOTH);
        setContentPane(screen);
        revalidate(); repaint();
        if (!isVisible()) setVisible(true);
    }

    // ── Auth ──────────────────────────────────────────────────────────
    private void doLogin() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());
        if (user.isEmpty() || pass.isEmpty()) { shakeErr("Please fill in all fields."); return; }
        actionBtn.setEnabled(false); actionBtn.setText("Signing in…");
        new SwingWorker<Boolean, Void>() {
            @Override protected Boolean doInBackground() throws Exception {
                try (PreparedStatement ps = DatabaseConnection.get()
                        .prepareStatement("SELECT id FROM users WHERE username=? AND password_hash=?")) {
                    ps.setString(1, user); ps.setString(2, sha256(pass));
                    try (ResultSet rs = ps.executeQuery()) { return rs.next(); }
                }
            }
            @Override protected void done() {
                try {
                    if (get()) { dispose(); new MainFrame(user); }
                    else {
                        actionBtn.setEnabled(true); actionBtn.setText("Sign In");
                        passwordField.setText(""); passwordField.requestFocus();
                        shakeErr("Incorrect username or password.");
                    }
                } catch (Exception ex) {
                    actionBtn.setEnabled(true); actionBtn.setText("Sign In");
                    setStatus("Error: " + (ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage()));
                }
            }
        }.execute();
    }

    private void doRegister() {
        String user = usernameField.getText().trim();
        String pass = new String(passwordField.getPassword());
        if (user.isEmpty())      { shakeErr("Username is required."); return; }
        if (pass.length() < 6)   { shakeErr("Password must be at least 6 characters."); return; }
        actionBtn.setEnabled(false); actionBtn.setText("Creating…");
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                try (PreparedStatement ps = DatabaseConnection.get()
                        .prepareStatement("INSERT INTO users(username,password_hash) VALUES(?,?)")) {
                    ps.setString(1, user); ps.setString(2, sha256(pass)); ps.executeUpdate();
                }
                return null;
            }
            @Override protected void done() {
                try { get(); dispose(); new MainFrame(user); }
                catch (Exception ex) {
                    actionBtn.setEnabled(true); actionBtn.setText("Create Account");
                    String m = ex.getCause() != null ? ex.getCause().getMessage() : ex.getMessage();
                    shakeErr((m != null && (m.contains("Duplicate") || m.contains("UNIQUE")))
                        ? "Username already taken. Try another." : m);
                }
            }
        }.execute();
    }

    // ── Schema ────────────────────────────────────────────────────────
    private void ensureUsersTable() {
        try (Statement st = DatabaseConnection.get().createStatement()) {
            st.executeUpdate("CREATE TABLE IF NOT EXISTS users(" +
                "id INT AUTO_INCREMENT PRIMARY KEY," +
                "username VARCHAR(100) NOT NULL UNIQUE," +
                "password_hash VARCHAR(64) NOT NULL)");
            ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM users");
            if (rs.next() && rs.getInt(1) == 0)
                st.executeUpdate("INSERT INTO users(username,password_hash) VALUES('admin','" + sha256("admin123") + "')");
        } catch (SQLException ignored) {}
    }

    private String sha256(String s) {
        try {
            java.security.MessageDigest md = java.security.MessageDigest.getInstance("SHA-256");
            byte[] h = md.digest(s.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            for (byte b : h) sb.append(String.format("%02x", b));
            return sb.toString();
        } catch (Exception e) { return s; }
    }

    // ── Builders ──────────────────────────────────────────────────────
    private JTextField buildTextField(String hint) {
        JTextField f = new JTextField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.dispose(); super.paintComponent(g);
            }
        };
        f.setFont(Theme.FONT_BODY); f.setForeground(Theme.TEXT_MUTED);
        f.setCaretColor(Theme.ACCENT_LIGHT); f.setOpaque(false);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(9, 13, 9, 13)));
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        f.setAlignmentX(CENTER_ALIGNMENT);
        f.setText(hint);
        f.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (f.getText().equals(hint)) { f.setText(""); f.setForeground(Theme.TEXT_PRIMARY); }
            }
            public void focusLost(FocusEvent e) {
                if (f.getText().isBlank()) { f.setText(hint); f.setForeground(Theme.TEXT_MUTED); }
            }
        });
        f.addActionListener(e -> { if (regMode) doRegister(); else doLogin(); });
        return f;
    }

    private JPasswordField buildPassField() {
        JPasswordField pf = new JPasswordField() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.dispose(); super.paintComponent(g);
            }
        };
        pf.setFont(Theme.FONT_BODY); pf.setForeground(Theme.TEXT_PRIMARY);
        pf.setCaretColor(Theme.ACCENT_LIGHT); pf.setOpaque(false); pf.setEchoChar('●');
        pf.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(Theme.BORDER, 1, true),
            BorderFactory.createEmptyBorder(9, 13, 9, 13)));
        pf.addActionListener(e -> { if (regMode) doRegister(); else doLogin(); });
        return pf;
    }

    private JPanel buildPassRow() {
        JPanel row = new JPanel(new BorderLayout(0, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        row.setAlignmentX(CENTER_ALIGNMENT);

        // eye toggle — clean text, no border
        JLabel eye = new JLabel(showPass ? "Hide" : "Show");
        eye.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        eye.setForeground(Theme.ACCENT_LIGHT);
        eye.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        eye.setBorder(new EmptyBorder(0, 6, 0, 2));
        eye.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                showPass = !showPass;
                passwordField.setEchoChar(showPass ? (char) 0 : '●');
                eye.setText(showPass ? "Hide" : "Show");
            }
            public void mouseEntered(MouseEvent e) { eye.setForeground(Theme.ACCENT); }
            public void mouseExited (MouseEvent e) { eye.setForeground(Theme.ACCENT_LIGHT); }
        });
        row.add(passwordField, BorderLayout.CENTER);
        row.add(eye, BorderLayout.EAST);
        return row;
    }

    private JButton buildActionButton(String label) {
        JButton b = new JButton(label) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = getModel().isPressed() ? Theme.ACCENT.darker()
                    : getModel().isRollover() ? Theme.ACCENT_HOVER : Theme.ACCENT;
                g2.setPaint(new GradientPaint(0, 0, base, 0, getHeight(), base.darker()));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() / 2f, Theme.RADIUS, Theme.RADIUS));
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        b.setFont(new Font("Segoe UI", Font.BOLD, 14));
        b.setForeground(Color.WHITE);
        b.setContentAreaFilled(false); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        b.setAlignmentX(CENTER_ALIGNMENT);
        return b;
    }

    // ── Status / shake ────────────────────────────────────────────────
    private void setStatus(String msg) { statusLabel.setText(msg); }

    private void shakeErr(String msg) {
        setStatus(msg);
        int ox = actionBtn.getX();
        Timer t = new Timer(36, null);
        int[] step = {0};
        int[] off = {-7, 7, -5, 5, -2, 2, 0};
        t.addActionListener(e -> {
            if (step[0] < off.length) actionBtn.setLocation(ox + off[step[0]++], actionBtn.getY());
            else { actionBtn.setLocation(ox, actionBtn.getY()); ((Timer) e.getSource()).stop(); }
        });
        t.start();
    }

    private JLabel fLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_LABEL); l.setForeground(Theme.TEXT_MUTED);
        l.setAlignmentX(CENTER_ALIGNMENT); return l;
    }
    private Component vgap(int h) { return Box.createVerticalStrut(h); }
}