package ui;

import model.*;
import service.TaskService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.sql.SQLException;
import java.util.List;

public class SubtaskDialog extends JDialog {

    private final Task        task;
    private final TaskService taskService;
    private final Runnable    onChanged;
    private JPanel            subtaskListPanel;

    public SubtaskDialog(Window owner, Task task, TaskService taskService, Runnable onChanged) {
        super(owner, "Subtasks — " + task.getTitle(), ModalityType.APPLICATION_MODAL);
        this.task        = task;
        this.taskService = taskService;
        this.onChanged   = onChanged;
        setSize(460, 500);
        setLocationRelativeTo(owner);
        setUndecorated(true);
        setBackground(new Color(0, 0, 0, 0));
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

        // Header
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(18, 22, 14, 22));

        JPanel titleBlock = new JPanel();
        titleBlock.setOpaque(false);
        titleBlock.setLayout(new BoxLayout(titleBlock, BoxLayout.Y_AXIS));
        JLabel taskTitle = new JLabel(task.getTitle());
        taskTitle.setFont(Theme.FONT_H1);
        taskTitle.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Double-click any task row to manage subtasks");
        subtitle.setFont(Theme.FONT_SMALL);
        subtitle.setForeground(Theme.TEXT_MUTED);
        titleBlock.add(taskTitle);
        titleBlock.add(Theme.vgap(2));
        titleBlock.add(subtitle);

        JLabel closeBtn = new JLabel("✕");
        closeBtn.setFont(new Font("Segoe UI", Font.PLAIN, 16));
        closeBtn.setForeground(Theme.TEXT_MUTED);
        closeBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        closeBtn.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) { dispose(); }
            public void mouseEntered(MouseEvent e) { closeBtn.setForeground(Theme.DANGER_FG); }
            public void mouseExited (MouseEvent e) { closeBtn.setForeground(Theme.TEXT_MUTED); }
        });

        header.add(titleBlock, BorderLayout.WEST);
        header.add(closeBtn,   BorderLayout.EAST);

        // Progress
        int prog = task.getSubtaskProgress();
        JPanel progressRow = new JPanel(new BorderLayout(8, 0));
        progressRow.setOpaque(false);
        progressRow.setBorder(BorderFactory.createEmptyBorder(0, 22, 10, 22));
        JProgressBar pb = new JProgressBar(0, 100) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.BG_INPUT);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),getHeight(),getHeight()));
                int fw = (int)(getWidth()*getValue()/100.0);
                if (fw > 0) {
                    g2.setPaint(new GradientPaint(0,0,Theme.ACCENT,fw,0,Theme.SUCCESS_FG));
                    g2.fill(new RoundRectangle2D.Float(0,0,fw,getHeight(),getHeight(),getHeight()));
                }
                g2.dispose();
            }
        };
        pb.setValue(prog);
        pb.setOpaque(false);
        pb.setBorderPainted(false);
        pb.setPreferredSize(new Dimension(0, 10));
        JLabel pctLbl = new JLabel(prog + "%");
        pctLbl.setFont(Theme.FONT_SMALL);
        pctLbl.setForeground(Theme.TEXT_MUTED);
        progressRow.add(pb,     BorderLayout.CENTER);
        progressRow.add(pctLbl, BorderLayout.EAST);

        JSeparator sep = new JSeparator();
        sep.setForeground(Theme.BORDER);
        sep.setBackground(Theme.BORDER);

        // Subtask list
        subtaskListPanel = new JPanel();
        subtaskListPanel.setLayout(new BoxLayout(subtaskListPanel, BoxLayout.Y_AXIS));
        subtaskListPanel.setOpaque(false);
        subtaskListPanel.setBorder(BorderFactory.createEmptyBorder(8, 22, 8, 22));
        renderSubtasks();

        JScrollPane scroll = new JScrollPane(subtaskListPanel);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);

        // Add subtask bar
        JPanel addBar = new JPanel(new BorderLayout(8, 0));
        addBar.setOpaque(false);
        addBar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.BORDER),
            BorderFactory.createEmptyBorder(12, 22, 16, 22)));

        JTextField addField = Theme.styledField(null);
        addField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        addField.setToolTipText("Subtask title");

        JButton addBtn = Theme.primaryButton("Add");
        addBtn.setPreferredSize(new Dimension(70, 34));
        addBtn.addActionListener(e -> addSubtask(addField.getText().trim(), addField));
        addField.addActionListener(e -> addSubtask(addField.getText().trim(), addField));

        addBar.add(addField, BorderLayout.CENTER);
        addBar.add(addBtn,   BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(header,      BorderLayout.NORTH);
        top.add(progressRow, BorderLayout.CENTER);
        top.add(sep,         BorderLayout.SOUTH);

        root.add(top,    BorderLayout.NORTH);
        root.add(scroll, BorderLayout.CENTER);
        root.add(addBar, BorderLayout.SOUTH);

        setContentPane(root);
    }

    private void renderSubtasks() {
        subtaskListPanel.removeAll();
        List<SubTask> subs = task.getSubtasks();
        if (subs.isEmpty()) {
            JLabel empty = new JLabel("No subtasks yet. Add one below.");
            empty.setFont(Theme.FONT_BODY);
            empty.setForeground(Theme.TEXT_MUTED);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            subtaskListPanel.add(empty);
        } else {
            for (SubTask sub : subs) {
                subtaskListPanel.add(buildSubtaskRow(sub));
                subtaskListPanel.add(Theme.vgap(4));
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
            BorderFactory.createEmptyBorder(6, 0, 6, 0)));

        JCheckBox check = new JCheckBox();
        check.setSelected(sub.isCompleted());
        check.setOpaque(false);
        check.setFocusPainted(false);
        check.addActionListener(e -> {
            try {
                taskService.completeSubtask(sub.getId());
                sub.setStatus(Status.COMPLETED);
                onChanged.run();
                renderSubtasks();
            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage());
            }
        });

        JLabel title = new JLabel(sub.getTitle());
        title.setFont(Theme.FONT_BODY);
        title.setForeground(sub.isCompleted() ? Theme.TEXT_MUTED : Theme.TEXT_SECONDARY);
        if (sub.isCompleted())
            title.setText("<html><strike>" + sub.getTitle() + "</strike></html>");

        JLabel del = new JLabel("✕");
        del.setFont(Theme.FONT_SMALL);
        del.setForeground(Theme.TEXT_DISABLED);
        del.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        del.addMouseListener(new MouseAdapter() {
            public void mouseClicked(MouseEvent e) {
                try {
                    taskService.deleteSubtask(sub.getId());
                    task.getSubtasks().remove(sub);
                    onChanged.run();
                    renderSubtasks();
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(SubtaskDialog.this, ex.getMessage());
                }
            }
            public void mouseEntered(MouseEvent e) { del.setForeground(Theme.DANGER_FG); }
            public void mouseExited (MouseEvent e) { del.setForeground(Theme.TEXT_DISABLED); }
        });

        row.add(check, BorderLayout.WEST);
        row.add(title, BorderLayout.CENTER);
        row.add(del,   BorderLayout.EAST);
        return row;
    }

    private void addSubtask(String title, JTextField field) {
        if (title.isBlank()) return;
        try {
            SubTask sub = taskService.addSubtask(task.getId(), title);
            task.getSubtasks().add(sub);
            field.setText("");
            onChanged.run();
            renderSubtasks();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(this, e.getMessage());
        }
    }
}
