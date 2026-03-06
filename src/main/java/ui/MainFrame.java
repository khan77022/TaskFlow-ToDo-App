package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.RoundRectangle2D;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingWorker;
import javax.swing.Timer;

import service.AnalyticsService;
import service.ReminderService;
import service.TaskService;

public class MainFrame extends JFrame {

    private final TaskService      taskService      = new TaskService();
    private final ReminderService  reminderService  = new ReminderService();
    private final AnalyticsService analyticsService = new AnalyticsService();

    private final CardLayout cardLayout = new CardLayout();
    private final JPanel     cardPanel  = new JPanel(cardLayout);

    private DashboardPanel dashboardPanel;
    private TaskPanel      taskPanel;
    private CategoryPanel  categoryPanel;
    private AnalyticsPanel analyticsPanel;
    private FocusPanel     focusPanel;

    private JLabel productivityLabel;
    private JLabel clockLabel;
    private JLabel userLabel;
    private JLabel themeToggle;

    private final DateTimeFormatter CLOCK_FMT =
        DateTimeFormatter.ofPattern("EEE, MMM d  |  hh:mm a");

    private static final String CARD_DASHBOARD  = "Dashboard";
    private static final String CARD_TASKS      = "Tasks";
    private static final String CARD_CATEGORIES = "Categories";
    private static final String CARD_ANALYTICS  = "Analytics";
    private static final String CARD_FOCUS      = "Focus Mode";

    public MainFrame(String username) {
        setTitle("TaskFlow");
        setSize(1360, 840);
        setMinimumSize(new Dimension(1080, 680));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        getContentPane().setBackground(Theme.BG_APP);

        addWindowListener(new WindowAdapter() {
            public void windowClosing(WindowEvent e) {
                reminderService.stop();
                dao.DatabaseConnection.close();
            }
        });

        reminderService.initTray();   // register system tray icon once at startup
        buildUI(username);
        initData();
        startClock();
        setVisible(true);
    }

    private void buildUI(String username) {
        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG_APP);
        root.setOpaque(true);

        dashboardPanel = new DashboardPanel(taskService);
        taskPanel      = new TaskPanel(taskService, this::onDataChanged);
        categoryPanel  = new CategoryPanel(taskService, this::onDataChanged);
        analyticsPanel = new AnalyticsPanel(taskService);
        focusPanel     = new FocusPanel(taskService, this::onDataChanged);

        cardPanel.setOpaque(false);
        cardPanel.add(dashboardPanel, CARD_DASHBOARD);
        cardPanel.add(taskPanel,      CARD_TASKS);
        cardPanel.add(categoryPanel,  CARD_CATEGORIES);
        cardPanel.add(analyticsPanel, CARD_ANALYTICS);
        cardPanel.add(focusPanel,     CARD_FOCUS);

