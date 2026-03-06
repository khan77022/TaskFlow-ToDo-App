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
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GradientPaint;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Toolkit;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;


import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

import model.Priority;
import model.Status;
import model.Task;
import service.TaskService;
public class FocusPanel extends JPanel {

    private final TaskService taskService;
    private final Runnable    onChanged;

    private JPanel  taskListPanel;
    private JLabel  timerStatus;
    private JButton timerBtn;
    private JLabel  focusCountLabel;
    private ClockCanvas clockCanvas;

    // Pomodoro state
    private javax.swing.Timer pomodoroTimer;
    private int     secondsLeft   = 25 * 60;
    private boolean running       = false;
    private int     sessionsToday = 0;
    private boolean isBreak       = false;

    public FocusPanel(TaskService taskService, Runnable onChanged) {
        this.taskService = taskService;
        this.onChanged   = onChanged;
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setBorder(new EmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));
        buildUI();
        initTimer();
    }

    private void buildUI() {
        // ── Header ────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD_LG, 0));

        JPanel titleStack = new JPanel(); titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);
        JLabel title = new JLabel("Focus Mode");
        title.setFont(Theme.FONT_TITLE); title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Deep work. No distractions.");
        subtitle.setFont(Theme.FONT_BODY); subtitle.setForeground(Theme.TEXT_MUTED);
        titleStack.add(title); titleStack.add(Box.createVerticalStrut(3)); titleStack.add(subtitle);
        header.add(titleStack, BorderLayout.WEST);
        add(header, BorderLayout.NORTH);

        // ── Two-column layout ─────────────────────────────────────────
        JPanel content = new JPanel(new GridLayout(1, 2, Theme.PAD_LG, 0));
        content.setOpaque(false);
        content.add(buildTimerPanel());
        content.add(buildTasksPanel());
        add(content, BorderLayout.CENTER);
    }

    // ── Timer Panel ───────────────────────────────────────────────────
    private JPanel buildTimerPanel() {
        JPanel outer = new JPanel(new BorderLayout(0, Theme.PAD));
        outer.setOpaque(false);

        // ── Timer card ────────────────────────────────────────────────
        JPanel timerCard = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                g2.setColor(new Color(0,0,0, Theme.isDark() ? 60 : 18));
                g2.fill(new RoundRectangle2D.Float(3,4,getWidth()-6,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                // Gradient body (calming deep blue/indigo)
                if (Theme.isDark()) {
                    g2.setPaint(new GradientPaint(0,0,new Color(16,18,32),0,getHeight(),new Color(22,16,36)));
                } else {
                    g2.setPaint(new GradientPaint(0,0,new Color(248,249,255),0,getHeight(),new Color(242,244,255)));
                }
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                // Subtle shimmer at top
                g2.setColor(new Color(255,255,255, Theme.isDark() ? 8 : 50));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,48,Theme.RADIUS_LG,Theme.RADIUS_LG));
                // Border
                g2.setColor(Theme.alpha(Theme.ACCENT, 40));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-5,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        timerCard.setOpaque(false);
        timerCard.setLayout(new BoxLayout(timerCard, BoxLayout.Y_AXIS));
        timerCard.setBorder(new EmptyBorder(Theme.PAD_XL, Theme.PAD_LG, Theme.PAD_XL, Theme.PAD_LG));

        // Clock canvas
        clockCanvas = new ClockCanvas();
        clockCanvas.setAlignmentX(Component.CENTER_ALIGNMENT);

        // Status label
        timerStatus = new JLabel("Ready to focus");
        timerStatus.setFont(Theme.FONT_BODY); timerStatus.setForeground(Theme.TEXT_MUTED);
        timerStatus.setHorizontalAlignment(SwingConstants.CENTER);
        timerStatus.setAlignmentX(Component.CENTER_ALIGNMENT);
        timerStatus.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, 0, 0, 0));

        // Session dots
        focusCountLabel = new JLabel("Sessions today: 0");
        focusCountLabel.setFont(Theme.FONT_SMALL); focusCountLabel.setForeground(Theme.TEXT_MUTED);
        focusCountLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        focusCountLabel.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        // Button row
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
        btnRow.setOpaque(false);
        btnRow.setAlignmentX(Component.CENTER_ALIGNMENT);
        btnRow.setBorder(BorderFactory.createEmptyBorder(Theme.PAD, 0, 0, 0));

        timerBtn = buildTimerButton("▶  Start", Theme.ACCENT, Theme.ACCENT_HOVER);
        timerBtn.addActionListener(e -> toggleTimer());

        JButton resetBtn = buildTimerButton("↺  Reset", Theme.BG_CARD2, Theme.BG_HOVER);
        resetBtn.setForeground(Theme.TEXT_SECONDARY);
        resetBtn.addActionListener(e -> resetTimer());

        JButton skipBtn = buildTimerButton("Skip Break", Theme.BG_CARD2, Theme.BG_HOVER);
        skipBtn.setForeground(Theme.TEXT_MUTED);
        skipBtn.addActionListener(e -> skipBreak());

        btnRow.add(timerBtn); btnRow.add(resetBtn); btnRow.add(skipBtn);

        timerCard.add(clockCanvas); timerCard.add(timerStatus);
        timerCard.add(focusCountLabel); timerCard.add(btnRow);
        outer.add(timerCard, BorderLayout.CENTER);

        // ── Settings card ─────────────────────────────────────────────
        JPanel settingsCard = buildInfoCard();
        outer.add(settingsCard, BorderLayout.SOUTH);
        return outer;
    }

    private JButton buildTimerButton(String text, Color bg, Color hover) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                boolean h = getModel().isRollover(), p = getModel().isPressed();
                g2.setColor(p ? bg.darker() : h ? hover : bg);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),Theme.RADIUS,Theme.RADIUS));
                if (bg.equals(Theme.ACCENT) || bg.equals(Theme.ACCENT_HOVER)) {
                    g2.setColor(new Color(255,255,255, h?12:20));
                    g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight()/2f,Theme.RADIUS,Theme.RADIUS));
                }
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        b.setForeground(bg.equals(Theme.ACCENT) || bg.equals(Theme.ACCENT_HOVER) ? Color.WHITE : Theme.TEXT_SECONDARY);
        b.setFont(Theme.FONT_BODY);
        b.setContentAreaFilled(false); b.setOpaque(false);
        b.setBorderPainted(false); b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(110, 36));
        return b;
    }

    private JPanel buildInfoCard() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0,0,0,40));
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
        card.setLayout(new FlowLayout(FlowLayout.CENTER, Theme.PAD_LG, Theme.PAD_SM));
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_SM, 0, Theme.PAD_SM, 0));

        String[][] infos = {
            {"🎯", "25 min", "Focus"},
            {"☕", "5 min",  "Short break"},
            {"🌿", "15 min", "Long break"},
        };
        for (String[] info : infos) {
            JPanel chip = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
            chip.setOpaque(false);
            JLabel icon = new JLabel(info[0]); icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 14));
            JPanel vals = new JPanel(); vals.setLayout(new BoxLayout(vals, BoxLayout.Y_AXIS)); vals.setOpaque(false);
            JLabel dur = new JLabel(info[1]); dur.setFont(Theme.FONT_H3); dur.setForeground(Theme.TEXT_PRIMARY);
            JLabel lab = new JLabel(info[2]); lab.setFont(Theme.FONT_SMALL); lab.setForeground(Theme.TEXT_MUTED);
            vals.add(dur); vals.add(lab);
            chip.add(icon); chip.add(vals);
            card.add(chip);
        }
        return card;
    }

    // ── Tasks Panel ───────────────────────────────────────────────────
    private JPanel buildTasksPanel() {
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0,0,0, Theme.isDark()?50:15));
                g2.fill(new RoundRectangle2D.Float(3,4,getWidth()-6,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(Theme.alpha(Theme.BORDER,100));
                g2.setStroke(new BasicStroke(0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-5,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setLayout(new BorderLayout(0, Theme.PAD));
        card.setBorder(new EmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));

        JPanel cardHeader = new JPanel(new BorderLayout());
        cardHeader.setOpaque(false);
        JLabel t = new JLabel("Pending Tasks");
        t.setFont(Theme.FONT_H2); t.setForeground(Theme.TEXT_PRIMARY);
        JLabel sub = new JLabel("Focus on what matters");
        sub.setFont(Theme.FONT_SMALL); sub.setForeground(Theme.TEXT_MUTED);
        JPanel stack = new JPanel(); stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS)); stack.setOpaque(false);
        stack.add(t); stack.add(sub);
        cardHeader.add(stack, BorderLayout.WEST);

        taskListPanel = new JPanel();
        taskListPanel.setLayout(new BoxLayout(taskListPanel, BoxLayout.Y_AXIS));
        taskListPanel.setOpaque(false);

        JScrollPane scroll = new JScrollPane(taskListPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(12);

        card.add(cardHeader, BorderLayout.NORTH);
        card.add(scroll,     BorderLayout.CENTER);
        return card;
    }

    // ── Timer Logic ───────────────────────────────────────────────────
    private void initTimer() {
        pomodoroTimer = new javax.swing.Timer(1000, e -> {
            secondsLeft--;
            if (clockCanvas != null) clockCanvas.repaint();
            if (secondsLeft <= 0) {
                running = false; timerBtn.setText("▶  Start");
                if (!isBreak) { sessionsToday++; focusCountLabel.setText("Sessions today: " + sessionsToday); }
                pomodoroTimer.stop();
                isBreak = !isBreak;
                secondsLeft = isBreak ? 5 * 60 : 25 * 60;
                timerStatus.setText(isBreak ? "Great work! Take a break ☕" : "Break over — let's focus! 🎯");
                Toolkit.getDefaultToolkit().beep();
            }
        });
    }

    private void toggleTimer() {
        running = !running;
        if (running) {
            pomodoroTimer.start();
            timerBtn.setText("⏸  Pause");
            timerStatus.setText(isBreak ? "Taking a break..." : "Stay focused...");
        } else {
            pomodoroTimer.stop();
            timerBtn.setText("▶  Resume");
            timerStatus.setText("Paused");
        }
    }

    private void resetTimer() {
        pomodoroTimer.stop(); running = false;
        isBreak = false; secondsLeft = 25 * 60;
        timerBtn.setText("▶  Start");
        timerStatus.setText("Ready to focus");
        if (clockCanvas != null) clockCanvas.repaint();
    }

    private void skipBreak() {
        if (!isBreak) return;
        pomodoroTimer.stop(); running = false;
        isBreak = false; secondsLeft = 25 * 60;
        timerBtn.setText("▶  Start");
        timerStatus.setText("Ready to focus");
        if (clockCanvas != null) clockCanvas.repaint();
    }

    public void refresh() {
        taskListPanel.removeAll();
        try {
            List<Task> pending = taskService.getAllTasks().stream()
                .filter(t -> t.getStatus() == Status.PENDING)
                .limit(12)
                .collect(Collectors.toList());

            if (pending.isEmpty()) {
                JLabel empty = new JLabel("✓  All tasks completed!");
                empty.setFont(Theme.FONT_BODY); empty.setForeground(Theme.SUCCESS_FG);
                empty.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, 0, 0, 0));
                taskListPanel.add(empty);
            } else {
                for (Task t : pending) {
                    taskListPanel.add(buildTaskRow(t));
                    taskListPanel.add(Box.createVerticalStrut(4));
                }
            }
        } catch (SQLException e) { e.printStackTrace(); }
        taskListPanel.revalidate(); taskListPanel.repaint();
    }

    private JPanel buildTaskRow(Task t) {
        boolean[] hov = {false};
        JPanel row = new JPanel(new BorderLayout(Theme.PAD_SM, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hov[0] ? Theme.BG_HOVER : Theme.BG_CARD2);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),Theme.RADIUS,Theme.RADIUS));
                // Priority left bar
                Color priColor = t.getPriority() == Priority.HIGH ? Theme.DANGER_FG
                    : t.getPriority() == Priority.MEDIUM ? Theme.WARNING_FG : Theme.ACCENT_LIGHT;
                g2.setColor(priColor);
                g2.fill(new RoundRectangle2D.Float(0,4,3,getHeight()-8,3,3));
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_SM+2, Theme.PAD_SM+4, Theme.PAD_SM+2, Theme.PAD_SM));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 52));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        row.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { hov[0]=true; row.repaint(); }
            public void mouseExited(MouseEvent e)  { hov[0]=false; row.repaint(); }
        });

        JPanel info = new JPanel(); info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS)); info.setOpaque(false);
        JLabel name = new JLabel(t.getTitle()); name.setFont(Theme.FONT_BODY); name.setForeground(Theme.TEXT_PRIMARY);
        JLabel due = new JLabel(t.getDueDate() != null
            ? "Due " + t.getDueDate().toLocalDate().toString() : "No due date");
        due.setFont(Theme.FONT_SMALL); due.setForeground(Theme.TEXT_MUTED);
        info.add(name); info.add(due);

        // Complete button
        JButton doneBtn = new JButton("✓") {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(getModel().isRollover() ? Theme.SUCCESS_DIM : Theme.alpha(Theme.SUCCESS, 18));
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),6,6));
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        doneBtn.setForeground(Theme.SUCCESS_FG); doneBtn.setFont(new Font("Segoe UI", Font.BOLD, 13));
        doneBtn.setContentAreaFilled(false); doneBtn.setOpaque(false);
        doneBtn.setBorderPainted(false); doneBtn.setFocusPainted(false);
        doneBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        doneBtn.setPreferredSize(new Dimension(30, 30));
        doneBtn.setToolTipText("Mark as done");
        doneBtn.addActionListener(e -> {
            try { taskService.completeTask(t.getId()); refresh(); onChanged.run(); }
            catch (SQLException ex) { ex.printStackTrace(); }
        });

        row.add(info,    BorderLayout.CENTER);
        row.add(doneBtn, BorderLayout.EAST);
        return row;
    }

    // ── Clock Canvas ──────────────────────────────────────────────────
    class ClockCanvas extends JPanel {
        ClockCanvas() { setOpaque(false); setPreferredSize(new Dimension(200, 200)); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

            int sz = Math.min(getWidth(), getHeight()) - 24;
            int x = (getWidth()-sz)/2, y = (getHeight()-sz)/2;
            int cx = getWidth()/2, cy = getHeight()/2;
            float stroke = sz * 0.065f;

            // Outer glow ring
            if (running) {
                g2.setColor(Theme.alpha(isBreak ? Theme.SUCCESS : Theme.ACCENT, 20));
                g2.setStroke(new BasicStroke(stroke+6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawOval(x-3, y-3, sz+6, sz+6);
            }

            // Track ring
            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.alpha(Theme.BORDER, Theme.isDark() ? 200 : 150));
            g2.drawOval(x, y, sz, sz);

            // Progress arc
            int total = isBreak ? 5*60 : 25*60;
            double pct = (double) secondsLeft / total;
            int sweep = -(int)(360 * (1-pct)); // animate from full to empty feels natural
            Color arcColor = isBreak ? Theme.SUCCESS : Theme.ACCENT;
            // Arc glow
            g2.setStroke(new BasicStroke(stroke+2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.alpha(arcColor, 35));
            g2.drawArc(x, y, sz, sz, 90, sweep);
            // Main arc
            g2.setStroke(new BasicStroke(stroke, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setPaint(new GradientPaint(x,y, arcColor,
                x+sz, y+sz, isBreak ? Theme.TEAL : Theme.PURPLE));
            g2.drawArc(x, y, sz, sz, 90, sweep);

            // Center: time
            g2.setFont(new Font("Segoe UI", Font.BOLD, sz/4));
            g2.setColor(Theme.TEXT_PRIMARY);
            String timeStr = String.format("%02d:%02d", secondsLeft/60, secondsLeft%60);
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(timeStr, cx - fm.stringWidth(timeStr)/2, cy + fm.getAscent()/3);

            // Mode label
            g2.setFont(new Font("Segoe UI", Font.PLAIN, sz/10));
            g2.setColor(Theme.alpha(arcColor, 200));
            String mode = isBreak ? "BREAK" : "FOCUS";
            FontMetrics fm2 = g2.getFontMetrics();
            g2.drawString(mode, cx - fm2.stringWidth(mode)/2, cy + fm.getAscent()/3 + fm2.getHeight());

            g2.dispose();
        }
    }

}