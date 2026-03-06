package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import javax.swing.Box;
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
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.border.LineBorder;

import model.Category;
import model.Priority;
import model.Status;
import model.Task;
import service.TaskService;

/**
 * Modal dialog for editing an existing task.
 * Pre-fills all fields from the task and writes back on Save.
 */
public class EditTaskDialog extends JDialog {

    private final Task        task;
    private final TaskService taskService;
    private final Runnable    onSaved;

    private JTextField        titleField;
    private JTextArea         descArea;
    private JComboBox<String> priorityBox;
    private JComboBox<String> categoryBox;
    private List<Category>    categories = new ArrayList<>();

    // Calendar picker state
    private LocalDate         selectedDate;
    private YearMonth         calMonth;
    private JLabel            calMonthLabel;
    private JPanel            calGrid;
    private JComboBox<String> hourBox, minBox, ampmBox;

    public EditTaskDialog(Window owner, Task task, TaskService taskService, Runnable onSaved) {
        super(owner, "Edit Task", ModalityType.APPLICATION_MODAL);
        this.task        = task;
        this.taskService = taskService;
        this.onSaved     = onSaved;

        // Init calendar from task's current due date (or tomorrow)
        if (task.getDueDate() != null) {
            selectedDate = task.getDueDate().toLocalDate();
            calMonth     = YearMonth.from(selectedDate);
        } else {
            selectedDate = LocalDate.now().plusDays(1);
            calMonth     = YearMonth.now();
        }

        setSize(560, 680);
        setLocationRelativeTo(owner);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
        getRootPane().setOpaque(false);
        buildUI();
    }

