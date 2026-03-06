package ui;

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
import java.awt.GridBagLayout;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.MouseMotionAdapter;
import java.awt.geom.RoundRectangle2D;
import java.io.File;
import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.SwingUtilities;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.table.TableCellRenderer;

import model.Priority;
import model.Status;
import model.Task;
import service.TaskService;

public class TaskPanel extends JPanel {

    private final TaskService taskService;
    private final Runnable    onChanged;

    private List<Task>        currentTasks = new ArrayList<>();
    private String            currentSort  = "Smart (Default)";
    private String            currentFilter= "All";

    private DefaultTableModel tableModel;
    private JTable            table;

    // Action column — 3 buttons: Done | Edit | Delete
    private static final int ACTION_COL = 7;
    private static final int BTN_H      = 26;
    private static final int BTN_W      = 50;
    private static final int BTN_GAP    = 6;
    // X positions within cell
    private static final int X_DONE   = 6;
    private static final int X_EDIT   = X_DONE  + BTN_W + BTN_GAP;
    private static final int X_DELETE = X_EDIT  + BTN_W + BTN_GAP;

    private static final DateTimeFormatter DTF =
        DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a");
    private static final String[] COLS =
        {"#", "Title", "Category", "Priority", "Status", "Due Date", "Progress", "Actions"};

    public TaskPanel(TaskService taskService, Runnable onChanged) {
        this.taskService = taskService;
        this.onChanged   = onChanged;
        setOpaque(false);
        setLayout(new BorderLayout());
        setBorder(BorderFactory.createEmptyBorder(
            Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));
        buildUI();
    }

    private void buildUI() {
        add(buildHeader(), BorderLayout.NORTH);
        add(buildTable(),  BorderLayout.CENTER);
    }

