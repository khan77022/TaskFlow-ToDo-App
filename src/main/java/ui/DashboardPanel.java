package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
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
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.Arc2D;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;

import model.Task;
import service.AnalyticsService;
import service.ReminderService;
import service.SuggestionService;
import service.TaskService;

public class DashboardPanel extends JPanel {

    private final TaskService       taskService;
    private final AnalyticsService  analytics = new AnalyticsService();
    private final SuggestionService suggSvc   = new SuggestionService();

    // Stat card value labels
    private JLabel lblTotal, lblCompleted, lblPending, lblOverdue, lblScore;
    private JLabel pctLabel;
    private AnimatedProgressBar completionBar;
    private JPanel  suggestionsPanel;
    private DonutChart donutChart;

    // Animated counter support
    private int[] animTargets = new int[5];
    private int[] animCurrent = new int[5];
    private javax.swing.Timer animTimer;

    // Overdue alert — shown at most once per session
    private boolean overdueAlertShown = false;

    public DashboardPanel(TaskService taskService) {
        this.taskService = taskService;
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));
        buildUI();
    }

    private void buildUI() {
        // ── Page header ───────────────────────────────────────────────
        JPanel heading = new JPanel(new BorderLayout());
        heading.setOpaque(false);
        heading.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD_LG, 0));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        JLabel title = new JLabel("Dashboard");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Your productivity at a glance");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_MUTED);

        titleStack.add(title);
        titleStack.add(Box.createVerticalStrut(3));
        titleStack.add(subtitle);
        heading.add(titleStack, BorderLayout.WEST);
        add(heading, BorderLayout.NORTH);

        // ── Scrollable content ────────────────────────────────────────
        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        // ── Stat cards row ────────────────────────────────────────────
        lblTotal = valueLbl("0"); lblCompleted = valueLbl("0");
        lblPending = valueLbl("0"); lblOverdue = valueLbl("0"); lblScore = valueLbl("0%");

        JPanel cards = new JPanel(new GridLayout(1, 5, Theme.PAD_SM + 4, 0));
        cards.setOpaque(false);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
        cards.setAlignmentX(Component.LEFT_ALIGNMENT);

        cards.add(statCard("Total Tasks",  lblTotal,     Theme.ACCENT_LIGHT,  Theme.ACCENT_DIM,   "📋", new Color(79,140,255)));
        cards.add(statCard("Completed",    lblCompleted, Theme.SUCCESS_FG,    Theme.SUCCESS_DIM,  "✓",  new Color(32,148,52)));
        cards.add(statCard("Pending",      lblPending,   Theme.WARNING_FG,    Theme.WARNING_DIM,  "⏳", new Color(205,138,0)));
        cards.add(statCard("Overdue",      lblOverdue,   Theme.DANGER_FG,     Theme.DANGER_DIM,   "⚠",  new Color(215,50,50)));
        cards.add(statCard("Productivity", lblScore,     Theme.PURPLE_FG,     Theme.PURPLE_DIM,   "⚡", new Color(118,80,200)));

        center.add(cards);
        center.add(Theme.vgap(Theme.PAD));

        // ── Completion progress card ───────────────────────────────────
        JPanel progCard = buildProgressCard();
        progCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        progCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 92));
        center.add(progCard);
        center.add(Theme.vgap(Theme.PAD));

        // ── Bottom row: chart + insights ──────────────────────────────
        JPanel bottom = new JPanel(new GridLayout(1, 2, Theme.PAD, 0));
        bottom.setOpaque(false);
        bottom.setAlignmentX(Component.LEFT_ALIGNMENT);

        bottom.add(buildChartCard());
        bottom.add(buildInsightsCard());
        center.add(bottom);

        JScrollPane scroll = new JScrollPane(center);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    private JPanel buildProgressCard() {
        JPanel outer = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Shadow
                g2.setColor(new Color(0,0,0, Theme.isDark() ? 50 : 15));
                g2.fill(new RoundRectangle2D.Float(2,3,getWidth()-4,getHeight()-2,Theme.RADIUS_LG,Theme.RADIUS_LG));
                // Body
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-3,Theme.RADIUS_LG,Theme.RADIUS_LG));
                // Thin accent stripe on left
                g2.setPaint(new GradientPaint(0,0,Theme.ACCENT,0,getHeight(),Theme.PURPLE));
                g2.fill(new RoundRectangle2D.Float(0,0,3,getHeight()-3,3,3));
                // Border
                g2.setColor(Theme.alpha(Theme.BORDER, 100));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        outer.setOpaque(false);
        outer.setLayout(new BorderLayout(0, 10));
        outer.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD + 8, Theme.PAD, Theme.PAD));

        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        JLabel label = new JLabel("Overall Completion");
        label.setFont(Theme.FONT_H2); label.setForeground(Theme.TEXT_PRIMARY);
        pctLabel = new JLabel("0%");
        pctLabel.setFont(Theme.FONT_H2); pctLabel.setForeground(Theme.ACCENT_LIGHT);
        header.add(label, BorderLayout.WEST);
        header.add(pctLabel, BorderLayout.EAST);

        completionBar = new AnimatedProgressBar();
        outer.add(header, BorderLayout.NORTH);
        outer.add(completionBar, BorderLayout.CENTER);
        return outer;
    }

    private JPanel buildChartCard() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0,0,0, Theme.isDark() ? 50 : 15));
                g2.fill(new RoundRectangle2D.Float(2,3,getWidth()-4,getHeight()-2,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-3,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(Theme.alpha(Theme.BORDER, 100));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel ct = new JLabel("Category Distribution");
        ct.setFont(Theme.FONT_H2); ct.setForeground(Theme.TEXT_PRIMARY);
        JLabel sub = new JLabel("by task count");
        sub.setFont(Theme.FONT_SMALL); sub.setForeground(Theme.TEXT_MUTED);
        cardHeader.add(ct, BorderLayout.WEST);
        cardHeader.add(sub, BorderLayout.EAST);

        donutChart = new DonutChart();
        card.add(cardHeader, BorderLayout.NORTH);
        card.add(donutChart, BorderLayout.CENTER);
        return card;
    }

    private JPanel buildInsightsCard() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0,0,0, Theme.isDark() ? 50 : 15));
                g2.fill(new RoundRectangle2D.Float(2,3,getWidth()-4,getHeight()-2,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-3,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(Theme.alpha(Theme.BORDER, 100));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BorderLayout(0, 12));
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel st = new JLabel("Smart Insights");
        st.setFont(Theme.FONT_H2); st.setForeground(Theme.TEXT_PRIMARY);
        JLabel sub = new JLabel("AI-powered tips");
        sub.setFont(Theme.FONT_SMALL); sub.setForeground(Theme.TEXT_MUTED);
        cardHeader.add(st, BorderLayout.WEST);
        cardHeader.add(sub, BorderLayout.EAST);

        suggestionsPanel = new JPanel();
        suggestionsPanel.setLayout(new BoxLayout(suggestionsPanel, BoxLayout.Y_AXIS));
        suggestionsPanel.setOpaque(false);
        JScrollPane ss = new JScrollPane(suggestionsPanel);
        ss.setBorder(BorderFactory.createEmptyBorder());
        ss.setOpaque(false); ss.getViewport().setOpaque(false);
        ss.getVerticalScrollBar().setUnitIncrement(12);

        card.add(cardHeader, BorderLayout.NORTH);
        card.add(ss, BorderLayout.CENTER);
        return card;
    }

    // ── Data refresh ──────────────────────────────────────────────────
    public void refresh() {
        try {
            List<Task> tasks = taskService.getAllTasks();
            int total     = (int) analytics.getTotalCount(tasks);
            int completed = (int) analytics.getCompletedCount(tasks);
            int pending   = (int) analytics.getPendingCount(tasks);
            int overdue   = (int) analytics.getOverdueCount(tasks);
            int score     = analytics.getProductivityScore(tasks);
            int pct       = (int) analytics.getCompletionPercentage(tasks);

            // Animate counters
            animTargets = new int[]{ total, completed, pending, overdue, score };
            startCounterAnimation(pct, overdue, score);

            // ── 3. Overdue Task Alert (once per session) ──────────────
            if (!overdueAlertShown && overdue > 0) {
                overdueAlertShown = true;
                final List<Task> snapshot = tasks;
                SwingUtilities.invokeLater(() -> ReminderService.checkAndShowOverdueAlert(snapshot));
            }

            pctLabel.setText(pct + "%");
            completionBar.setTarget(pct);

            lblOverdue.setForeground(overdue > 0 ? Theme.DANGER_FG : Theme.SUCCESS_FG);
            lblScore.setForeground(score >= 70 ? Theme.SUCCESS_FG : score >= 40 ? Theme.WARNING_FG : Theme.DANGER_FG);

            donutChart.setData(analytics.getCategoryDistribution(tasks));

            suggestionsPanel.removeAll();
            List<SuggestionService.Suggestion> suggestions = suggSvc.getDetailedSuggestions(tasks);
            if (suggestions.isEmpty()) {
                JLabel empty = new JLabel("No insights yet — add some tasks!");
                empty.setFont(Theme.FONT_BODY);
                empty.setForeground(Theme.TEXT_MUTED);
                empty.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, 0, 0, 0));
                suggestionsPanel.add(empty);
            } else {
                for (SuggestionService.Suggestion s : suggestions) {
                    suggestionsPanel.add(buildSuggCard(s));
                    suggestionsPanel.add(Theme.vgap(6));
                }
            }
            suggestionsPanel.revalidate();
            suggestionsPanel.repaint();
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void startCounterAnimation(int finalPct, int overdue, int score) {
        if (animTimer != null && animTimer.isRunning()) animTimer.stop();
        int steps = 20;
        int[] step = {0};
        int[] prevVals = Arrays.copyOf(animCurrent, 5);

        animTimer = new javax.swing.Timer(16, e -> {
            step[0]++;
            float t = (float) step[0] / steps;
            t = t < 1 ? 1f - (1f-t)*(1f-t) : 1f; // ease-out
            for (int i = 0; i < 5; i++) {
                animCurrent[i] = (int)(prevVals[i] + (animTargets[i] - prevVals[i]) * t);
            }
            lblTotal    .setText(String.valueOf(animCurrent[0]));
            lblCompleted.setText(String.valueOf(animCurrent[1]));
            lblPending  .setText(String.valueOf(animCurrent[2]));
            lblOverdue  .setText(String.valueOf(animCurrent[3]));
            lblScore    .setText(animCurrent[4] + "%");
            if (step[0] >= steps) ((javax.swing.Timer)e.getSource()).stop();
        });
        animTimer.start();
    }

    // ── Suggestion card ───────────────────────────────────────────────
    private JPanel buildSuggCard(SuggestionService.Suggestion s) {
        Color accent, bg;
        switch (s.severity) {
            case CRITICAL: accent = Theme.DANGER_FG;  bg = Theme.DANGER_DIM;  break;
            case WARNING:  accent = Theme.WARNING_FG; bg = Theme.WARNING_DIM; break;
            case SUCCESS:  accent = Theme.SUCCESS_FG; bg = Theme.SUCCESS_DIM; break;
            default:       accent = Theme.ACCENT_LIGHT; bg = Theme.ACCENT_DIM; break;
        }
        final Color fa = accent, fb = bg;
        JPanel card = new JPanel(new BorderLayout(12, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(fb);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),Theme.RADIUS,Theme.RADIUS));
                // Left accent bar
                g2.setColor(fa);
                g2.fill(new RoundRectangle2D.Float(0,0,3,getHeight(),3,3));
                // Subtle right-side border
                g2.setColor(Theme.alpha(fa, 30));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-1,getHeight()-1,Theme.RADIUS,Theme.RADIUS));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, 76));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.setBorder(BorderFactory.createEmptyBorder(10, 14, 10, 12));

        JLabel iconLbl = new JLabel(s.icon);
        iconLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 20));
        iconLbl.setVerticalAlignment(SwingConstants.CENTER);

        JPanel text = new JPanel();
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        text.setOpaque(false);

        JLabel tl = new JLabel(s.title);
        tl.setFont(new Font("Segoe UI", Font.BOLD, 13)); tl.setForeground(accent); tl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel dl = new JLabel("<html><body style='width:260px'>" + s.detail + "</body></html>");
        dl.setFont(new Font("Segoe UI", Font.PLAIN, 12)); dl.setForeground(Theme.TEXT_SECONDARY);
        dl.setAlignmentX(Component.LEFT_ALIGNMENT);

        text.add(tl); text.add(Box.createVerticalStrut(3)); text.add(dl);
        card.add(iconLbl, BorderLayout.WEST);
        card.add(text,    BorderLayout.CENTER);
        return card;
    }

    // ── Premium stat card ─────────────────────────────────────────────
    private JPanel statCard(String label, JLabel valueLbl, Color fg, Color dimBg, String icon, Color gradColor) {
        JPanel card = new JPanel() {
            private boolean hovered = false;
            {
                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { hovered = true; repaint(); }
                    public void mouseExited(MouseEvent e)  { hovered = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Shadow (deeper on hover)
                g2.setColor(new Color(0,0,0, hovered ? 70 : 45));
                g2.fill(new RoundRectangle2D.Float(2, hovered?4:3, getWidth()-4, getHeight()-2, Theme.RADIUS_LG, Theme.RADIUS_LG));

                // Card background
                g2.setColor(hovered ? Theme.BG_CARD2 : Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth()-2, getHeight()-3, Theme.RADIUS_LG, Theme.RADIUS_LG));

                // Accent background tint
                g2.setColor(dimBg);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth()-2, getHeight()-3, Theme.RADIUS_LG, Theme.RADIUS_LG));

                // Gradient icon background circle (top-right)
                int cr = 48;
                g2.setPaint(new RadialGradientPaint(
                    new Point(getWidth()-20, -8), cr,
                    new float[]{0f, 1f},
                    new Color[]{ Theme.alpha(gradColor, hovered ? 80 : 55), Theme.alpha(gradColor, 0)}));
                g2.fillOval(getWidth()-20-cr, -8-cr, cr*2, cr*2);

                // Bottom accent line (gradient)
                g2.setPaint(new GradientPaint(0, getHeight()-3, gradColor,
                    getWidth()-2, getHeight()-3, Theme.alpha(gradColor, 0)));
                g2.fill(new RoundRectangle2D.Float(0, getHeight()-6, getWidth()-2, 4, 3, 3));

                // Border
                g2.setColor(hovered ? Theme.alpha(gradColor, 80) : Theme.alpha(Theme.BORDER, 120));
                g2.setStroke(new BasicStroke(hovered ? 1f : 0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));

                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BorderLayout(0, 4));
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, Theme.PAD, Theme.PAD + 2, Theme.PAD));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));

        // Left: value + label
        JPanel left = new JPanel();
        left.setLayout(new BoxLayout(left, BoxLayout.Y_AXIS));
        left.setOpaque(false);

        valueLbl.setFont(new Font("Segoe UI", Font.BOLD, 30));
        valueLbl.setForeground(fg);
        valueLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lbl.setForeground(Theme.TEXT_MUTED);
        lbl.setBorder(BorderFactory.createEmptyBorder(3, 0, 0, 0));
        lbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        left.add(valueLbl);
        left.add(lbl);

        // Right: icon circle
        JPanel iconBadge = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(gradColor, 35));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(Theme.alpha(gradColor, 90));
                g2.setStroke(new BasicStroke(1.2f));
                g2.drawOval(1, 1, getWidth()-2, getHeight()-2);
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
                g2.setColor(fg);
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(icon,
                    (getWidth() - fm.stringWidth(icon)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(38, 38); }
        };
        iconBadge.setOpaque(false);

        JPanel rightWrapper = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        rightWrapper.setOpaque(false);
        rightWrapper.add(iconBadge);

        card.add(left, BorderLayout.WEST);
        card.add(rightWrapper, BorderLayout.EAST);
        return card;
    }

    private JLabel valueLbl(String v) {
        JLabel l = new JLabel(v);
        l.setFont(new Font("Segoe UI", Font.BOLD, 30));
        l.setForeground(Theme.TEXT_PRIMARY);
        return l;
    }

    // ── Animated progress bar ─────────────────────────────────────────
    static class AnimatedProgressBar extends JPanel {
        private int current = 0, target = 0;
        private javax.swing.Timer anim;

        AnimatedProgressBar() {
            setOpaque(false);
            setPreferredSize(new Dimension(0, 10));
        }

        void setTarget(int t) {
            this.target = t;
            if (anim != null && anim.isRunning()) anim.stop();
            int start = current;
            int[] step = {0};
            anim = new javax.swing.Timer(12, e -> {
                step[0]++;
                float prog = Math.min(1f, step[0] / 25f);
                prog = 1f - (1f - prog) * (1f - prog); // ease-out
                current = (int)(start + (target - start) * prog);
                repaint();
                if (step[0] >= 25) ((javax.swing.Timer)e.getSource()).stop();
            });
            anim.start();
        }

        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int h = getHeight(), w = getWidth();
            // Track
            g2.setColor(Theme.BG_INPUT);
            g2.fill(new RoundRectangle2D.Float(0, 0, w, h, h, h));
            // Fill with gradient
            int fw = (int)(w * current / 100.0);
            if (fw > 0) {
                g2.setPaint(new GradientPaint(0, 0, Theme.ACCENT, fw, 0, Theme.SUCCESS_FG));
                g2.fill(new RoundRectangle2D.Float(0, 0, fw, h, h, h));
                // Shimmer highlight
                g2.setColor(new Color(255,255,255,40));
                g2.fill(new RoundRectangle2D.Float(0, 0, fw, h/2f, h/2f, h/2f));
            }
            g2.dispose();
        }
    }

    // ── Donut chart ───────────────────────────────────────────────────
    public static class DonutChart extends JPanel {
        private Map<String,Long> data = new LinkedHashMap<>();
        private int hoverSlice = -1;
        static final Color[] PALETTE = {
            new Color(79,140,255), new Color(72,210,100), new Color(255,196,52),
            new Color(180,150,255), new Color(255,100,88), new Color(72,218,202),
            new Color(255,150,50)
        };

        DonutChart() {
            setOpaque(false); setPreferredSize(new Dimension(0, 240));
            addMouseMotionListener(new MouseMotionAdapter() {
                public void mouseMoved(MouseEvent e) {
                    int prev = hoverSlice; hoverSlice = sliceAt(e.getX(), e.getY());
                    if (hoverSlice != prev) repaint();
                }
            });
            addMouseListener(new MouseAdapter() {
                public void mouseExited(MouseEvent e) { hoverSlice = -1; repaint(); }
            });
        }

        void setData(Map<String,Long> d) { this.data = d; repaint(); }

        private int sliceAt(int mx, int my) {
            if (data.isEmpty()) return -1;
            long total = data.values().stream().mapToLong(Long::longValue).sum(); if (total==0) return -1;
            int cx = getWidth()/2, cy = getHeight()/2 - 14;
            int r = Math.min(getWidth(), getHeight()-32) * 2 / 5;
            double dist = Math.sqrt((mx-cx)*(double)(mx-cx)+(my-cy)*(double)(my-cy));
            if (dist < r*0.44 || dist > r) return -1;
            double ang = Math.toDegrees(Math.atan2(my-cy, mx-cx)) + 90; if (ang < 0) ang += 360;
            double sa = 0; int ci = 0;
            for (Map.Entry<String,Long> e : data.entrySet()) {
                double sw = 360.0 * e.getValue() / total;
                if (ang >= sa && ang < sa + sw) return ci;
                sa += sw; ci++;
            }
            return -1;
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.isEmpty()) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setFont(Theme.FONT_BODY); g2.setColor(Theme.TEXT_MUTED);
                String m = "No data yet";
                g2.drawString(m, getWidth()/2 - g2.getFontMetrics().stringWidth(m)/2, getHeight()/2);
                g2.dispose(); return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            long total = data.values().stream().mapToLong(Long::longValue).sum(); if (total == 0) { g2.dispose(); return; }
            int cx = getWidth()/2, cy = getHeight()/2 - 14;
            int r = Math.min(getWidth(), getHeight()-32) * 2 / 5, ri = (int)(r * 0.54);
            double angle = -90; int ci = 0;

            for (Map.Entry<String,Long> e : data.entrySet()) {
                double sweep = 360.0 * e.getValue() / total;
                boolean hov = (ci == hoverSlice);
                int ox = 0, oy = 0;
                if (hov) { double m = Math.toRadians(angle+sweep/2); ox=(int)(6*Math.cos(m)); oy=(int)(6*Math.sin(m)); }
                Color col = PALETTE[ci % PALETTE.length];
                if (hov) { g2.setColor(new Color(0,0,0,35)); g2.fill(new Arc2D.Double(cx-r+ox+1,cy-r+oy+2,r*2,r*2,angle,sweep,Arc2D.PIE)); }
                g2.setColor(hov ? mix(col, Color.WHITE, 0.2f) : col);
                g2.fill(new Arc2D.Double(cx-r+ox, cy-r+oy, r*2, r*2, angle, sweep, Arc2D.PIE));
                g2.setColor(Theme.BG_CARD); g2.setStroke(new BasicStroke(2f));
                g2.draw(new Arc2D.Double(cx-r+ox, cy-r+oy, r*2, r*2, angle, sweep, Arc2D.OPEN));
                if (sweep > 22) {
                    double mid = Math.toRadians(angle + sweep/2);
                    int lx = (int)(cx + r*0.7*Math.cos(mid))+ox, ly = (int)(cy + r*0.7*Math.sin(mid))+oy;
                    g2.setColor(Color.WHITE); g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
                    String pct = Math.round(100.0*e.getValue()/total) + "%";
                   // g2.drawString(pct, lx - g2.getFontMetrics().stringWidth(pct)/2, ly+4);
                }
                angle += sweep; ci++;
            }
            // Donut hole with subtle gradient
            g2.setPaint(new RadialGradientPaint(new Point(cx,cy), ri,
                new float[]{0f,1f}, new Color[]{Theme.BG_CARD2, Theme.BG_CARD}));
            g2.fillOval(cx-ri, cy-ri, ri*2, ri*2);
            // Center text
            g2.setColor(Theme.TEXT_PRIMARY); g2.setFont(new Font("Segoe UI", Font.BOLD, 22));
            String tot = String.valueOf(total);
            g2.drawString(tot, cx - g2.getFontMetrics().stringWidth(tot)/2, cy+8);
            g2.setColor(Theme.TEXT_MUTED); g2.setFont(Theme.FONT_SMALL);
            g2.drawString("tasks", cx - g2.getFontMetrics().stringWidth("tasks")/2, cy+22);
            // Hover tooltip
            if (hoverSlice >= 0) {
                int idx = 0;
                for (Map.Entry<String,Long> e : data.entrySet()) {
                    if (idx == hoverSlice) {
                        String tip = e.getKey() + ": " + e.getValue() + " task" + (e.getValue()==1?"":"s");
                        g2.setFont(Theme.FONT_BODY); int tw = g2.getFontMetrics().stringWidth(tip) + 20;
                        g2.setColor(new Color(14,15,26,220));
                        g2.fill(new RoundRectangle2D.Float(cx-tw/2f, cy+r+10, tw, 26, 8, 8));
                        g2.setColor(Theme.TEXT_PRIMARY);
                        g2.drawString(tip, cx - g2.getFontMetrics().stringWidth(tip)/2, cy+r+27);
                        break;
                    }
                    idx++;
                }
            }
            // Legend row
            int lx = 6, ly = getHeight() - 8; g2.setFont(Theme.FONT_SMALL); ci = 0;
            for (Map.Entry<String,Long> e : data.entrySet()) {
                g2.setColor(PALETTE[ci % PALETTE.length]);
                g2.fillRoundRect(lx, ly-8, 10, 10, 4, 4);
                g2.setColor(Theme.TEXT_MUTED);
                String key = e.getKey(); g2.drawString(key, lx+14, ly);
                lx += g2.getFontMetrics().stringWidth(key) + 28;
                if (lx > getWidth() - 60) { lx = 6; ly -= 15; }
                ci++;
            }
            g2.dispose();
        }

        private static Color mix(Color a, Color b, float t) {
            return new Color(
                Math.min(255,(int)(a.getRed()*(1-t)+b.getRed()*t)),
                Math.min(255,(int)(a.getGreen()*(1-t)+b.getGreen()*t)),
                Math.min(255,(int)(a.getBlue()*(1-t)+b.getBlue()*t)));
        }
    }
}