    private void buildUI() {
        // Card background
        JPanel root = new JPanel(new BorderLayout()) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), 16, 16));
                g2.setColor(Theme.BORDER); g2.setStroke(new BasicStroke(1f));
                g2.draw(new RoundRectangle2D.Float(0, 0, getWidth()-1, getHeight()-1, 16, 16));
                g2.dispose();
            }
        };
        root.setOpaque(false);

        // ── Header ────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(new EmptyBorder(20, 24, 12, 24));

        JLabel titleLbl = new JLabel("Edit Task");
        titleLbl.setFont(Theme.FONT_H1);
        titleLbl.setForeground(Theme.TEXT_PRIMARY);

        // Plain ✕ close — no border, no box
        JLabel closeBtn = plainClose();

        header.add(titleLbl, BorderLayout.WEST);
        header.add(closeBtn, BorderLayout.EAST);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.BORDER); sep.setBackground(Theme.BORDER);

        // ── Form ──────────────────────────────────────────────────────
        JPanel form = new JPanel();
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setOpaque(false);
        form.setBorder(new EmptyBorder(14, 24, 14, 24));

        // Title
        form.add(fieldLabel("Task Title *"));
        form.add(vgap(5));
        titleField = Theme.styledField(null);
        titleField.setText(task.getTitle());
        titleField.setForeground(Theme.TEXT_PRIMARY);
        titleField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        titleField.setAlignmentX(LEFT_ALIGNMENT);
        form.add(titleField);
        form.add(vgap(12));

        // Description
        form.add(fieldLabel("Description"));
        form.add(vgap(5));
        descArea = Theme.styledArea(2);
        if (task.getDescription() != null) descArea.setText(task.getDescription());
        JScrollPane descScroll = new JScrollPane(descArea);
        descScroll.setBorder(new LineBorder(Theme.BORDER, 1, true));
        descScroll.setOpaque(false); descScroll.getViewport().setOpaque(false);
        descScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        descScroll.setAlignmentX(LEFT_ALIGNMENT);
        form.add(descScroll);
        form.add(vgap(12));

        // Priority + Category row
        JPanel row1 = new JPanel(new GridLayout(1, 2, 12, 0));
        row1.setOpaque(false);
        row1.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        row1.setAlignmentX(LEFT_ALIGNMENT);

        JPanel priPanel = new JPanel(new BorderLayout(0, 5)); priPanel.setOpaque(false);
        priPanel.add(fieldLabel("Priority"), BorderLayout.NORTH);
        priorityBox = Theme.styledCombo(new String[]{"HIGH", "MEDIUM", "LOW"});
        priorityBox.setSelectedItem(task.getPriority().name());
        priPanel.add(priorityBox, BorderLayout.CENTER);

        JPanel catPanel = new JPanel(new BorderLayout(0, 5)); catPanel.setOpaque(false);
        catPanel.add(fieldLabel("Category"), BorderLayout.NORTH);
        try { categories = taskService.getAllCategories(); } catch (SQLException ignored) {}
        String[] catNames = new String[categories.size() + 1];
        catNames[0] = "None";
        for (int i = 0; i < categories.size(); i++) catNames[i+1] = categories.get(i).getName();
        categoryBox = Theme.styledCombo(catNames);
        // Pre-select current category
        if (task.getCategory() != null) {
            for (int i = 0; i < categories.size(); i++) {
                if (categories.get(i).getId() == task.getCategory().getId()) {
                    categoryBox.setSelectedIndex(i + 1); break;
                }
            }
        }
        catPanel.add(categoryBox, BorderLayout.CENTER);

        row1.add(priPanel); row1.add(catPanel);
        form.add(row1);
        form.add(vgap(12));

        // Status toggle
        JPanel statusRow = new JPanel(new BorderLayout(0, 5));
        statusRow.setOpaque(false);
        statusRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 62));
        statusRow.setAlignmentX(LEFT_ALIGNMENT);
        statusRow.add(fieldLabel("Status"), BorderLayout.NORTH);
        JComboBox<String> statusBox = Theme.styledCombo(new String[]{"PENDING", "COMPLETED"});
        statusBox.setSelectedItem(task.getStatus().name());
        statusRow.add(statusBox, BorderLayout.CENTER);
        form.add(statusRow);
        form.add(vgap(12));

        // Calendar picker
        form.add(fieldLabel("Due Date & Time"));
        form.add(vgap(5));
        form.add(buildCalendarPicker());

        JScrollPane formScroll = new JScrollPane(form);
        formScroll.setBorder(BorderFactory.createEmptyBorder());
        formScroll.setOpaque(false); formScroll.getViewport().setOpaque(false);

        // ── Buttons ───────────────────────────────────────────────────
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);
        btnRow.setBorder(new EmptyBorder(10, 24, 16, 24));

        JButton cancelBtn = Theme.ghostButton("Cancel");
        cancelBtn.addActionListener(e -> dispose());

        JButton saveBtn = Theme.primaryButton("Save Changes");
        saveBtn.addActionListener(e -> save(statusBox));

        btnRow.add(cancelBtn); btnRow.add(saveBtn);

        JPanel top = new JPanel(new BorderLayout()); top.setOpaque(false);
        top.add(header, BorderLayout.NORTH);
        top.add(sep,    BorderLayout.SOUTH);

        root.add(top,        BorderLayout.NORTH);
        root.add(formScroll, BorderLayout.CENTER);
        root.add(btnRow,     BorderLayout.SOUTH);
        setContentPane(root);
    }

    // ── Calendar picker ───────────────────────────────────────────────
    private JPanel buildCalendarPicker() {
        JPanel wrapper = new JPanel();
        wrapper.setLayout(new BoxLayout(wrapper, BoxLayout.Y_AXIS));
        wrapper.setOpaque(false); wrapper.setAlignmentX(LEFT_ALIGNMENT);

        // Nav row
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
        nav.add(prev, BorderLayout.WEST); nav.add(calMonthLabel, BorderLayout.CENTER); nav.add(next, BorderLayout.EAST);
        wrapper.add(nav); wrapper.add(vgap(6));

        // Day-of-week headers
        JPanel dowRow = new JPanel(new GridLayout(1, 7, 2, 0));
        dowRow.setOpaque(false);
        dowRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
        dowRow.setAlignmentX(LEFT_ALIGNMENT);
        for (String d : new String[]{"Su","Mo","Tu","We","Th","Fr","Sa"}) {
            JLabel l = new JLabel(d, SwingConstants.CENTER);
            l.setFont(Theme.FONT_LABEL); l.setForeground(Theme.TEXT_MUTED);
            dowRow.add(l);
        }
        wrapper.add(dowRow); wrapper.add(vgap(3));

        // Calendar grid
        calGrid = new JPanel(new GridLayout(6, 7, 2, 2));
        calGrid.setOpaque(false);
        calGrid.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        calGrid.setAlignmentX(LEFT_ALIGNMENT);
        wrapper.add(calGrid);
        refreshCalendar();
        wrapper.add(vgap(10));

        // Time pickers
        JPanel timeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        timeRow.setOpaque(false);
        timeRow.setAlignmentX(LEFT_ALIGNMENT);
        timeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));

        JLabel timeLbl = new JLabel("Time:");
        timeLbl.setFont(Theme.FONT_BODY); timeLbl.setForeground(Theme.TEXT_MUTED);

        String[] hours = new String[12];
        for (int i = 0; i < 12; i++) hours[i] = String.format("%02d", i == 0 ? 12 : i);
        hourBox = Theme.styledCombo(hours);
        hourBox.setPreferredSize(new Dimension(70, 32));

        String[] mins = new String[12];
        for (int i = 0; i < 12; i++) mins[i] = String.format("%02d", i * 5);
        minBox = Theme.styledCombo(mins);
        minBox.setPreferredSize(new Dimension(70, 32));

        ampmBox = Theme.styledCombo(new String[]{"AM", "PM"});
        ampmBox.setPreferredSize(new Dimension(68, 32));

        // Pre-fill time from task
        if (task.getDueDate() != null) {
            int h = task.getDueDate().getHour();
            int m = task.getDueDate().getMinute();
            boolean pm = h >= 12;
            int h12 = h % 12 == 0 ? 12 : h % 12;
            // find hour index
            for (int i = 0; i < hours.length; i++)
                if (Integer.parseInt(hours[i]) == h12) { hourBox.setSelectedIndex(i); break; }
            // find minute index (round to nearest 5)
            int mIdx = Math.min(m / 5, 11);
            minBox.setSelectedIndex(mIdx);
            ampmBox.setSelectedItem(pm ? "PM" : "AM");
        } else {
            hourBox.setSelectedIndex(8); // default 9
            ampmBox.setSelectedItem("AM");
        }

        JLabel colon = new JLabel(":"); colon.setForeground(Theme.TEXT_MUTED); colon.setFont(Theme.FONT_H2);
        timeRow.add(timeLbl); timeRow.add(hourBox); timeRow.add(colon); timeRow.add(minBox); timeRow.add(ampmBox);
        wrapper.add(timeRow);
        return wrapper;
    }

    private void refreshCalendar() {
        calMonthLabel.setText(calMonth.getMonth().name().charAt(0)
            + calMonth.getMonth().name().substring(1).toLowerCase() + "  " + calMonth.getYear());
        calGrid.removeAll();
        LocalDate first = calMonth.atDay(1);
        int startDow = first.getDayOfWeek().getValue() % 7;
        int daysInMonth = calMonth.lengthOfMonth();
        for (int i = 0; i < startDow; i++) calGrid.add(new JLabel(""));
        for (int day = 1; day <= daysInMonth; day++) {
            final LocalDate date = calMonth.atDay(day);
            boolean isSel   = date.equals(selectedDate);
            boolean isToday = date.equals(LocalDate.now());
            JLabel lbl = new JLabel(String.valueOf(day), SwingConstants.CENTER) {
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    int s = Math.min(getWidth(), getHeight()) - 4;
                    int x = (getWidth()-s)/2, y = (getHeight()-s)/2;
                    if (isSel) { g2.setColor(Theme.ACCENT); g2.fillOval(x,y,s,s); }
                    else if (isToday) { g2.setColor(Theme.ACCENT); g2.setStroke(new BasicStroke(1.5f)); g2.drawOval(x,y,s,s); }
                    g2.dispose(); super.paintComponent(g);
                }
            };
            lbl.setFont(Theme.FONT_SMALL);
            lbl.setForeground(isSel ? Color.WHITE : isToday ? Theme.ACCENT_LIGHT : Theme.TEXT_SECONDARY);
            lbl.setPreferredSize(new Dimension(28, 28));
            lbl.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            lbl.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { selectedDate = date; refreshCalendar(); }
                public void mouseEntered(MouseEvent e) { if(!isSel) lbl.setForeground(Theme.TEXT_PRIMARY); }
                public void mouseExited (MouseEvent e) { lbl.setForeground(isSel?Color.WHITE:isToday?Theme.ACCENT_LIGHT:Theme.TEXT_SECONDARY); }
            });
            calGrid.add(lbl);
        }
        int filled = startDow + daysInMonth;
        int remain = filled <= 35 ? 35-filled : 42-filled;
        for (int i = 0; i < remain; i++) calGrid.add(new JLabel(""));
        calGrid.revalidate(); calGrid.repaint();
    }

    // ── Save ──────────────────────────────────────────────────────────
    private void save(JComboBox<String> statusBox) {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            shake(titleField);
            JOptionPane.showMessageDialog(this, "Task title is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // Build due datetime
        int h = Integer.parseInt((String) hourBox.getSelectedItem());
        int m = Integer.parseInt((String) minBox.getSelectedItem());
        String ap = (String) ampmBox.getSelectedItem();
        if ("PM".equals(ap) && h != 12) h += 12;
        if ("AM".equals(ap) && h == 12) h  = 0;
        LocalDateTime dueDate = selectedDate.atTime(h, m);

        Priority priority = Priority.valueOf((String) priorityBox.getSelectedItem());
        Status   status   = Status.valueOf((String) statusBox.getSelectedItem());
        Category category = null;
        int catIdx = categoryBox.getSelectedIndex() - 1; // 0 = "None"
        if (catIdx >= 0 && catIdx < categories.size()) category = categories.get(catIdx);
        String desc = descArea.getText().trim();

        // Apply changes to task
        task.setTitle(title);
        task.setDescription(desc);
        task.setPriority(priority);
        task.setStatus(status);
        task.setDueDate(dueDate);
        task.setCategory(category);

        try {
            taskService.updateTask(task);
            onSaved.run();
            dispose();
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "Database error:\n" + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────
    private JLabel plainClose() {
        JLabel l = new JLabel("X");
        l.setFont(new Font("Segoe UI", Font.PLAIN, 15));
        l.setForeground(Theme.TEXT_MUTED);
        l.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        l.setBorder(new EmptyBorder(0, 6, 0, 0));
        l.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { dispose(); }
            public void mouseEntered(MouseEvent e) { l.setForeground(Theme.DANGER_FG); }
            public void mouseExited (MouseEvent e) { l.setForeground(Theme.TEXT_MUTED); }
        });
        return l;
    }

    private JButton navBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(Theme.FONT_BODY); b.setForeground(Theme.TEXT_MUTED);
        b.setBackground(Theme.BG_INPUT);
        b.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        return b;
    }

    private void shake(JComponent c) {
        int x = c.getX();
        Timer t = new Timer(30, null); int[] step = {0}; int[] off = {-6,6,-4,4,-2,2,0};
        t.addActionListener(e -> {
            if (step[0] < off.length) c.setLocation(x+off[step[0]++], c.getY());
            else { c.setLocation(x, c.getY()); ((Timer)e.getSource()).stop(); }
        }); t.start();
    }

    private JLabel fieldLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(Theme.FONT_LABEL); l.setForeground(Theme.TEXT_MUTED);
        l.setAlignmentX(LEFT_ALIGNMENT); return l;
    }

    private Component vgap(int h) { return Box.createVerticalStrut(h); }
}