    // ── Header ────────────────────────────────────────────────────────
    private JPanel buildHeader() {
        JPanel h = new JPanel(new BorderLayout(0, Theme.PAD_SM));
        h.setOpaque(false);
        h.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD, 0));

        JPanel titleRow = new JPanel(new BorderLayout()); titleRow.setOpaque(false);

        JPanel titleStack = new JPanel(); titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS)); titleStack.setOpaque(false);
        JLabel title = new JLabel("Tasks");
        title.setFont(Theme.FONT_TITLE); title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Manage and track your tasks");
        subtitle.setFont(Theme.FONT_BODY); subtitle.setForeground(Theme.TEXT_MUTED);
        titleStack.add(title); titleStack.add(Box.createVerticalStrut(3)); titleStack.add(subtitle);

        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnRow.setOpaque(false);

        JButton addBtn = Theme.primaryButton("+  Add Task");
        addBtn.addActionListener(e -> openAddDialog());

        JButton csvBtn = tintBtn(" Export CSV", Theme.SUCCESS_FG);
        csvBtn.addActionListener(e -> exportCsv());

        JButton rptBtn = tintBtn(" Report", Theme.PURPLE_FG);
        rptBtn.addActionListener(e -> exportReport());

        btnRow.add(csvBtn); btnRow.add(rptBtn); btnRow.add(addBtn);
        titleRow.add(titleStack, BorderLayout.WEST);
        titleRow.add(btnRow, BorderLayout.EAST);

        // Toolbar
        JPanel toolbar = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        toolbar.setOpaque(false);

        JTextField search = Theme.styledField("Search tasks…");
        search.setPreferredSize(new Dimension(220, 34));
        search.getDocument().addDocumentListener(new javax.swing.event.DocumentListener() {
            void u() { filterBySearch(search.getText()); }
            public void insertUpdate (javax.swing.event.DocumentEvent e) { u(); }
            public void removeUpdate (javax.swing.event.DocumentEvent e) { u(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { u(); }
        });

        JLabel flbl = lbl("Filter:"); JLabel slbl = lbl("Sort:");

        JComboBox<String> filterBox = Theme.styledCombo(
            new String[]{"All","Pending","Completed","High Priority","Overdue","Due Today"});
        filterBox.setPreferredSize(new Dimension(148, 34));
        filterBox.addActionListener(e -> applyFilter((String) filterBox.getSelectedItem()));

        JComboBox<String> sortBox = Theme.styledCombo(new String[]{
            "Smart (Default)","Priority: High→Low","Priority: Low→High",
            "Due Date: Soonest","Due Date: Latest","Title: A→Z","Title: Z→A",
            "Date Created: Newest","Date Created: Oldest"});
        sortBox.setPreferredSize(new Dimension(190, 34));
        sortBox.addActionListener(e ->
            applySortAndFilter((String) sortBox.getSelectedItem(), (String) filterBox.getSelectedItem()));

        toolbar.add(search); toolbar.add(flbl); toolbar.add(filterBox);
        toolbar.add(slbl);   toolbar.add(sortBox);

        h.add(titleRow, BorderLayout.NORTH);
        h.add(toolbar,  BorderLayout.SOUTH);
        return h;
    }

    // ── Table ─────────────────────────────────────────────────────────
    private JScrollPane buildTable() {
        tableModel = new DefaultTableModel(COLS, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        table = new JTable(tableModel);
        table.setRowHeight(Theme.ROW_H);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 1));
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setBackground(Theme.BG_CONTENT);
        table.setForeground(Theme.TEXT_PRIMARY);
        table.setFont(Theme.FONT_BODY);
        table.setSelectionBackground(new Color(79, 140, 255, 30));
        table.setSelectionForeground(Theme.TEXT_PRIMARY);

        JTableHeader header = table.getTableHeader();
        header.setDefaultRenderer(new HeaderRenderer());
        header.setBackground(Theme.BG_CARD);
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);

        // Column widths
        int[] widths = {38, 200, 110, 100, 100, 160, 110, 176};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        TaskCellRenderer cr = new TaskCellRenderer();
        for (int i = 0; i < COLS.length - 1; i++)
            table.getColumnModel().getColumn(i).setCellRenderer(cr);
        table.getColumnModel().getColumn(ACTION_COL).setCellRenderer(new ActionRenderer());

        table.addMouseMotionListener(new MouseMotionAdapter() {
            public void mouseMoved(MouseEvent e) {
                int r = table.rowAtPoint(e.getPoint());
                table.putClientProperty("hoverRow", r);
                table.putClientProperty("hoverX",   e.getX());
                table.putClientProperty("hoverCol",  table.columnAtPoint(e.getPoint()));
                table.repaint();
            }
        });

        table.addMouseListener(new MouseAdapter() {
            public void mouseReleased(MouseEvent e) {
                int row = table.rowAtPoint(e.getPoint());
                int col = table.columnAtPoint(e.getPoint());
                if (row < 0) return;

                // Double-click any non-action column → open Notes & Attachments
                if (e.getClickCount() == 2 && col != ACTION_COL) {
                    openDetailDialog(row); return;
                }

                if (col != ACTION_COL) return;
                Rectangle cell = table.getCellRect(row, col, true);
                int xCell = e.getX() - cell.x;
                int cy    = cell.height / 2;
                boolean yOk = e.getY() - cell.y >= cy - BTN_H/2 - 2 &&
                              e.getY() - cell.y <= cy + BTN_H/2 + 2;
                if (!yOk) return;

                if (xCell >= X_DONE   && xCell <= X_DONE   + BTN_W) completeTask(row);
                else if (xCell >= X_EDIT   && xCell <= X_EDIT   + BTN_W) openEditDialog(row);
                else if (xCell >= X_DELETE && xCell <= X_DELETE + BTN_W) deleteTask(row);
            }
            public void mouseExited(MouseEvent e) {
                table.putClientProperty("hoverRow", -1); table.repaint();
            }
        });

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false); scroll.getViewport().setOpaque(false);
        scroll.getViewport().setBackground(Theme.BG_CONTENT);
        scroll.getVerticalScrollBar().setUnitIncrement(20);
        return scroll;
    }

    // ── Data operations ───────────────────────────────────────────────
    public void refresh() {
        try {
            List<Task> all = taskService.getAllTasks();
            currentTasks = sortAndFilter(all, currentSort, currentFilter);
            renderTable(currentTasks);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void applySortAndFilter(String sort, String filter) {
        currentSort = sort; currentFilter = filter;
        try {
            currentTasks = sortAndFilter(taskService.getAllTasks(), sort, filter);
            renderTable(currentTasks);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private void applyFilter(String filter) { currentFilter = filter; applySortAndFilter(currentSort, filter); }

    private List<Task> sortAndFilter(List<Task> all, String sort, String filter) {
        java.util.stream.Stream<Task> s = all.stream();
        switch (filter) {
            case "Pending":       s = s.filter(t -> t.getStatus() == Status.PENDING);   break;
            case "Completed":     s = s.filter(t -> t.getStatus() == Status.COMPLETED); break;
            case "High Priority": s = s.filter(t -> t.getPriority() == Priority.HIGH);  break;
            case "Overdue":       s = s.filter(Task::isOverdue);                        break;
            case "Due Today":     s = s.filter(Task::isDueToday);                       break;
        }
        List<Task> list = s.collect(java.util.stream.Collectors.toList());
        Comparator<Task> cmp;
        switch (sort) {
            case "Priority: High→Low":   cmp = Comparator.comparingInt(t -> t.getPriority().getSortOrder()); break;
            case "Priority: Low→High":   cmp = Comparator.comparingInt((Task t) -> t.getPriority().getSortOrder()).reversed(); break;
            case "Due Date: Soonest":    cmp = Comparator.comparing(t -> t.getDueDate() == null ? java.time.LocalDateTime.MAX : t.getDueDate()); break;
            case "Due Date: Latest":     cmp = Comparator.comparing((Task t) -> t.getDueDate() == null ? java.time.LocalDateTime.MIN : t.getDueDate()).reversed(); break;
            case "Title: A→Z":           cmp = Comparator.comparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER); break;
            case "Title: Z→A":           cmp = Comparator.comparing(Task::getTitle, String.CASE_INSENSITIVE_ORDER).reversed(); break;
            case "Date Created: Newest": cmp = Comparator.comparing((Task t) -> t.getCreatedAt() == null ? java.time.LocalDateTime.MIN : t.getCreatedAt()).reversed(); break;
            case "Date Created: Oldest": cmp = Comparator.comparing(t -> t.getCreatedAt() == null ? java.time.LocalDateTime.MAX : t.getCreatedAt()); break;
            default:
                // Tier 0 = Due TODAY + HIGH priority  (top)
                // Tier 1 = Due TODAY, other priority
                // Tier 2 = OVERDUE + HIGH priority
                // Tier 3 = OVERDUE, other priority
                // Tier 4 = Pending, HIGH priority
                // Tier 5 = Pending, MEDIUM priority
                // Tier 6 = Pending, LOW priority
                // Tier 7 = COMPLETED — always at the very bottom, no exceptions
                cmp = Comparator.comparingInt((Task t) -> {
                    if (t.getStatus() == Status.COMPLETED)                      return 7;
                    if (t.isDueToday() && t.getPriority() == Priority.HIGH)     return 0;
                    if (t.isDueToday())                                         return 1;
                    if (t.isOverdue()  && t.getPriority() == Priority.HIGH)     return 2;
                    if (t.isOverdue())                                          return 3;
                    if (t.getPriority() == Priority.HIGH)                       return 4;
                    if (t.getPriority() == Priority.MEDIUM)                     return 5;
                    return 6;
                }).thenComparing(t ->
                    t.getDueDate() == null ? java.time.LocalDateTime.MAX : t.getDueDate());
        }
        list.sort(cmp); return list;
    }

    public void renderTable(List<Task> tasks) {
        tableModel.setRowCount(0);
        for (int i = 0; i < tasks.size(); i++) {
            Task t = tasks.get(i);
            String cat  = t.getCategory() != null ? t.getCategory().getName() : "—";
            String due  = t.getDueDate() != null ? t.getDueDate().format(DTF) : "No due date";
            String prog = t.getSubtasks().isEmpty() ? "—" : t.getSubtaskProgress() + "%";
            String tit  = t.getTitle()
                + (t.getNotes() != null && !t.getNotes().isBlank() ? "  📝" : "")
                + (!t.getAttachments().isEmpty() ? "  📎" : "");
            tableModel.addRow(new Object[]{i+1, tit, cat, t.getPriority().name(),
                t.getStatus().name(), due, prog, ""});
        }
    }

    private void filterBySearch(String q) {
        try {
            List<Task> all = taskService.getAllTasks();
            if (q.isBlank() || q.equals("Search tasks…")) {
                currentTasks = sortAndFilter(all, currentSort, currentFilter);
            } else {
                String lo = q.toLowerCase();
                currentTasks = all.stream()
                    .filter(t -> t.getTitle().toLowerCase().contains(lo)
                        || (t.getDescription() != null && t.getDescription().toLowerCase().contains(lo))
                        || (t.getCategory() != null && t.getCategory().getName().toLowerCase().contains(lo)))
                    .collect(java.util.stream.Collectors.toList());
            }
            renderTable(currentTasks);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    // ── Actions ───────────────────────────────────────────────────────
    private void openAddDialog() {
        new AddTaskDialog(SwingUtilities.getWindowAncestor(this),
            taskService, () -> { refresh(); onChanged.run(); }).setVisible(true);
    }

    private void openEditDialog(int row) {
        if (row < 0 || row >= currentTasks.size()) return;
        new EditTaskDialog(SwingUtilities.getWindowAncestor(this),
            currentTasks.get(row), taskService, () -> { refresh(); onChanged.run(); }).setVisible(true);
    }

    private void openDetailDialog(int row) {
        if (row < 0 || row >= currentTasks.size()) return;
        new TaskDetailDialog(SwingUtilities.getWindowAncestor(this),
            currentTasks.get(row), taskService, () -> { refresh(); onChanged.run(); }).setVisible(true);
    }

    private void completeTask(int row) {
        if (row < 0 || row >= currentTasks.size()) return;
        Task t = currentTasks.get(row);
        if (t.getStatus() == Status.COMPLETED) {
            JOptionPane.showMessageDialog(this, "Task is already completed."); return;
        }
        try { taskService.completeTask(t.getId()); refresh(); onChanged.run(); }
        catch (SQLException e) { showErr(e); }
    }

    private void deleteTask(int row) {
        if (row < 0 || row >= currentTasks.size()) return;
        Task t = currentTasks.get(row);
        int c = JOptionPane.showConfirmDialog(this,
            "Delete \"" + t.getTitle() + "\"?\nThis cannot be undone.",
            "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
        if (c != JOptionPane.YES_OPTION) return;
        try { taskService.deleteTask(t.getId()); refresh(); onChanged.run(); }
        catch (SQLException e) { showErr(e); }
    }

    // ── Exports ───────────────────────────────────────────────────────
    private void exportCsv() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save as CSV");
        fc.setSelectedFile(new File("tasks.csv"));
        fc.setFileFilter(new FileNameExtensionFilter("CSV files", "csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().endsWith(".csv")) f = new File(f.getPath() + ".csv");
        try {
            taskService.exportToCsv(currentTasks, f);
            JOptionPane.showMessageDialog(this,
                "Exported " + currentTasks.size() + " tasks to:\n" + f.getAbsolutePath(),
                "Export Complete", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) { showErr(ex); }
    }

    private void exportReport() {
        JFileChooser fc = new JFileChooser();
        fc.setDialogTitle("Save Task Report");
        fc.setSelectedFile(new File("task_report.txt"));
        fc.setFileFilter(new FileNameExtensionFilter("Text files", "txt"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        File f = fc.getSelectedFile();
        if (!f.getName().endsWith(".txt")) f = new File(f.getPath() + ".txt");
        try {
            taskService.exportToTextReport(currentTasks, f);
            JOptionPane.showMessageDialog(this,
                "Report saved to:\n" + f.getAbsolutePath() +
                "\n\nTip: Open in any text editor, then File → Print → Save as PDF.",
                "Report Saved", JOptionPane.INFORMATION_MESSAGE);
        } catch (Exception ex) { showErr(ex); }
    }

    private void showErr(Exception e) {
        JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ── Helpers ───────────────────────────────────────────────────────
    private JButton tintBtn(String text, Color tint) {
        JButton b = new JButton(text) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int al = getModel().isRollover() ? 75 : 45;
                g2.setColor(new Color(tint.getRed(), tint.getGreen(), tint.getBlue(), al));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), getHeight(), Theme.RADIUS, Theme.RADIUS));
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        b.setForeground(tint); b.setFont(Theme.FONT_BODY);
        b.setContentAreaFilled(false); b.setFocusPainted(false); b.setBorderPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        Dimension d = b.getPreferredSize(); b.setPreferredSize(new Dimension(d.width + 20, 34));
        return b;
    }

    private JLabel lbl(String t) {
        JLabel l = new JLabel(t); l.setFont(Theme.FONT_BODY); l.setForeground(Theme.TEXT_MUTED); return l;
    }

    // ═══════════════════════════════════════════════════════════════════
    // Action renderer — "Done" | "Edit" | "Delete" buttons
    // ═══════════════════════════════════════════════════════════════════
    private class ActionRenderer implements TableCellRenderer {
        public Component getTableCellRendererComponent(
                JTable t, Object v, boolean sel, boolean foc, int row, int col) {
            int hRow = hoverRow();
            int hCol = hoverCol();
            int hx   = hoverX();
            Color bg = rowBg(row, sel, hRow);
            final Color fbg = bg;
            return new JComponent() {
                { setOpaque(true); }
                @Override public Color getBackground() { return fbg; }
                @Override protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    g2.setColor(fbg); g2.fillRect(0, 0, getWidth(), getHeight());
                    int cy = getHeight()/2, by = cy - BTN_H/2;

                    // Determine which button is hovered (only in action col)
                    boolean inActionCol = (row == hRow && col == hCol);
                    boolean hoverDone   = inActionCol && hx >= X_DONE   && hx <= X_DONE   + BTN_W;
                    boolean hoverEdit   = inActionCol && hx >= X_EDIT   && hx <= X_EDIT   + BTN_W;
                    boolean hoverDel    = inActionCol && hx >= X_DELETE && hx <= X_DELETE + BTN_W;

                    drawBtn(g2, "Done",   X_DONE,   by, BTN_W, BTN_H,
                        Theme.SUCCESS, new Color(40,168,60), hoverDone);
                    drawBtn(g2, "Edit",   X_EDIT,   by, BTN_W, BTN_H,
                        Theme.ACCENT,  Theme.ACCENT_HOVER,   hoverEdit);
                    drawBtn(g2, "Delete", X_DELETE, by, BTN_W, BTN_H,
                        Theme.DANGER,  new Color(235,65,65), hoverDel);

                    g2.dispose();
                }
            };
        }

        private void drawBtn(Graphics2D g2, String label, int bx, int by,
                             int bw, int bh, Color base, Color hover, boolean isHov) {
            g2.setColor(isHov ? hover : base);
            g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh, 6, 6));
            // top gloss
            g2.setColor(new Color(255, 255, 255, isHov ? 30 : 18));
            g2.fill(new RoundRectangle2D.Float(bx, by, bw, bh/2f, 6, 6));
            // label
            g2.setColor(Color.WHITE); g2.setFont(new Font("Segoe UI", Font.BOLD, 11));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(label, bx + (bw - fm.stringWidth(label))/2,
                by + (bh + fm.getAscent() - fm.getDescent())/2);
        }

        private int hoverRow() {
            Object o = table.getClientProperty("hoverRow");
            return o instanceof Integer ? (Integer) o : -1;
        }
        private int hoverCol() {
            Object o = table.getClientProperty("hoverCol");
            return o instanceof Integer ? (Integer) o : -1;
        }
        private int hoverX() {
            Object o = table.getClientProperty("hoverX");
            if (!(o instanceof Integer)) return -1;
            int col = hoverCol();
            if (col < 0) return -1;
            // subtract cell start x
            Rectangle cell = table.getCellRect(hoverRow(), col, true);
            return (Integer)o - cell.x;
        }
    }

    private Color rowBg(int row, boolean sel, int hRow) {
        Task t = row < currentTasks.size() ? currentTasks.get(row) : null;
        if (sel)       return Theme.BG_SELECTED;
        if (row==hRow) return Theme.BG_HOVER;
        if (t!=null && t.isOverdue()) return new Color(215,50,50,10);
        return row % 2 == 0 ? Theme.BG_CONTENT : Theme.BG_ROW_ALT;
    }

    // ═══════════════════════════════════════════════════════════════════
    // Cell renderer
    // ═══════════════════════════════════════════════════════════════════
    private class TaskCellRenderer extends DefaultTableCellRenderer {
        @Override public Component getTableCellRendererComponent(
                JTable t, Object val, boolean sel, boolean foc, int row, int col) {
            super.getTableCellRendererComponent(t, val, sel, foc, row, col);
            Task task = row < currentTasks.size() ? currentTasks.get(row) : null;
            int hRow = table.getClientProperty("hoverRow") instanceof Integer
                ? (Integer) table.getClientProperty("hoverRow") : -1;
            Color bg = rowBg(row, sel, hRow);
            setBackground(bg); setOpaque(true);
            setBorder(BorderFactory.createEmptyBorder(0, col == 0 ? 14 : 10, 0, 10));

            // Row #
            if (col == 0) { setFont(Theme.FONT_SMALL); setForeground(Theme.TEXT_MUTED);
                setVerticalAlignment(CENTER); return this; }

            // Status badge — pill, vertically + horizontally centred
            if (col == 4) {
                String s = val != null ? val.toString() : "";
                JLabel pill = Theme.badge(
                    "COMPLETED".equals(s) ? "✓  Completed" : "●  Pending",
                    "COMPLETED".equals(s) ? Theme.STATUS_DONE_FG   : Theme.STATUS_PENDING_FG,
                    "COMPLETED".equals(s) ? Theme.STATUS_DONE_BG   : Theme.STATUS_PENDING_BG);
                return centeredPill(pill, bg);
            }

            // Priority badge — pill, vertically + horizontally centred
            if (col == 3) {
                String p = val != null ? val.toString() : "";
                Color fg, pbg; String label;
                switch (p) {
                    case "HIGH":   fg=Theme.PRIORITY_HIGH_FG; pbg=Theme.PRIORITY_HIGH_BG; label="↑  High";   break;
                    case "MEDIUM": fg=Theme.PRIORITY_MED_FG;  pbg=Theme.PRIORITY_MED_BG;  label="–  Medium"; break;
                    default:       fg=Theme.PRIORITY_LOW_FG;  pbg=Theme.PRIORITY_LOW_BG;  label="↓  Low";    break;
                }
                JLabel pill = Theme.badge(label, fg, pbg);
                return centeredPill(pill, bg);
            }

            // Category dot — vertically centred
            if (col == 2 && task != null && task.getCategory() != null) {
                JLabel dot = new JLabel("●");
                dot.setFont(new Font("Segoe UI", Font.PLAIN, 10));
                dot.setForeground(task.getCategory().getColor());
                JLabel txt = new JLabel(task.getCategory().getName());
                txt.setFont(Theme.FONT_BODY); txt.setForeground(Theme.TEXT_SECONDARY);
                JPanel inner = new JPanel(new FlowLayout(FlowLayout.LEFT, 5, 0));
                inner.setOpaque(false); inner.add(dot); inner.add(txt);
                return centeredPill(inner, bg);
            }

            // Progress bar
            if (col == 6) {
                if ("—".equals(val)) { setForeground(Theme.TEXT_DISABLED); return this; }
                JPanel p = new JPanel(new BorderLayout(4, 0));
                p.setBackground(bg); p.setBorder(BorderFactory.createEmptyBorder(14,10,14,10));
                int pct = 0;
                try { pct = Integer.parseInt(val.toString().replace("%","")); } catch (Exception ignored) {}
                final int fp = pct;
                JProgressBar pb = new JProgressBar(0, 100) {
                    @Override protected void paintComponent(Graphics g) {
                        Graphics2D g2=(Graphics2D)g.create();
                        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                        g2.setColor(Theme.BG_INPUT);
                        g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),getHeight(),getHeight()));
                        int fw=(int)(getWidth()*getValue()/100.0);
                        if(fw>0){g2.setColor(Theme.SUCCESS_FG);
                            g2.fill(new RoundRectangle2D.Float(0,0,fw,getHeight(),getHeight(),getHeight()));}
                        g2.dispose();
                    }
                };
                pb.setValue(pct); pb.setOpaque(false); pb.setBorderPainted(false);
                pb.setPreferredSize(new Dimension(0, 7));
                JLabel pl = new JLabel(val.toString());
                pl.setFont(Theme.FONT_SMALL); pl.setForeground(Theme.TEXT_MUTED);
                p.add(pb, BorderLayout.CENTER); p.add(pl, BorderLayout.EAST); return p;
            }

            // Title and other text cells
            setFont(col == 1 ? Theme.FONT_TASK : Theme.FONT_BODY);
            setVerticalAlignment(CENTER);
            if (col == 1 && task != null) {
                if (task.getStatus() == Status.COMPLETED) {
                    setForeground(Theme.TEXT_DISABLED);
                    setText("<html><strike>" + val + "</strike></html>");
                } else if (task.isOverdue()) { setForeground(Theme.DANGER_FG); }
                else { setForeground(Theme.TEXT_PRIMARY); }
            } else {
                setForeground(col == 5 && task != null && task.isOverdue()
                    ? Theme.DANGER_FG : Theme.TEXT_SECONDARY);
            }
            return this;
        }
    }

    /** Wraps a component in a panel that centres it both horizontally and vertically. */
    private static JPanel centeredPill(Component c, Color bg) {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBackground(bg);
        p.add(c);
        return p;
    }

    private static class HeaderRenderer implements TableCellRenderer {
        public Component getTableCellRendererComponent(
                JTable t, Object val, boolean s, boolean f, int r, int c) {
            JLabel lbl = new JLabel("  " + val) {
                @Override protected void paintComponent(Graphics g) {
                    g.setColor(Theme.BG_CARD); g.fillRect(0, 0, getWidth(), getHeight());
                    super.paintComponent(g);
                }
            };
            lbl.setFont(Theme.FONT_LABEL); lbl.setForeground(Theme.TEXT_MUTED);
            lbl.setOpaque(false);
            lbl.setBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER));
            return lbl;
        }
    }
}