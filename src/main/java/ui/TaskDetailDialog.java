package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.Point;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.JWindow;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;

import model.Attachment;
import model.Priority;
import model.Status;
import model.SubTask;
import model.Task;
import service.TaskService;

/**
 * Modal dialog showing a task's Notes and Attachments in two tabs.
 * Double-click any row in TaskPanel to open this.
 */
public class TaskDetailDialog extends JDialog {

    private final Task        task;
    private final TaskService service;
    private final Runnable    onChanged;

    private JTextArea notesArea;
    private JPanel    attachPanel;
    private JPanel    subtaskListPanel;
    private JLabel    charCountLbl;

    private static final DateTimeFormatter DTFMT =
        DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a");

    // Custom tab state
    private int selectedTab = 0;
    private JPanel tabBar;
    private JPanel contentStack;
    private CardLayout contentCards;

    public TaskDetailDialog(Window owner, Task task, TaskService service, Runnable onChanged) {
        super(owner, "Task Detail", ModalityType.APPLICATION_MODAL);
        this.task      = task;
        this.service   = service;
        this.onChanged = onChanged;
        setSize(660, 620);
        setLocationRelativeTo(owner);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        getRootPane().setOpaque(false);
        buildUI();
    }

    private void buildUI() {
        // ── Root panel with rounded corners + shadow ──────────────────
        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Drop shadow
                for (int i = 4; i >= 1; i--) {
                    g2.setColor(new Color(0, 0, 0, Theme.isDark() ? 18 * i : 8 * i));
                    g2.fill(new RoundRectangle2D.Float(i, i + 2, getWidth() - i * 2, getHeight() - i * 2, 20, 20));
                }
                // Card body
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth() - 4, getHeight() - 4, 20, 20));
                // Border
                g2.setColor(Theme.alpha(Theme.BORDER, 160));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 5, getHeight() - 5, 20, 20));
                g2.dispose();
            }
        };
        root.setOpaque(false);
        root.setBorder(new EmptyBorder(0, 0, 4, 4)); // shadow offset

        root.add(buildHeader(),  BorderLayout.NORTH);
        root.add(buildBody(),    BorderLayout.CENTER);
        root.add(buildFooter(),  BorderLayout.SOUTH);
        setContentPane(root);
    }

    // ── Header — gradient banner with task info ───────────────────────
    private JPanel buildHeader() {
        // Determine accent color based on state
        Color accent = taskAccentColor();

        JPanel header = new JPanel(new BorderLayout(14, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                // Gradient background
                g2.setPaint(new GradientPaint(
                    0, 0, Theme.alpha(accent, Theme.isDark() ? 55 : 30),
                    getWidth(), getHeight(), Theme.alpha(Theme.BG_CARD, 0)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() + 20, 20, 20));
                // Bottom separator
                g2.setColor(Theme.alpha(accent, 60));
                g2.fillRect(0, getHeight() - 1, getWidth(), 1);
                g2.dispose();
            }
        };
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(20, 24, 16, 20));

        // ── Left: priority badge + title stack ────────────────────────
        JPanel left = new JPanel(new BorderLayout(14, 0));
        left.setOpaque(false);

        // Priority circle
        JPanel prioBadge = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, accent, getWidth(), getHeight(),
                    Theme.alpha(accent, 180)));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 200));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(1, 1, getWidth() - 2, getHeight() - 2);
                // Emoji
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
                String em = prioEmoji(task.getPriority());
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(em,
                    (getWidth() - fm.stringWidth(em)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(44, 44); }
        };
        prioBadge.setOpaque(false);

        // Title + meta stack
        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        JLabel titleLbl = new JLabel(task.getTitle());
        titleLbl.setFont(new Font("Segoe UI", Font.BOLD, 18));
        titleLbl.setForeground(task.isOverdue() ? Theme.DANGER_FG : Theme.TEXT_PRIMARY);
        titleLbl.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Status pill
        JPanel statusRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 0));
        statusRow.setOpaque(false);
        statusRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        // Priority pill
        JLabel prioPill = pill(task.getPriority().name(), accent);
        statusRow.add(prioPill);

        // State pill
        if (task.isOverdue()) {
            statusRow.add(pill("OVERDUE", Theme.DANGER_FG));
        } else if (task.isDueToday()) {
            statusRow.add(pill("DUE TODAY", Theme.WARNING_FG));
        } else {
            statusRow.add(pill(task.getStatus().name(), Theme.SUCCESS_FG));
        }

        // Category pill
        if (task.getCategory() != null) {
            statusRow.add(pill(task.getCategory().getName(), task.getCategory().getColor()));
        }

        // Due date label
        if (task.getDueDate() != null) {
            JLabel dueLbl = new JLabel("  🗓  " + task.getDueDate().format(DTFMT));
            dueLbl.setFont(Theme.FONT_SMALL);
            dueLbl.setForeground(task.isOverdue() ? Theme.DANGER_FG : Theme.TEXT_MUTED);
            titleStack.add(titleLbl);
            titleStack.add(Box.createVerticalStrut(5));
            titleStack.add(statusRow);
            titleStack.add(Box.createVerticalStrut(4));
            titleStack.add(dueLbl);
        } else {
            titleStack.add(titleLbl);
            titleStack.add(Box.createVerticalStrut(5));
            titleStack.add(statusRow);
        }

        left.add(prioBadge,  BorderLayout.WEST);
        left.add(titleStack, BorderLayout.CENTER);

        // ── Right: close button ───────────────────────────────────────
        JPanel closeWrap = new JPanel(new BorderLayout());
        closeWrap.setOpaque(false);

        JPanel closeBtn = new JPanel() {
            private boolean hover = false;
            {
                setOpaque(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                setPreferredSize(new Dimension(30, 30));
                addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) { dispose(); }
                    public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (hover) {
                    g2.setColor(Theme.alpha(Theme.DANGER_FG, 25));
                    g2.fillOval(0, 0, getWidth(), getHeight());
                }
                g2.setColor(hover ? Theme.DANGER_FG : Theme.TEXT_MUTED);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                int m = 9;
                g2.drawLine(m, m, getWidth() - m, getHeight() - m);
                g2.drawLine(getWidth() - m, m, m, getHeight() - m);
                g2.dispose();
            }
        };
        closeWrap.add(closeBtn, BorderLayout.NORTH);

        header.add(left,      BorderLayout.CENTER);
        header.add(closeWrap, BorderLayout.EAST);
        return header;
    }

    // ── Body — custom tab bar + content ──────────────────────────────
    private JPanel buildBody() {
        JPanel body = new JPanel(new BorderLayout());
        body.setOpaque(false);

        // Custom tab bar
        tabBar = buildTabBar();
        body.add(tabBar, BorderLayout.NORTH);

        // Content area with CardLayout
        contentCards = new CardLayout();
        contentStack = new JPanel(contentCards);
        contentStack.setOpaque(false);

        contentStack.add(buildNotesPanel(),     "NOTES");
        contentStack.add(buildAttachPanel(),    "ATTACH");
        contentStack.add(buildSubtasksPanel(),  "SUBTASKS");

        body.add(contentStack, BorderLayout.CENTER);
        return body;
    }

    /** Open the dialog pre-selecting a specific tab: 0=Notes, 1=Attachments, 2=Subtasks */
    public void openOnTab(int tabIndex) {
        selectedTab = tabIndex;
        String[] keys = {"NOTES", "ATTACH", "SUBTASKS"};
        if (tabIndex >= 0 && tabIndex < keys.length)
            contentCards.show(contentStack, keys[tabIndex]);
        tabBar.repaint();
    }

    private JPanel buildTabBar() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0)) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.BG_CARD2);
                g.fillRect(0, 0, getWidth(), getHeight());
                g.setColor(Theme.BORDER);
                g.fillRect(0, getHeight() - 1, getWidth(), 1);
            }
        };
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(0, 44));

        String[] labels   = { "📝   Notes", "📎   Attachments", "✅   Subtasks" };
        String[] cardKeys = { "NOTES", "ATTACH", "SUBTASKS" };

        for (int i = 0; i < labels.length; i++) {
            final int idx  = i;
            final String key = cardKeys[i];
            JPanel tab = new JPanel() {
                private boolean hover = false;
                {
                    setOpaque(false);
                    setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                    addMouseListener(new MouseAdapter() {
                        public void mouseClicked(MouseEvent e) {
                            selectedTab = idx;
                            contentCards.show(contentStack, key);
                            tabBar.repaint();
                        }
                        public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                        public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                    });
                }
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    boolean sel = (selectedTab == idx);
                    if (sel) {
                        g2.setColor(Theme.BG_CARD);
                        g2.fillRect(0, 0, getWidth(), getHeight());
                        // Bottom accent bar
                        g2.setColor(Theme.ACCENT);
                        g2.fillRoundRect(8, getHeight() - 3, getWidth() - 16, 3, 3, 3);
                    } else if (hover) {
                        g2.setColor(Theme.alpha(Theme.BG_HOVER, 120));
                        g2.fillRect(0, 0, getWidth(), getHeight());
                    }
                    g2.dispose();
                }
                @Override public Dimension getPreferredSize() { return new Dimension(148, 44); }
            };
            tab.setLayout(new GridBagLayout());

            JLabel lbl = new JLabel(labels[i]);
            lbl.setFont(Theme.FONT_H3);
            lbl.setForeground(selectedTab == idx ? Theme.TEXT_PRIMARY : Theme.TEXT_MUTED);
            // Update label color on click by painting
            final JLabel finalLbl = lbl;
            tab.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) {
                    // Refresh all labels
                    for (Component c : tabBar.getComponents()) {
                        if (c instanceof JPanel) {
                            for (Component cc : ((JPanel) c).getComponents()) {
                                if (cc instanceof JLabel) ((JLabel) cc).setForeground(Theme.TEXT_MUTED);
                            }
                        }
                    }
                    finalLbl.setForeground(Theme.TEXT_PRIMARY);
                }
            });
            tab.add(lbl);
            bar.add(tab);
        }
        return bar;
    }

    // ── Notes panel ───────────────────────────────────────────────────
    private JPanel buildNotesPanel() {
        JPanel panel = new JPanel(new BorderLayout(0, 10));
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(16, 22, 8, 22));

        // Header row
        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setOpaque(false);
        JLabel title = new JLabel("Task Notes");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        charCountLbl = new JLabel("0 chars");
        charCountLbl.setFont(Theme.FONT_SMALL);
        charCountLbl.setForeground(Theme.TEXT_DISABLED);
        hdr.add(title,       BorderLayout.WEST);
        hdr.add(charCountLbl, BorderLayout.EAST);

        // Text area with styled border
        notesArea = new JTextArea() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        notesArea.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        notesArea.setForeground(Theme.TEXT_PRIMARY);
        notesArea.setBackground(new Color(0, 0, 0, 0));
        notesArea.setOpaque(false);
        notesArea.setCaretColor(Theme.ACCENT_LIGHT);
        notesArea.setLineWrap(true);
        notesArea.setWrapStyleWord(true);
        notesArea.setBorder(new EmptyBorder(12, 14, 12, 14));
        if (task.getNotes() != null) notesArea.setText(task.getNotes());

        // Char counter
        notesArea.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void update() {
                int n = notesArea.getText().length();
                charCountLbl.setText(n + " char" + (n == 1 ? "" : "s"));
            }
            public void insertUpdate(javax.swing.event.DocumentEvent e)  { update(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e)  { update(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { update(); }
        });
        if (task.getNotes() != null) charCountLbl.setText(task.getNotes().length() + " chars");

        // Scrollpane with styled border
        JScrollPane scroll = new JScrollPane(notesArea) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.setColor(Theme.BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, Theme.RADIUS, Theme.RADIUS));
                g2.dispose();
            }
        };
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getViewport().setBackground(new Color(0, 0, 0, 0));

        // Hint label when empty
        JLabel hint = new JLabel("Start typing your notes here…");
        hint.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        hint.setForeground(Theme.TEXT_DISABLED);
        hint.setBorder(new EmptyBorder(4, 0, 0, 0));

        panel.add(hdr,    BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        panel.add(hint,   BorderLayout.SOUTH);
        return panel;
    }

    // ── Attachments panel ─────────────────────────────────────────────
    private JPanel buildAttachPanel() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 10));
        wrapper.setOpaque(false);
        wrapper.setBorder(new EmptyBorder(16, 22, 8, 22));

        // Header row
        JPanel hdr = new JPanel(new BorderLayout());
        hdr.setOpaque(false);

        JLabel title = new JLabel("Attachments");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        JButton uploadBtn = buildUploadButton();
        hdr.add(title,     BorderLayout.WEST);
        hdr.add(uploadBtn, BorderLayout.EAST);

        // List
        attachPanel = new JPanel();
        attachPanel.setLayout(new BoxLayout(attachPanel, BoxLayout.Y_AXIS));
        attachPanel.setOpaque(false);
        buildAttachList();

        JScrollPane scroll = new JScrollPane(attachPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(12);

        wrapper.add(hdr,    BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        return wrapper;
    }

    private JButton buildUploadButton() {
        JButton b = new JButton("+  Attach File") {
            private boolean hover = false;
            {
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                Color base = hover ? Theme.ACCENT_HOVER : Theme.ACCENT;
                g2.setPaint(new GradientPaint(0, 0, base, getWidth(), getHeight(),
                    Theme.alpha(base, 200)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.setColor(new Color(255, 255, 255, 30));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight() / 2f, Theme.RADIUS, Theme.RADIUS));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(Color.WHITE);
        b.setFont(Theme.FONT_H3);
        b.setPreferredSize(new Dimension(130, 32));
        b.addActionListener(e -> attachFile());
        return b;
    }

    private void buildAttachList() {
        attachPanel.removeAll();
        List<Attachment> list = task.getAttachments();
        if (list.isEmpty()) {
            attachPanel.add(buildEmptyAttach());
        } else {
            JLabel countLbl = new JLabel(list.size() + " file" + (list.size() == 1 ? "" : "s") + " attached");
            countLbl.setFont(Theme.FONT_SMALL);
            countLbl.setForeground(Theme.TEXT_MUTED);
            countLbl.setBorder(new EmptyBorder(0, 0, 8, 0));
            countLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
            attachPanel.add(countLbl);
            for (Attachment a : list) {
                attachPanel.add(buildAttachRow(a));
                attachPanel.add(Box.createVerticalStrut(8));
            }
        }
        attachPanel.revalidate();
        attachPanel.repaint();
    }

    private JPanel buildEmptyAttach() {
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_CARD2);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS_LG, Theme.RADIUS_LG));
                g2.setColor(Theme.alpha(Theme.BORDER, 120));
                g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER,
                    1f, new float[]{6f, 4f}, 0f));
                g2.draw(new RoundRectangle2D.Float(1, 1, getWidth() - 2, getHeight() - 2, Theme.RADIUS_LG, Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        p.setOpaque(false);
        p.setMaximumSize(new Dimension(Integer.MAX_VALUE, 110));
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        p.setBorder(new EmptyBorder(20, 0, 20, 0));

        JLabel icon = new JLabel("📎");
        icon.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        icon.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel msg = new JLabel("No attachments yet");
        msg.setFont(Theme.FONT_BODY);
        msg.setForeground(Theme.TEXT_MUTED);
        msg.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel hint = new JLabel("Click \"Attach File\" to add one  ·  Max 50 MB");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.TEXT_DISABLED);
        hint.setAlignmentX(Component.CENTER_ALIGNMENT);

        p.add(icon);
        p.add(Box.createVerticalStrut(6));
        p.add(msg);
        p.add(Box.createVerticalStrut(3));
        p.add(hint);
        return p;
    }

    private JPanel buildAttachRow(Attachment a) {
        JPanel row = new JPanel(new BorderLayout(12, 0)) {
            private boolean hover = false;
            {
                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(hover ? Theme.BG_HOVER : Theme.BG_CARD2);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.setColor(Theme.alpha(Theme.BORDER, hover ? 180 : 80));
                g2.setStroke(new BasicStroke(0.8f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, Theme.RADIUS, Theme.RADIUS));
                g2.dispose();
            }
        };
        row.setOpaque(false);
        row.setBorder(new EmptyBorder(12, 14, 12, 14));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);

        // File type icon in colored circle
        JPanel iconCircle = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(Theme.ACCENT, 35));
                g2.fillOval(0, 0, getWidth(), getHeight());
                g2.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 16));
                String ic = a.getIcon();
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString(ic, (getWidth() - fm.stringWidth(ic)) / 2,
                    (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(34, 34); }
        };
        iconCircle.setOpaque(false);

        // File info
        JPanel info = new JPanel();
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        info.setOpaque(false);

        JLabel nameLbl = new JLabel(a.getFileName());
        nameLbl.setFont(Theme.FONT_H3);
        nameLbl.setForeground(Theme.TEXT_PRIMARY);

        String uploadedStr = a.getUploadedAt() != null ? a.getUploadedAt().format(DTFMT) : "";
        JLabel metaLbl = new JLabel(a.getFormattedSize() + "   ·   " + uploadedStr);
        metaLbl.setFont(Theme.FONT_SMALL);
        metaLbl.setForeground(Theme.TEXT_MUTED);

        info.add(nameLbl);
        info.add(Box.createVerticalStrut(2));
        info.add(metaLbl);

        // Action buttons
        JPanel btns = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        btns.setOpaque(false);
        btns.add(attachActionBtn("Open",   Theme.ACCENT,     () -> openAttachment(a)));
        btns.add(attachActionBtn("Remove", Theme.DANGER_FG,  () -> removeAttachment(a)));

        row.add(iconCircle, BorderLayout.WEST);
        row.add(info,       BorderLayout.CENTER);
        row.add(btns,       BorderLayout.EAST);
        return row;
    }

    // ── Subtasks panel ────────────────────────────────────────────────
    private JPanel buildSubtasksPanel() {
        JPanel wrapper = new JPanel(new BorderLayout(0, 0));
        wrapper.setOpaque(false);

        // ── Progress bar header ───────────────────────────────────────
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.setBorder(new EmptyBorder(14, 22, 10, 22));

        JPanel hdr = new JPanel(new BorderLayout(8, 0));
        hdr.setOpaque(false);
        JLabel title = new JLabel("Subtasks");
        title.setFont(Theme.FONT_H2);
        title.setForeground(Theme.TEXT_PRIMARY);

        JLabel countLbl = new JLabel(subtaskCountText());
        countLbl.setFont(Theme.FONT_SMALL);
        countLbl.setForeground(Theme.TEXT_MUTED);
        hdr.add(title,    BorderLayout.WEST);
        hdr.add(countLbl, BorderLayout.EAST);

        // Progress bar
        JProgressBar pb = new JProgressBar(0, 100) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                int fw = (int)(getWidth() * getValue() / 100.0);
                if (fw > 0) {
                    g2.setPaint(new GradientPaint(0, 0, Theme.ACCENT, fw, 0, Theme.SUCCESS_FG));
                    g2.fill(new RoundRectangle2D.Float(0, 0, fw, getHeight(), getHeight(), getHeight()));
                }
                g2.dispose();
            }
        };
        pb.setValue(task.getSubtaskProgress());
        pb.setOpaque(false);
        pb.setBorderPainted(false);
        pb.setPreferredSize(new Dimension(0, 8));

        top.add(hdr, BorderLayout.NORTH);
        top.add(pb,  BorderLayout.SOUTH);

        // ── Subtask list ──────────────────────────────────────────────
        subtaskListPanel = new JPanel();
        subtaskListPanel.setLayout(new BoxLayout(subtaskListPanel, BoxLayout.Y_AXIS));
        subtaskListPanel.setOpaque(false);
        subtaskListPanel.setBorder(new EmptyBorder(6, 22, 6, 22));
        renderSubtasks();

        JScrollPane scroll = new JScrollPane(subtaskListPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(12);

        // ── Add subtask bar ───────────────────────────────────────────
        JPanel addBar = new JPanel(new BorderLayout(8, 0));
        addBar.setOpaque(false);
        addBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
            new EmptyBorder(10, 22, 12, 22)));

        JTextField addField = Theme.styledField("New subtask title…");
        addField.setPreferredSize(new Dimension(0, 34));

        JButton addBtn = Theme.primaryButton("Add");
        addBtn.setPreferredSize(new Dimension(70, 34));

        Runnable doAdd = () -> {
            String text = addField.getText().trim();
            if (text.isBlank() || text.equals("New subtask title…")) return;
            try {
                SubTask sub = service.addSubtask(task.getId(), text);
                task.getSubtasks().add(sub);
                addField.setText("");
                pb.setValue(task.getSubtaskProgress());
                countLbl.setText(subtaskCountText());
                onChanged.run();
                renderSubtasks();
            } catch (SQLException ex) { showErr(ex.getMessage()); }
        };
        addBtn.addActionListener(e -> doAdd.run());
        addField.addActionListener(e -> doAdd.run());

        addBar.add(addField, BorderLayout.CENTER);
        addBar.add(addBtn,   BorderLayout.EAST);

        wrapper.add(top,    BorderLayout.NORTH);
        wrapper.add(scroll, BorderLayout.CENTER);
        wrapper.add(addBar, BorderLayout.SOUTH);
        return wrapper;
    }

    private void renderSubtasks() {
        if (subtaskListPanel == null) return;
        subtaskListPanel.removeAll();
        List<SubTask> subs = task.getSubtasks();
        if (subs.isEmpty()) {
            JLabel empty = new JLabel("No subtasks yet — add one below.");
            empty.setFont(Theme.FONT_BODY);
            empty.setForeground(Theme.TEXT_MUTED);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            empty.setBorder(new EmptyBorder(8, 0, 0, 0));
            subtaskListPanel.add(empty);
        } else {
            for (SubTask sub : subs) {
                subtaskListPanel.add(buildSubtaskRow(sub));
                subtaskListPanel.add(Box.createVerticalStrut(2));
            }
        }
        subtaskListPanel.revalidate();
        subtaskListPanel.repaint();
    }

    private JPanel buildSubtaskRow(SubTask sub) {
        JPanel row = new JPanel(new BorderLayout(10, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
            new EmptyBorder(6, 0, 6, 0)));

        JCheckBox check = new JCheckBox();
        check.setSelected(sub.isCompleted());
        check.setOpaque(false);
        check.setFocusPainted(false);
        check.addActionListener(e -> {
            try {
                service.completeSubtask(sub.getId());
                sub.setStatus(Status.COMPLETED);
                onChanged.run();
                renderSubtasks();
            } catch (SQLException ex) { showErr(ex.getMessage()); }
        });

        JLabel nameLbl = new JLabel(sub.isCompleted()
            ? "<html><strike>" + sub.getTitle() + "</strike></html>"
            : sub.getTitle());
        nameLbl.setFont(Theme.FONT_BODY);
        nameLbl.setForeground(sub.isCompleted() ? Theme.TEXT_MUTED : Theme.TEXT_SECONDARY);

        JLabel del = new JLabel("✕");
        del.setFont(Theme.FONT_SMALL);
        del.setForeground(Theme.TEXT_DISABLED);
        del.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        del.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                try {
                    service.deleteSubtask(sub.getId());
                    task.getSubtasks().remove(sub);
                    onChanged.run();
                    renderSubtasks();
                } catch (SQLException ex) { showErr(ex.getMessage()); }
            }
            public void mouseEntered(MouseEvent e) { del.setForeground(Theme.DANGER_FG); }
            public void mouseExited (MouseEvent e) { del.setForeground(Theme.TEXT_DISABLED); }
        });

        row.add(check,   BorderLayout.WEST);
        row.add(nameLbl, BorderLayout.CENTER);
        row.add(del,     BorderLayout.EAST);
        return row;
    }

    private String subtaskCountText() {
        List<SubTask> subs = task.getSubtasks();
        if (subs.isEmpty()) return "No subtasks";
        long done = subs.stream().filter(SubTask::isCompleted).count();
        return done + " / " + subs.size() + " done";
    }

    // ── Footer ────────────────────────────────────────────────────────
    private JPanel buildFooter() {
        JPanel footer = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                g.setColor(Theme.alpha(Theme.BORDER, 80));
                g.fillRect(0, 0, getWidth(), 1);
            }
        };
        footer.setOpaque(false);
        footer.setBorder(new EmptyBorder(10, 22, 18, 22));

        // Left: shortcut hint
        JLabel hint = new JLabel("Ctrl+S to save notes");
        hint.setFont(Theme.FONT_SMALL);
        hint.setForeground(Theme.TEXT_DISABLED);

        // Right: buttons
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);

        JButton closeBtn = Theme.ghostButton("Close");
        closeBtn.addActionListener(e -> dispose());
        closeBtn.setPreferredSize(new Dimension(80, 34));

        JButton saveBtn = Theme.primaryButton("  Save Notes  ");
        saveBtn.addActionListener(e -> saveNotes());
        saveBtn.setPreferredSize(new Dimension(120, 34));

        btnRow.add(closeBtn);
        btnRow.add(saveBtn);

        footer.add(hint,   BorderLayout.WEST);
        footer.add(btnRow, BorderLayout.EAST);

        // Ctrl+S shortcut
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(javax.swing.KeyStroke.getKeyStroke("ctrl S"), "saveNotes");
        getRootPane().getActionMap().put("saveNotes",
            new AbstractAction() { public void actionPerformed(ActionEvent e) { saveNotes(); } });

        return footer;
    }

    // ── Actions ───────────────────────────────────────────────────────
    private void saveNotes() {
        try {
            service.updateNotes(task.getId(), notesArea.getText().trim());
            task.setNotes(notesArea.getText().trim());
            onChanged.run();
            showToast("Notes saved successfully");
        } catch (SQLException ex) { showErr(ex.getMessage()); }
    }

    private void openAttachment(Attachment a) {
        try { Desktop.getDesktop().open(new File(a.getFilePath())); }
        catch (Exception ex) { showErr("Cannot open file: " + ex.getMessage()); }
    }

    private void removeAttachment(Attachment a) {
        int c = JOptionPane.showConfirmDialog(this,
            "Remove \"" + a.getFileName() + "\"?\nThis cannot be undone.",
            "Remove Attachment", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (c != JOptionPane.YES_OPTION) return;
        try {
            service.deleteAttachment(a.getId(), a.getFilePath());
            task.getAttachments().remove(a);
            buildAttachList();
            onChanged.run();
        } catch (Exception ex) { showErr(ex.getMessage()); }
    }

    private void attachFile() {
        JFileChooser fc = new JFileChooser();
        fc.setMultiSelectionEnabled(false);
        fc.setDialogTitle("Select file to attach");
        if (fc.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File chosen = fc.getSelectedFile();
        if (chosen.length() > 50L * 1024 * 1024) {
            showErr("File exceeds 50 MB limit."); return;
        }
        try {
            Attachment a = service.addAttachment(task.getId(), chosen);
            task.getAttachments().add(a);
            buildAttachList();
            onChanged.run();
        } catch (Exception ex) { showErr("Could not attach file: " + ex.getMessage()); }
    }

    // ── Helpers ───────────────────────────────────────────────────────
    private Color taskAccentColor() {
        if (task.isOverdue())               return Theme.DANGER_FG;
        if (task.isDueToday())              return Theme.WARNING_FG;
        if (task.getPriority() == Priority.HIGH)   return Theme.DANGER_FG;
        if (task.getPriority() == Priority.MEDIUM) return Theme.WARNING_FG;
        return Theme.ACCENT;
    }

    private JLabel pill(String text, Color color) {
        JLabel lbl = new JLabel(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(color, 28));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), getHeight(), getHeight()));
                g2.setColor(Theme.alpha(color, 80));
                g2.setStroke(new BasicStroke(0.8f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, getHeight(), getHeight()));
                g2.dispose();
                super.paintComponent(g);
            }
        };
        lbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        lbl.setForeground(color);
        lbl.setBorder(new EmptyBorder(3, 8, 3, 8));
        lbl.setOpaque(false);
        return lbl;
    }

    private JButton attachActionBtn(String label, Color color, Runnable action) {
        JButton b = new JButton(label) {
            private boolean hover = false;
            {
                setContentAreaFilled(false);
                setBorderPainted(false);
                setFocusPainted(false);
                setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { hover = true; repaint(); }
                    public void mouseExited(MouseEvent e)  { hover = false; repaint(); }
                });
                addActionListener(e -> action.run());
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(color, hover ? 55 : 28));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS_SM, Theme.RADIUS_SM));
                if (hover) {
                    g2.setColor(Theme.alpha(color, 100));
                    g2.setStroke(new BasicStroke(0.8f));
                    g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth() - 1, getHeight() - 1, Theme.RADIUS_SM, Theme.RADIUS_SM));
                }
                g2.dispose();
                super.paintComponent(g);
            }
        };
        b.setForeground(color);
        b.setFont(Theme.FONT_SMALL);
        b.setPreferredSize(new Dimension(64, 26));
        return b;
    }

    /** Non-blocking inline toast — appears briefly at top of dialog. */
    private void showToast(String msg) {
        JWindow toast = new JWindow(this);
        toast.setBackground(new Color(0, 0, 0, 0));
        JPanel p = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.SUCCESS);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 20, 20));
                g2.dispose();
            }
        };
        p.setOpaque(false);
        p.setBorder(new EmptyBorder(8, 18, 8, 18));
        JLabel lbl = new JLabel("✓  " + msg);
        lbl.setFont(Theme.FONT_H3);
        lbl.setForeground(Color.WHITE);
        p.add(lbl);
        toast.setContentPane(p);
        toast.pack();
        // Centre horizontally above dialog
        Point loc = getLocation();
        toast.setLocation(loc.x + (getWidth() - toast.getWidth()) / 2, loc.y + 16);
        toast.setVisible(true);
        new Timer(1800, e -> toast.dispose()).start();
    }

    private String prioEmoji(Priority p) {
        switch (p) {
            case HIGH:   return "🔴";
            case MEDIUM: return "🟡";
            default:     return "🟢";
        }
    }

    private void showErr(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }
}