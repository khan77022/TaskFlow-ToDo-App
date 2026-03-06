package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.sql.SQLException;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;

import model.Category;
import service.TaskService;

public class CategoryPanel extends JPanel {

    private final TaskService taskService;
    private final Runnable    onChanged;
    private JPanel            listArea;

    public CategoryPanel(TaskService taskService, Runnable onChanged) {
        this.taskService = taskService;
        this.onChanged   = onChanged;
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));
        buildUI();
    }

    private void buildUI() {
        // ── Header ────────────────────────────────────────────────────
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD_LG, 0));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);

        JLabel title = new JLabel("Categories");
        title.setFont(Theme.FONT_TITLE);
        title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Organize and track your task categories");
        subtitle.setFont(Theme.FONT_BODY);
        subtitle.setForeground(Theme.TEXT_MUTED);
        titleStack.add(title);
        titleStack.add(Box.createVerticalStrut(3));
        titleStack.add(subtitle);

        JButton addBtn = Theme.primaryButton("+  New Category");
        addBtn.addActionListener(e -> showAddDialog());

        JPanel headerRight = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        headerRight.setOpaque(false);
        headerRight.add(addBtn);

        header.add(titleStack,  BorderLayout.WEST);
        header.add(headerRight, BorderLayout.EAST);
        add(header, BorderLayout.NORTH);

        // ── Cards grid ────────────────────────────────────────────────
        listArea = new JPanel(new GridLayout(0, 3, Theme.PAD, Theme.PAD));
        listArea.setOpaque(false);
        listArea.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD_LG, 0));

        JScrollPane scroll = new JScrollPane(listArea);
        scroll.setBorder(BorderFactory.createEmptyBorder());
        scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    public void refresh() {
        try {
            List<Category> cats = taskService.getAllCategories();
            listArea.removeAll();
            for (Category c : cats) {
                listArea.add(buildCard(c));
            }
            // Fill empty slots so grid looks neat
            int rem = cats.size() % 3;
            if (rem != 0) for (int i = 0; i < 3-rem; i++) listArea.add(new JPanel() {{ setOpaque(false); }});
            listArea.revalidate();
            listArea.repaint();
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    private JPanel buildCard(Category cat) {
        // Try to get task count for this category
        int[] taskCount = {0};
        int[] doneCount = {0};
        try {
            var tasks = taskService.getAllTasks();
            taskCount[0] = (int) tasks.stream().filter(t -> t.getCategory() != null && cat.getName().equals(t.getCategory().getName())).count();
            doneCount[0] = (int) tasks.stream().filter(t -> t.getCategory() != null && cat.getName().equals(t.getCategory().getName())
                && t.getStatus() == model.Status.COMPLETED).count();
        } catch (Exception ignored) {}

        final int total = taskCount[0], done = doneCount[0];
        final float pct = total > 0 ? (float) done / total : 0f;

        boolean[] hovered = {false};

        JPanel card = new JPanel(new BorderLayout(0, 0)) {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                // Shadow (deeper on hover = elevation effect)
                int shadowA = hovered[0] ? 80 : 45;
                int shadowY = hovered[0] ? 5 : 3;
                g2.setColor(new Color(0, 0, 0, shadowA));
                g2.fill(new RoundRectangle2D.Float(2, shadowY, getWidth()-4, getHeight()-2, Theme.RADIUS_LG, Theme.RADIUS_LG));

                // Card body
                g2.setColor(hovered[0] ? Theme.BG_CARD2 : Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth()-2, getHeight()-3, Theme.RADIUS_LG, Theme.RADIUS_LG));

                // Colored top accent gradient
                Color catColor = cat.getColor();
                g2.setPaint(new GradientPaint(0, 0, catColor, getWidth()-2, 0,
                    Theme.alpha(catColor, 150)));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth()-2, 5, 5, 5));

                // Subtle tint
                g2.setColor(Theme.alpha(catColor, hovered[0] ? 18 : 10));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth()-2, getHeight()-3, Theme.RADIUS_LG, Theme.RADIUS_LG));

                // Border (accent-colored on hover)
                g2.setColor(hovered[0] ? Theme.alpha(catColor, 100) : Theme.alpha(Theme.BORDER, 100));
                g2.setStroke(new BasicStroke(hovered[0] ? 1f : 0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f, 0.5f, getWidth()-3, getHeight()-4, Theme.RADIUS_LG, Theme.RADIUS_LG));

                g2.dispose();
            }
        };
        card.setOpaque(false);
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD, Theme.PAD_LG));
        card.setPreferredSize(new Dimension(0, 148));
        card.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));

        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { hovered[0] = true; card.repaint(); }
            public void mouseExited(MouseEvent e)  { hovered[0] = false; card.repaint(); }
        });

        // ── Top row: color badge + name ───────────────────────────────
        JPanel topRow = new JPanel(new BorderLayout(10, 0));
        topRow.setOpaque(false);

        JPanel colorDot = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(cat.getColor());
                g2.fillOval(2, 2, getWidth()-4, getHeight()-4);
                g2.setColor(Theme.alpha(cat.getColor(), 60));
                g2.setStroke(new BasicStroke(1.5f));
                g2.drawOval(0, 0, getWidth()-1, getHeight()-1);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(14, 14); }
        };
        colorDot.setOpaque(false);

        JPanel dotWrapper = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 4));
        dotWrapper.setOpaque(false); dotWrapper.add(colorDot);

        JLabel name = new JLabel(cat.getName());
        name.setFont(Theme.FONT_H2); name.setForeground(Theme.TEXT_PRIMARY);

        topRow.add(dotWrapper, BorderLayout.WEST);
        topRow.add(name, BorderLayout.CENTER);

        // ── Stats row ─────────────────────────────────────────────────
        JPanel statsRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        statsRow.setOpaque(false);
        statsRow.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        JLabel countLabel = new JLabel(total + " task" + (total == 1 ? "" : "s"));
        countLabel.setFont(Theme.FONT_SMALL); countLabel.setForeground(Theme.TEXT_MUTED);

        if (total > 0) {
            JLabel sep = new JLabel("  ·  "); sep.setForeground(Theme.TEXT_MUTED); sep.setFont(Theme.FONT_SMALL);
            JLabel doneLabel = new JLabel(done + " done");
            doneLabel.setFont(Theme.FONT_SMALL); doneLabel.setForeground(Theme.SUCCESS_FG);
            statsRow.add(countLabel); statsRow.add(sep); statsRow.add(doneLabel);
        } else {
            statsRow.add(countLabel);
        }

        // ── Progress bar ──────────────────────────────────────────────
        JPanel progressSection = new JPanel();
        progressSection.setLayout(new BoxLayout(progressSection, BoxLayout.Y_AXIS));
        progressSection.setOpaque(false);
        progressSection.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JPanel pBar = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                int h = getHeight();
                g2.setColor(Theme.alpha(cat.getColor(), 22));
                g2.fill(new RoundRectangle2D.Float(0, 0, getWidth(), h, h, h));
                int fw = (int)(getWidth() * pct);
                if (fw > 0) {
                    g2.setPaint(new GradientPaint(0,0,cat.getColor(),fw,0,Theme.alpha(cat.getColor(), 180)));
                    g2.fill(new RoundRectangle2D.Float(0, 0, fw, h, h, h));
                    g2.setColor(new Color(255,255,255,40));
                    g2.fill(new RoundRectangle2D.Float(0, 0, fw, h/2f, h/2f, h/2f));
                }
                g2.dispose();
            }
            @Override public Dimension getPreferredSize() { return new Dimension(0, 7); }
        };
        pBar.setOpaque(false);
        pBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 7));

        JPanel pctRow = new JPanel(new BorderLayout());
        pctRow.setOpaque(false);
        pctRow.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        JLabel pctLbl = new JLabel(Math.round(pct * 100) + "% complete");
        pctLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        pctLbl.setForeground(Theme.TEXT_MUTED);
        pctRow.add(pctLbl, BorderLayout.WEST);

        progressSection.add(pBar);
        progressSection.add(pctRow);

        // ── Action buttons ────────────────────────────────────────────
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
        actions.setOpaque(false);
        actions.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));

        JButton colorBtn = makeIconButton("⬤", cat.getColor());
        colorBtn.setToolTipText("Change color");
        colorBtn.addActionListener(e -> showColorPicker(cat));

        JButton delBtn = makeIconButton("✕", Theme.DANGER_FG);
        delBtn.setToolTipText("Delete category");
        delBtn.addActionListener(e -> {
            int c = JOptionPane.showConfirmDialog(this,
                "Delete category \"" + cat.getName() + "\"?\nTasks will have their category cleared.",
                "Confirm Delete", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE);
            if (c == JOptionPane.YES_OPTION) {
                try { taskService.deleteCategory(cat.getId()); refresh(); onChanged.run(); }
                catch (SQLException ex) {
                    JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        actions.add(colorBtn);
        actions.add(delBtn);

        // ── Content layout ────────────────────────────────────────────
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setOpaque(false);
        content.add(topRow);
        content.add(statsRow);
        content.add(progressSection);
        content.add(actions);

        card.add(content, BorderLayout.CENTER);
        return card;
    }

    private JButton makeIconButton(String icon, Color color) {
        JButton b = new JButton(icon) {
            private boolean hov = false;
            {
                addMouseListener(new MouseAdapter() {
                    public void mouseEntered(MouseEvent e) { hov = true; repaint(); }
                    public void mouseExited(MouseEvent e)  { hov = false; repaint(); }
                });
            }
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (hov) {
                    g2.setColor(Theme.alpha(color, 25));
                    g2.fill(new RoundRectangle2D.Float(0,0,getWidth(),getHeight(),6,6));
                }
                g2.dispose(); super.paintComponent(g);
            }
            @Override protected void paintBorder(Graphics g) {}
        };
        b.setFont(new Font("Segoe UI", Font.PLAIN, 13));
        b.setForeground(color);
        b.setContentAreaFilled(false); b.setOpaque(false);
        b.setBorderPainted(false); b.setFocusPainted(false);
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setPreferredSize(new Dimension(28, 24));
        return b;
    }

    private void showColorPicker(Category cat) {
        String[] presets = {"#4F8CFF","#48D264","#FFC434","#B496FF","#FF6458","#48DAC8","#FF9632"};
        JComboBox<String> colorBox = Theme.styledCombo(presets);
        colorBox.setSelectedItem(cat.getColorCode());
        JPanel form = new JPanel(new GridLayout(0, 1, 0, 8));
        form.setBackground(Theme.BG_CARD);
        form.add(new JLabel("Select color:") {{ setForeground(Theme.TEXT_SECONDARY); setFont(Theme.FONT_BODY); }});
        form.add(colorBox);
        int result = JOptionPane.showConfirmDialog(this, form, "Change Color",
            JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (result == JOptionPane.OK_OPTION) {
            try {
                taskService.updateCategoryColor(cat.getId(), (String)colorBox.getSelectedItem());
                refresh(); onChanged.run();
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void showAddDialog() {
        JTextField nameField = Theme.styledField(null);
        nameField.setPreferredSize(new Dimension(280, 38));

        String[] presets = {"#4F8CFF","#48D264","#FFC434","#B496FF","#FF6458","#48DAC8","#FF9632"};
        JComboBox<String> colorBox = Theme.styledCombo(presets);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 10));
        form.setBackground(Theme.BG_CARD);
        form.setBorder(BorderFactory.createEmptyBorder(4, 0, 4, 0));
        form.add(new JLabel("Category Name:") {{ setForeground(Theme.TEXT_SECONDARY); setFont(Theme.FONT_BODY); }});
        form.add(nameField);
        form.add(new JLabel("Color:") {{ setForeground(Theme.TEXT_SECONDARY); setFont(Theme.FONT_BODY); }});
        form.add(colorBox);

        int result = JOptionPane.showConfirmDialog(
            this, form, "New Category", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);

        if (result == JOptionPane.OK_OPTION) {
            String n = nameField.getText().trim();
            String color = (String) colorBox.getSelectedItem();
            if (n.isEmpty()) { JOptionPane.showMessageDialog(this, "Name is required."); return; }
            try { taskService.addCategory(n, color); refresh(); onChanged.run(); }
            catch (SQLException e) {
                JOptionPane.showMessageDialog(this, e.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }
}