        JPanel sidebar = buildSidebar(username);
        JPanel header  = buildHeader(username);

        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);
        body.add(sidebar,   BorderLayout.WEST);
        body.add(cardPanel, BorderLayout.CENTER);

        root.add(header, BorderLayout.NORTH);
        root.add(body,   BorderLayout.CENTER);
        setContentPane(root);
    }

    // ── Premium Header ────────────────────────────────────────────────
    private JPanel buildHeader(String username) {
        JPanel h = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                // Subtle gradient header
                if (Theme.isDark()) {
                    g2.setPaint(new GradientPaint(0,0,new Color(14,15,24),getWidth(),0,new Color(20,21,34)));
                } else {
                    g2.setPaint(new GradientPaint(0,0,new Color(255,255,255),getWidth(),0,new Color(248,249,255)));
                }
                g2.fillRect(0, 0, getWidth(), getHeight());
                // Bottom divider
                g2.setColor(Theme.BORDER);
                g2.fillRect(0, getHeight()-1, getWidth(), 1);
                g2.dispose();
            }
        };
        h.setPreferredSize(new Dimension(0, Theme.HEADER_H));
        h.setOpaque(false);
        h.setBorder(BorderFactory.createEmptyBorder(0, Theme.PAD_LG, 0, Theme.PAD_LG));

        // ── Left: Logo ────────────────────────────────────────────────
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        left.setOpaque(false);

        // Logo mark
        JPanel logoMark = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0,0,Theme.ACCENT,getWidth(),getHeight(),Theme.PURPLE));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),8,8));
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 14));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("TF", (getWidth()-fm.stringWidth("TF"))/2, (getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(30, 30); }
        };
        logoMark.setOpaque(false);

        JLabel appName = new JLabel("TaskFlow");
        appName.setFont(new Font("Segoe UI", Font.BOLD, 17));
        appName.setForeground(Theme.TEXT_PRIMARY);

        left.add(logoMark); left.add(appName);

        // ── Right: Stats, User, Clock, Theme ─────────────────────────
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);

        // Score badge
        productivityLabel = new JLabel("Score: —");
        productivityLabel.setFont(Theme.FONT_SMALL);
        productivityLabel.setForeground(Theme.TEXT_MUTED);
        productivityLabel.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, Theme.PAD));

        // Separator
        JPanel sep1 = vSep();

        // User chip
        JPanel userChip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(Theme.ACCENT, 20));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),20,20));
                g2.dispose();
            }
        };
        userChip.setOpaque(false);
        userChip.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));

        // Avatar circle
        JPanel avatar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0,0,Theme.ACCENT,getWidth(),getHeight(),Theme.PURPLE));
                g2.fillOval(0,0,getWidth(),getHeight());
                g2.setColor(Color.WHITE);
                g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                String init = username.isEmpty() ? "?" : String.valueOf(username.charAt(0)).toUpperCase();
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(init, (getWidth()-fm.stringWidth(init))/2, (getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(22, 22); }
        };
        avatar.setOpaque(false);

        userLabel = new JLabel(username);
        userLabel.setFont(Theme.FONT_SMALL);
        userLabel.setForeground(Theme.TEXT_SECONDARY);

        userChip.add(avatar); userChip.add(userLabel);

        JPanel sep2 = vSep();

        // Clock
        clockLabel = new JLabel();
        clockLabel.setFont(Theme.FONT_SMALL);
        clockLabel.setForeground(Theme.TEXT_MUTED);
        clockLabel.setBorder(BorderFactory.createEmptyBorder(0, Theme.PAD, 0, Theme.PAD));

        JPanel sep3 = vSep();

        // Theme toggle
        themeToggle = new JLabel(Theme.isDark() ? "[::]  Light" : "[::]  Dark");
        themeToggle.setFont(Theme.FONT_SMALL);
        themeToggle.setForeground(Theme.TEXT_MUTED);
        themeToggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        themeToggle.setBorder(BorderFactory.createEmptyBorder(0, Theme.PAD, 0, 0));
        themeToggle.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                Theme.toggleMode();
                themeToggle.setText(Theme.isDark() ? "[::]  Light" : "[::]  Dark");
                getContentPane().setBackground(Theme.BG_APP);
                ((JPanel)getContentPane()).repaint();
            }
            public void mouseEntered(MouseEvent e) { themeToggle.setForeground(Theme.ACCENT_LIGHT); }
            public void mouseExited(MouseEvent e)  { themeToggle.setForeground(Theme.TEXT_MUTED); }
        });

        right.add(productivityLabel); right.add(sep1);
        right.add(userChip);          right.add(sep2);
        right.add(clockLabel);        right.add(sep3);
        right.add(themeToggle);

        h.add(left,  BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private JPanel vSep() {
        JPanel sep = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.BORDER);
                g.fillRect(getWidth()/2, 0, 1, getHeight());
            }
        };
        sep.setOpaque(false);
        sep.setPreferredSize(new Dimension(1, 20));
        return sep;
    }

    // ── Sidebar ───────────────────────────────────────────────────────
    private JPanel buildSidebar(String username) {
        JPanel sidebar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setColor(Theme.BG_SIDEBAR);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // Right edge line
                g2.setColor(Theme.BORDER);
                g2.fillRect(getWidth()-1, 0, 1, getHeight());
                g2.dispose();
            }
        };
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(Theme.SIDEBAR_W, 0));
        sidebar.setOpaque(false);
        sidebar.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_SM, Theme.PAD_LG, Theme.PAD_SM));

        // Section label
        JLabel navLabel = new JLabel("NAVIGATION");
        navLabel.setFont(new Font("Segoe UI", Font.BOLD, 9));
        navLabel.setForeground(Theme.TEXT_MUTED);
        navLabel.setBorder(BorderFactory.createEmptyBorder(0, 12, 8, 0));
        navLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(navLabel);

        NavItem[] items = {
            new NavItem("Dashboard",  CARD_DASHBOARD,  Theme.ACCENT,      "dashboard"),
            new NavItem("Tasks",      CARD_TASKS,      Theme.TEAL_FG,     "tasks"),
            new NavItem("Categories", CARD_CATEGORIES, Theme.PURPLE_FG,   "categories"),
            new NavItem("Analytics",  CARD_ANALYTICS,  Theme.SUCCESS_FG,  "analytics"),
            new NavItem("Focus Mode", CARD_FOCUS,      Theme.WARNING_FG,  "focus"),
        };

        NavItem[] sel = {items[0]};
        items[0].setSelected(true);

        for (NavItem item : items) {
            sidebar.add(item);
            sidebar.add(Box.createVerticalStrut(3));
            item.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    sel[0].setSelected(false);
                    item.setSelected(true);
                    sel[0] = item;
                    navigateTo(item.cardName);
                }
            });
        }

        sidebar.add(Box.createVerticalGlue());

        // Footer version label
        JLabel ver = new JLabel("TaskFlow v2.0");
        ver.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        ver.setForeground(Theme.TEXT_DISABLED);
        ver.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));
        ver.setAlignmentX(Component.LEFT_ALIGNMENT);
        sidebar.add(ver);

        return sidebar;
    }

    private void navigateTo(String card) {
        cardLayout.show(cardPanel, card);
        switch (card) {
            case CARD_DASHBOARD:  dashboardPanel.refresh();  break;
            case CARD_TASKS:      taskPanel.refresh();       break;
            case CARD_CATEGORIES: categoryPanel.refresh();   break;
            case CARD_ANALYTICS:  analyticsPanel.refresh();  break;
            case CARD_FOCUS:      focusPanel.refresh();      break;
        }
    }

    // ── Bootstrap ─────────────────────────────────────────────────────
    private void initData() {
        new SwingWorker<Void, Void>() {
            @Override protected Void doInBackground() throws Exception {
                taskService.init();
                taskService.purgeOldCompletedTasks(); // auto-remove completed tasks > 48h
                return null;
            }
            @Override protected void done() {
                try {
                    get();
                    dashboardPanel.refresh(); taskPanel.refresh();
                    categoryPanel.refresh();  analyticsPanel.refresh();
                    updateScore();
                    startReminders();
                } catch (Exception e) {
                    Throwable cause = e.getCause() != null ? e.getCause() : e;
                    JOptionPane.showMessageDialog(MainFrame.this,
                        "Database error:\n" + cause.getMessage(),
                        "Connection Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void onDataChanged() {
        dashboardPanel.refresh();
        analyticsPanel.refresh();
        focusPanel.refresh();
        updateScore();
    }

    private void updateScore() {
        try {
            List<model.Task> tasks = taskService.getAllTasks();
            int score = analyticsService.getProductivityScore(tasks);
            Color c = score >= 70 ? Theme.SUCCESS_FG : score >= 40 ? Theme.WARNING_FG : Theme.DANGER_FG;
            productivityLabel.setText("Score: " + score + "%");
            productivityLabel.setForeground(c);
        } catch (Exception ignored) {}
    }

    private void startReminders() {
        reminderService.start(() -> {
            try { return taskService.getAllTasks(); } catch (Exception e) { return List.of(); }
        });
    }

    private void startClock() {
        Timer t = new Timer(1000, e -> clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT)));
        t.start();
        clockLabel.setText(LocalDateTime.now().format(CLOCK_FMT));
    }

    // ── NavItem ───────────────────────────────────────────────────────
    private static class NavItem extends JPanel {
        final String cardName;
        private boolean selected = false;
        private boolean hover    = false;
        private final JLabel textLbl;
        private final Color  iconColor;
        private final String iconType;

        NavItem(String label, String card, Color iconColor, String iconType) {
            this.cardName  = card;
            this.iconColor = iconColor;
            this.iconType  = iconType;
            setLayout(new BorderLayout());
            setOpaque(false);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // Icon canvas
            JPanel ic = new JPanel() {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    Color col = selected ? iconColor : hover ? iconColor : Theme.alpha(iconColor, 160);
                    g2.setColor(col);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    drawIcon(g2, iconType, getWidth()/2, getHeight()/2);
                    g2.dispose();
                }
            };
            ic.setOpaque(false);
            ic.setPreferredSize(new Dimension(46, 46));

            textLbl = new JLabel(label);
            textLbl.setFont(Theme.FONT_NAV);
            textLbl.setForeground(Theme.TEXT_MUTED);
            textLbl.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));

            add(ic,      BorderLayout.WEST);
            add(textLbl, BorderLayout.CENTER);

            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    hover = true; repaint();
                    textLbl.setForeground(Theme.TEXT_PRIMARY);
                }
                public void mouseExited(MouseEvent e) {
                    hover = false; repaint();
                    textLbl.setForeground(selected ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
                }
            });
        }

        void setSelected(boolean s) {
            selected = s;
            textLbl.setFont(s ? new Font("Segoe UI", Font.BOLD, 13) : Theme.FONT_NAV);
            textLbl.setForeground(s ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
            repaint();
        }

        private void drawIcon(Graphics2D g2, String type, int cx, int cy) {
            switch (type) {
                case "dashboard":
                    g2.drawRoundRect(cx-9,cy-9,7,7,2,2); g2.drawRoundRect(cx+2,cy-9,7,7,2,2);
                    g2.drawRoundRect(cx-9,cy+2,7,7,2,2); g2.drawRoundRect(cx+2,cy+2,7,7,2,2);
                    break;
                case "tasks":
                    g2.fillOval(cx-10,cy-7,4,4); g2.drawLine(cx-5,cy-5,cx+9,cy-5);
                    g2.fillOval(cx-10,cy-1,4,4); g2.drawLine(cx-5,cy+1,cx+9,cy+1);
                    g2.fillOval(cx-10,cy+5,4,4); g2.drawLine(cx-5,cy+7,cx+5,cy+7);
                    break;
                case "categories":
                    g2.drawRoundRect(cx-9,cy-8,11,9,3,3); g2.drawRoundRect(cx+3,cy-8,7,9,3,3);
                    g2.drawRoundRect(cx-9,cy+1,7,9,3,3);  g2.drawRoundRect(cx-1,cy+1,11,9,3,3);
                    break;
                case "analytics":
                    g2.drawLine(cx-9,cy+7,cx-9,cy-2); g2.drawLine(cx-5,cy+7,cx-5,cy-7);
                    g2.drawLine(cx-1,cy+7,cx-1,cy+1); g2.drawLine(cx+3,cy+7,cx+3,cy-5);
                    g2.drawLine(cx+7,cy+7,cx+7,cy+3); g2.drawLine(cx-9,cy+7,cx+7,cy+7);
                    break;
                case "focus":
                    g2.drawOval(cx-6,cy-6,12,12); g2.fillOval(cx-2,cy-2,5,5);
                    for (int a=0;a<360;a+=60) {
                        double r=Math.toRadians(a);
                        g2.drawLine((int)(cx+8*Math.cos(r)),(int)(cy+8*Math.sin(r)),
                                    (int)(cx+11*Math.cos(r)),(int)(cy+11*Math.sin(r)));
                    }
                    break;
            }
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            if (selected) {
                // Gradient selection highlight
                g2.setPaint(new GradientPaint(0,0,Theme.alpha(iconColor, 35),
                    getWidth(),0,Theme.alpha(iconColor, 8)));
                g2.fill(new RoundRectangle2D.Float(4, 2, getWidth()-8, getHeight()-4, Theme.RADIUS, Theme.RADIUS));
                // Left accent bar
                g2.setColor(iconColor);
                g2.fill(new RoundRectangle2D.Float(0, 8, 3, getHeight()-16, 3, 3));
            } else if (hover) {
                g2.setColor(Theme.BG_HOVER);
                g2.fill(new RoundRectangle2D.Float(4, 2, getWidth()-8, getHeight()-4, Theme.RADIUS, Theme.RADIUS));
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }
}