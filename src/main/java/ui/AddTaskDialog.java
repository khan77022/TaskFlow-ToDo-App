package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import model.Category;
import model.Priority;
import service.TaskService;

public class AddTaskDialog extends JDialog {

    private final TaskService   taskService;
    private final Runnable      onSaved;

    private JTextField          titleField;
    private JTextArea           descArea;
    private JComboBox<String>   priorityBox;
    private JComboBox<String>   categoryBox;
    private List<Category>      categories;

    // Calendar picker state
    private LocalDate      selectedDate = LocalDate.now().plusDays(1);
    private int            selectedHour = 9;
    private int            selectedMin  = 0;
    private JLabel         calMonthLabel;
    private JPanel         calGrid;
    private YearMonth      calMonth     = YearMonth.now();
    private JComboBox<String> hourBox, minBox, ampmBox;

    public AddTaskDialog(Window owner, TaskService taskService, Runnable onSaved) {
        super(owner, "Add New Task", ModalityType.APPLICATION_MODAL);
        this.taskService = taskService;
        this.onSaved     = onSaved;

        setSize(560, 660);
        setLocationRelativeTo(owner);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        getRootPane().setOpaque(false);
        buildUI();
    }

    private void buildUI() {
        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(Theme.BORDER);
                g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 16, 16));
                g2.dispose();
            }
        };
        root.setOpaque(false);

        // ── Header ────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(20, 24, 12, 24));
        JLabel title = new JLabel("Add New Task");
        title.setFont(Theme.FONT_H1);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel closeBtn = new JLabel("X");
        closeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        closeBtn.setForeground(Theme.TEXT_MUTED);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { dispose(); }
            public void mouseEntered(MouseEvent e) { closeBtn.setForeground(Theme.DANGER_FG); }
            public void mouseExited (MouseEvent e) { closeBtn.setForeground(Theme.TEXT_MUTED); }
        });
        header.add(title,    BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.BORDER); sep.setBackground(Theme.BORDER);

        // ── Scrollable form ───────────────────────────────────────────
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(14, 24, 14, 24));

        // Title
        form.add(fieldLabel("Task Title *"));
        form.add(Theme.vgap(5));
        titleField = Theme.styledField(null);
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        titleField.setAlignmentX(LEFT_ALIGNMENT);
        form.add(titleField);
        form.add(Theme.vgap(12));

        // Description
        form.add(fieldLabel("Description"));
        form.add(Theme.vgap(5));
        descArea = Theme.styledArea(2);
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setBorder(new LineBorder(Theme.BORDER, 1, true));
        descScroll.setOpaque(false); descScroll.getViewport().setOpaque(false);
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        descScroll.setAlignmentX(LEFT_ALIGNMENT);
        form.add(descScroll);
        form.add(Theme.vgap(12));

        // Priority + Category
        JPanel row1 = new JPanel(new GridLayout(1, 2, 12, 0));
        row1.setOpaque(false);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        row1.setAlignmentX(LEFT_ALIGNMENT);

        JPanel priPanel = new JPanel(new BorderLayout(0, 5)); priPanel.setOpaque(false);
        priPanel.add(fieldLabel("Priority"), BorderLayout.NORTH);
        priorityBox = Theme.styledCombo(new String[]{"HIGH", "MEDIUM", "LOW"});
        priorityBox.setSelectedItem("MEDIUM");
        priPanel.add(priorityBox, BorderLayout.CENTER);

        JPanel catPanel = new JPanel(new BorderLayout(0, 5)); catPanel.setOpaque(false);
        catPanel.add(fieldLabel("Category"), BorderLayout.NORTH);
        categories = new ArrayList<>();
        try { categories = taskService.getAllCategories(); } catch (SQLException ignored) {}
        String[] catNames = categories.stream().map(Category::getName).toArray(String[]::new);
        categoryBox = Theme.styledCombo(catNames.length > 0 ? catNames : new String[]{"None"});
        catPanel.add(categoryBox, BorderLayout.CENTER);

        row1.add(priPanel); row1.add(catPanel);
        form.add(row1);
        form.add(Theme.vgap(12));

        // Calendar picker
        form.add(fieldLabel("Due Date & Time"));
        form.add(Theme.vgap(5));
        form.add(buildCalendarPicker());

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false); formScroll.getViewport().setOpaque(false);

        // ── Buttons ───────────────────────────────────────────────────
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(new EmptyBorder(10, 24, 16, 24));
        JButton cancelBtn = Theme.ghostButton("Cancel");
        JButton saveBtn   = Theme.primaryButton("Add Task");
        cancelBtn.addActionListener(e -> dispose());
        saveBtn  .addActionListener(e -> save());
        btnRow.add(cancelBtn); btnRow.add(saveBtn);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(sep,    BorderLayout.SOUTH);

        root.add(top,        BorderLayout.NORTH);
        root.add(formScroll, BorderLayout.CENTER);
        root.add(btnRow,     BorderLayout.SOUTH);
        setContentPane(root);
    }

    // ── Calendar date + time picker ───────────────────────────────────
    private JPanel buildCalendarPicker() {
        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setOpaque(false);
        wrapper.setAlignmentX(LEFT_ALIGNMENT);

        // Month nav row
        JPanel nav = new JPanel(new BorderLayout());
        nav.setOpaque(false);
        nav.setMaximumSize(new Dimension(Integer.MAX_VALUE, 32));
        nav.setAlignmentX(LEFT_ALIGNMENT);

        JButton prev = navBtn("<I");
        JButton next = navBtn("I>");
        calMonthLabel = new JLabel("", SwingConstants.CENTER);
        calMonthLabel.setFont(Theme.FONT_H2);
        calMonthLabel.setForeground(Theme.TEXT_PRIMARY);

        prev.addActionListener(e -> { calMonth = calMonth.minusMonths(1); refreshCalendar(); });
        next.addActionListener(e -> { calMonth = calMonth.plusMonths(1); refreshCalendar(); });

        nav.add(prev,          BorderLayout.WEST);
        nav.add(calMonthLabel, BorderLayout.CENTER);
        nav.add(next,          BorderLayout.EAST);
        wrapper.add(nav);
        wrapper.add(Theme.vgap(6));

        // Day-of-week headers
        JPanel dowRow = new JPanel(new GridLayout(1, 7, 2, 0));
        dowRow.setOpaque(false);
        dowRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        dowRow.setAlignmentX(LEFT_ALIGNMENT);
        for (String d : new String[]{"Su","Mo","Tu","We","Th","Fr","Sa"}) {
            JLabel l = new JLabel(d, SwingConstants.CENTER);
            l.setFont(Theme.FONT_LABEL);
            l.setForeground(Theme.TEXT_MUTED);
            dowRow.add(l);
        }
        wrapper.add(dowRow);
        wrapper.add(Theme.vgap(3));

        // Calendar grid
        calGrid = new JPanel(new GridLayout(6, 7, 2, 2));
        calGrid.setOpaque(false);
        calGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        calGrid.setAlignmentX(LEFT_ALIGNMENT);
        wrapper.add(calGrid);
        refreshCalendar();

        wrapper.add(Theme.vgap(10));

        // Time picker row
        JPanel timeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        timeRow.setOpaque(false);
        timeRow.setAlignmentX(LEFT_ALIGNMENT);
        timeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JLabel timeLbl = new JLabel("Time:");
        timeLbl.setFont(Theme.FONT_BODY);
        timeLbl.setForeground(Theme.TEXT_MUTED);

        String[] hours = new String[12];
        for (int i = 0; i < 12; i++) hours[i] = String.format("%02d", i == 0 ? 12 : i);
        hourBox = Theme.styledCombo(hours);
        hourBox.setSelectedIndex(8); // default 9 AM
        hourBox.setPreferredSize(new Dimension(70, 32));

        String[] mins = new String[12];
        for (int i = 0; i < 12; i++) mins[i] = String.format("%02d", i * 5);
        minBox = Theme.styledCombo(mins);
        minBox.setPreferredSize(new Dimension(70, 32));

        ampmBox = Theme.styledCombo(new String[]{"AM", "PM"});
        ampmBox.setPreferredSize(new Dimension(68, 32));

        timeRow.add(timeLbl);
        timeRow.add(hourBox);
        timeRow.add(new JLabel(":") {{ setForeground(Theme.TEXT_MUTED); setFont(Theme.FONT_H2); }});
        timeRow.add(minBox);
        timeRow.add(ampmBox);
        wrapper.add(timeRow);

        return wrapper;
    }

    private void refreshCalendar() {
        calMonthLabel.setText(calMonth.getMonth().name().charAt(0)
            + calMonth.getMonth().name().substring(1).toLowerCase()
            + "  " + calMonth.getYear());
        calGrid.removeAll();

        LocalDate first  = calMonth.atDay(1);
        int startDow = first.getDayOfWeek().getValue() % 7; // Sunday = 0
        int daysInMonth = calMonth.lengthOfMonth();

        for (int i = 0; i < startDow; i++) calGrid.add(new JLabel(""));

        for (int day = 1; day <= daysInMonth; day++) {
            final LocalDate date = calMonth.atDay(day);
            boolean isSelected = date.equals(selectedDate);
            boolean isToday    = date.equals(LocalDate.now());
            boolean isPast     = date.isBefore(LocalDate.now());
            boolean isFuture1Y = date.isAfter(LocalDate.now().plusYears(1));
            boolean isDisabled = isPast || isFuture1Y;

            JLabel lbl = new JLabel(String.valueOf(day), SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 4;
                    int x = (getWidth()-s)/2, y = (getHeight()-s)/2;
                    if (isSelected) {
                        g2.setColor(Theme.ACCENT);
                        g2.fillOval(x, y, s, s);
                    } else if (isToday) {
                        g2.setColor(Theme.ACCENT);
                        g2.setStroke(new BasicStroke(1.5f));
                        g2.drawOval(x, y, s, s);
                    }
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            lbl.setFont(Theme.FONT_SMALL);
            if (isDisabled) {
                lbl.setForeground(new Color(Theme.TEXT_MUTED.getRed(),
                    Theme.TEXT_MUTED.getGreen(), Theme.TEXT_MUTED.getBlue(), 60));
                lbl.setCursor(Cursor.getDefaultCursor());
            } else {
                lbl.setForeground(isSelected ? Color.WHITE : isToday ? Theme.ACCENT_LIGHT : Theme.TEXT_SECONDARY);
                lbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
                lbl.addMouseListener(new MouseAdapter() {
                    public void mouseClicked(MouseEvent e) {
                        selectedDate = date;
                        refreshCalendar();
                    }
                    public void mouseEntered(MouseEvent e) { if (!isSelected) lbl.setForeground(Theme.TEXT_PRIMARY); }
                    public void mouseExited (MouseEvent e) { lbl.setForeground(isSelected ? Color.WHITE : isToday ? Theme.ACCENT_LIGHT : Theme.TEXT_SECONDARY); }
                });
            }
            lbl.setPreferredSize(new Dimension(28, 28));
            calGrid.add(lbl);
        }

        // fill remaining cells
        int filled = startDow + daysInMonth;
        int remain = filled <= 35 ? 35 - filled : 42 - filled;
        for (int i = 0; i < remain; i++) calGrid.add(new JLabel(""));

        calGrid.revalidate(); calGrid.repaint();
    }

    private JButton navBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(Theme.FONT_BODY);
        b.setForeground(Theme.TEXT_MUTED);
        b.setBackground(Theme.BG_INPUT);
        b.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    // ── Save ──────────────────────────────────────────────────────────
    private void save() {
        String title = titleField.getText().trim();

        // ── Rule 0: title required ────────────────────────────────────
        if (title.isEmpty()) {
            shake(titleField);
            JOptionPane.showMessageDialog(this,
                "Task title is required.",
                "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Build LocalDateTime from calendar + time pickers
        int h   = Integer.parseInt((String) hourBox.getSelectedItem());
        int m   = Integer.parseInt((String) minBox.getSelectedItem());
        String ap = (String) ampmBox.getSelectedItem();
        if ("PM".equals(ap) && h != 12) h += 12;
        if ("AM".equals(ap) && h == 12) h  = 0;
        LocalDateTime dueDate = selectedDate.atTime(h, m);
        LocalDateTime now     = LocalDateTime.now();

        // ── Rule 1: no past due dates ─────────────────────────────────
        if (dueDate.isBefore(now)) {
            shake(titleField);
            JOptionPane.showMessageDialog(this,
                "Due date cannot be in the past.\nPlease choose a future date and time.",
                "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // ── Rule 3: due date must be within 1 year ────────────────────
        if (dueDate.isAfter(now.plusYears(1))) {
            shake(titleField);
            JOptionPane.showMessageDialog(this,
                "Due date cannot be more than 1 year from today.\nPlease choose a closer deadline.",
                "Invalid Date", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // ── Rule 2: warn on duplicate task name ───────────────────────
        try {
            if (taskService.taskTitleExists(title)) {
                int choice = JOptionPane.showConfirmDialog(this,
                    "<html>A task named <b>\"" + title + "\"</b> already exists.<br>" +
                    "Do you still want to create another task with the same name?</html>",
                    "Duplicate Task Name", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
                if (choice != JOptionPane.YES_OPTION) {
                    titleField.requestFocus();
                    titleField.selectAll();
                    return;
                }
            }
        } catch (SQLException ex) {
            // non-fatal — proceed anyway if duplicate check fails
        }

        Priority priority = Priority.valueOf((String) priorityBox.getSelectedItem());
        Category category = null;
        int catIdx = categoryBox.getSelectedIndex();
        if (catIdx >= 0 && catIdx < categories.size()) category = categories.get(catIdx);
        String desc = descArea.getText().trim();

        try {
            taskService.addTask(title, desc, priority, dueDate, category);
            onSaved.run();
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error:\n" + ex.getMessage(),
                "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void shake(JComponent c) {
        int x = c.getX();
        javax.swing.Timer t = new javax.swing.Timer(30, null);
        int[] step = {0};
        int[] offsets = {-6, 6, -4, 4, -2, 2, 0};
        t.addActionListener(e -> {
            if (step[0] < offsets.length) c.setLocation(x + offsets[step[0]++], c.getY());
            else { c.setLocation(x, c.getY()); ((javax.swing.Timer) e.getSource()).stop(); }
        });
        t.start();
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_LABEL);
        l.setForeground(Theme.TEXT_MUTED);
        l.setAlignmentX(LEFT_ALIGNMENT);
        return l;
    }
}