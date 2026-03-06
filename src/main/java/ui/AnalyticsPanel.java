package ui;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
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
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import model.Priority;
import model.Status;
import model.Task;
import service.AnalyticsService;
import service.TaskService;

public class AnalyticsPanel extends JPanel {

    private final TaskService      taskService;
    private final AnalyticsService analytics = new AnalyticsService();

    private JLabel   lblTotal, lblCompleted, lblPending, lblOverdue, lblScore;
    private PieChart pieChart;
    private BarChart barChart;
    private TrendBar trendBar;

    public AnalyticsPanel(TaskService taskService) {
        this.taskService = taskService;
        setOpaque(false);
        setLayout(new BorderLayout(0, 0));
        setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));
        buildUI();
    }

    private void buildUI() {
        // ── Page header ───────────────────────────────────────────────
        JPanel titleRow = new JPanel(new BorderLayout());
        titleRow.setOpaque(false);
        titleRow.setBorder(BorderFactory.createEmptyBorder(0, 0, Theme.PAD_LG, 0));

        JPanel titleStack = new JPanel();
        titleStack.setLayout(new BoxLayout(titleStack, BoxLayout.Y_AXIS));
        titleStack.setOpaque(false);
        JLabel title = new JLabel("Analytics");
        title.setFont(Theme.FONT_TITLE); title.setForeground(Theme.TEXT_PRIMARY);
        JLabel subtitle = new JLabel("Performance metrics and task insights");
        subtitle.setFont(Theme.FONT_BODY); subtitle.setForeground(Theme.TEXT_MUTED);
        titleStack.add(title); titleStack.add(Box.createVerticalStrut(3)); titleStack.add(subtitle);
        titleRow.add(titleStack, BorderLayout.WEST);
        add(titleRow, BorderLayout.NORTH);

        JPanel center = new JPanel();
        center.setLayout(new BoxLayout(center, BoxLayout.Y_AXIS));
        center.setOpaque(false);

        // ── Stat cards ─────────────────────────────────────────────────
        JPanel statsRow = new JPanel(new GridLayout(1, 5, Theme.PAD_SM + 4, 0));
        statsRow.setOpaque(false);
        statsRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 116));
        statsRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        lblTotal=bn("0"); lblCompleted=bn("0"); lblPending=bn("0"); lblOverdue=bn("0"); lblScore=bn("0%");
        statsRow.add(statCard("Total",       lblTotal,     Theme.ACCENT_LIGHT, Theme.ACCENT_DIM,  "📋", Theme.ACCENT));
        statsRow.add(statCard("Completed",   lblCompleted, Theme.SUCCESS_FG,   Theme.SUCCESS_DIM, "✓",  Theme.SUCCESS));
        statsRow.add(statCard("Pending",     lblPending,   Theme.WARNING_FG,   Theme.WARNING_DIM, "⏳", Theme.WARNING));
        statsRow.add(statCard("Overdue",     lblOverdue,   Theme.DANGER_FG,    Theme.DANGER_DIM,  "⚠",  Theme.DANGER));
        statsRow.add(statCard("Score",       lblScore,     Theme.PURPLE_FG,    Theme.PURPLE_DIM,  "⚡", Theme.PURPLE));
        center.add(statsRow); center.add(Theme.vgap(Theme.PAD));

        // ── Priority completion trend ──────────────────────────────────
        JPanel trendCard = buildSectionCard("Completion Rate by Priority",
            "Breakdown of completed vs total tasks per priority level");
        trendCard.setMaximumSize(new Dimension(Integer.MAX_VALUE, 100));
        trendCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        trendBar = new TrendBar();
        trendCard.add(trendBar, BorderLayout.CENTER);
        center.add(trendCard); center.add(Theme.vgap(Theme.PAD));

        // ── Charts row ────────────────────────────────────────────────
        JPanel chartsRow = new JPanel(new GridLayout(1, 2, Theme.PAD, 0));
        chartsRow.setOpaque(false);
        chartsRow.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel pieCard = buildSectionCard("Category Distribution", "Tasks grouped by category");
        pieChart = new PieChart();
        pieCard.add(pieChart, BorderLayout.CENTER);

        JPanel barCard = buildSectionCard("Priority Breakdown", "Volume of tasks per priority");
        barChart = new BarChart();
        barCard.add(barChart, BorderLayout.CENTER);

        chartsRow.add(pieCard); chartsRow.add(barCard);
        center.add(chartsRow);

        JScrollPane scroll = new JScrollPane(center);
        scroll.setBorder(BorderFactory.createEmptyBorder()); scroll.setOpaque(false);
        scroll.getViewport().setOpaque(false);
        scroll.getVerticalScrollBar().setUnitIncrement(16);
        add(scroll, BorderLayout.CENTER);
    }

    /** Creates a card with title row already set up, returns it for adding content */
    private JPanel buildSectionCard(String title, String subtitle) {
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
        card.setLayout(new BorderLayout(0, 10));
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG, Theme.PAD_LG));

        JPanel hdr = new JPanel(new BorderLayout(0, 2));
        hdr.setOpaque(false);
        JLabel t = new JLabel(title); t.setFont(Theme.FONT_H2); t.setForeground(Theme.TEXT_PRIMARY);
        JLabel s = new JLabel(subtitle); s.setFont(Theme.FONT_SMALL); s.setForeground(Theme.TEXT_MUTED);
        JPanel stack = new JPanel(); stack.setLayout(new BoxLayout(stack, BoxLayout.Y_AXIS)); stack.setOpaque(false);
        stack.add(t); stack.add(s);
        hdr.add(stack, BorderLayout.WEST);
        card.add(hdr, BorderLayout.NORTH);
        return card;
    }

    public void refresh() {
        try {
            List<Task> tasks = taskService.getAllTasks();
            lblTotal    .setText(String.valueOf(analytics.getTotalCount(tasks)));
            lblCompleted.setText(String.valueOf(analytics.getCompletedCount(tasks)));
            lblPending  .setText(String.valueOf(analytics.getPendingCount(tasks)));
            lblOverdue  .setText(String.valueOf(analytics.getOverdueCount(tasks)));
            lblOverdue  .setForeground(analytics.getOverdueCount(tasks) > 0 ? Theme.DANGER_FG : Theme.SUCCESS_FG);
            int score = analytics.getProductivityScore(tasks);
            lblScore.setText(score + "%");
            lblScore.setForeground(score >= 70 ? Theme.SUCCESS_FG : score >= 40 ? Theme.WARNING_FG : Theme.DANGER_FG);
            pieChart.setData(analytics.getCategoryDistribution(tasks));
            barChart.setData(analytics.getPriorityDistribution(tasks));
            trendBar.setData(tasks);
        } catch (SQLException e) { e.printStackTrace(); }
    }

    private JLabel bn(String v) {
        JLabel l = new JLabel(v);
        l.setFont(new Font("Segoe UI", Font.BOLD, 28));
        l.setForeground(Theme.TEXT_PRIMARY);
        return l;
    }

    // ── Stat card (same style as Dashboard) ───────────────────────────
    private JPanel statCard(String label, JLabel val, Color fg, Color dimBg, String icon, Color gradColor) {
        boolean[] hov = {false};
        JPanel card = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(new Color(0,0,0, hov[0] ? 70 : 45));
                g2.fill(new RoundRectangle2D.Float(2,hov[0]?4:3,getWidth()-4,getHeight()-2,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(hov[0] ? Theme.BG_CARD2 : Theme.BG_CARD);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-3,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.setColor(dimBg);
                g2.fill(new RoundRectangle2D.Float(0,0,getWidth()-2,getHeight()-3,Theme.RADIUS_LG,Theme.RADIUS_LG));
                int cr = 48;
                g2.setPaint(new RadialGradientPaint(new Point(getWidth()-20,-8),cr,
                    new float[]{0f,1f},new Color[]{Theme.alpha(gradColor,hov[0]?80:55),Theme.alpha(gradColor,0)}));
                g2.fillOval(getWidth()-20-cr,-8-cr,cr*2,cr*2);
                g2.setPaint(new GradientPaint(0,getHeight()-3,gradColor,getWidth()-2,getHeight()-3,Theme.alpha(gradColor,0)));
                g2.fill(new RoundRectangle2D.Float(0,getHeight()-6,getWidth()-2,4,3,3));
                g2.setColor(hov[0] ? Theme.alpha(gradColor,80) : Theme.alpha(Theme.BORDER,120));
                g2.setStroke(new BasicStroke(hov[0]?1f:0.75f));
                g2.draw(new RoundRectangle2D.Float(0.5f,0.5f,getWidth()-3,getHeight()-4,Theme.RADIUS_LG,Theme.RADIUS_LG));
                g2.dispose();
            }
        };
        card.setOpaque(false); card.setLayout(new BorderLayout(0,4));
        card.setBorder(BorderFactory.createEmptyBorder(Theme.PAD,Theme.PAD,Theme.PAD+2,Theme.PAD));
        card.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { hov[0]=true; card.repaint(); }
            public void mouseExited(MouseEvent e)  { hov[0]=false; card.repaint(); }
        });

        JPanel left = new JPanel(); left.setLayout(new BoxLayout(left,BoxLayout.Y_AXIS)); left.setOpaque(false);
        val.setFont(new Font("Segoe UI",Font.BOLD,28)); val.setForeground(fg); val.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel lbl = new JLabel(label.toUpperCase());
        lbl.setFont(new Font("Segoe UI",Font.BOLD,10)); lbl.setForeground(Theme.TEXT_MUTED);
        lbl.setBorder(BorderFactory.createEmptyBorder(3,0,0,0)); lbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        left.add(val); left.add(lbl);

        JPanel iconBadge = new JPanel() {
            @Override protected void paintComponent(Graphics g) {
                Graphics2D g2=(Graphics2D)g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(Theme.alpha(gradColor,35)); g2.fillOval(0,0,getWidth(),getHeight());
                g2.setColor(Theme.alpha(gradColor,90)); g2.setStroke(new BasicStroke(1.2f));
                g2.drawOval(1,1,getWidth()-2,getHeight()-2);
                g2.setFont(new Font("Segoe UI Emoji",Font.PLAIN,15)); g2.setColor(fg);
                FontMetrics fm=g2.getFontMetrics();
                g2.drawString(icon,(getWidth()-fm.stringWidth(icon))/2,(getHeight()+fm.getAscent()-fm.getDescent())/2);
                g2.dispose();
            }
            @Override public Dimension getPreferredSize(){return new Dimension(36,36);}
        };
        iconBadge.setOpaque(false);
        JPanel rw=new JPanel(new FlowLayout(FlowLayout.RIGHT,0,0)); rw.setOpaque(false); rw.add(iconBadge);
        card.add(left,BorderLayout.WEST); card.add(rw,BorderLayout.EAST);
        return card;
    }

    // ── Trend bar: priority completion rates ──────────────────────────
    private static class TrendBar extends JPanel {
        private List<Task> tasks = new ArrayList<>();
        TrendBar() { setOpaque(false); setPreferredSize(new Dimension(0, 48)); }
        void setData(List<Task> t) { this.tasks = t; repaint(); }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (tasks.isEmpty()) return;
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Priority[] pris = {Priority.HIGH, Priority.MEDIUM, Priority.LOW};
            Color[]    cols = {Theme.DANGER_FG, Theme.WARNING_FG, Theme.ACCENT_LIGHT};
            String[]   labs = {"HIGH", "MEDIUM", "LOW"};
            int barW = (getWidth() - 40) / 3, gap = 12;

            for (int i = 0; i < 3; i++) {
                final Priority p = pris[i];
                long total = tasks.stream().filter(t -> t.getPriority() == p).count();
                long done  = tasks.stream().filter(t -> t.getPriority() == p && t.getStatus() == Status.COMPLETED).count();
                double rate = total == 0 ? 0 : (double) done / total;
                int x = 8 + i * (barW + gap);
                int barH = 10;
                int barY = getHeight() - barH - 4;

                // Label + pct
                g2.setColor(Theme.TEXT_MUTED); g2.setFont(new Font("Segoe UI", Font.BOLD, 9));
                g2.drawString(labs[i], x, barY - 8);

                g2.setColor(cols[i]); g2.setFont(new Font("Segoe UI", Font.BOLD, 10));
                String pctStr = Math.round(rate * 100) + "%";
                g2.drawString(pctStr, x + barW - g2.getFontMetrics().stringWidth(pctStr), barY - 8);

                // Count
                g2.setColor(Theme.TEXT_MUTED); g2.setFont(Theme.FONT_SMALL);
                g2.drawString(done + "/" + total, x, getHeight() - 1);

                // Track
                g2.setColor(Theme.alpha(cols[i], 22));
                g2.fill(new RoundRectangle2D.Float(x, barY, barW, barH, barH, barH));
                // Fill
                int fw = (int)(barW * rate);
                if (fw > 0) {
                    g2.setPaint(new GradientPaint(x, barY, cols[i], x+fw, barY, Theme.alpha(cols[i], 200)));
                    g2.fill(new RoundRectangle2D.Float(x, barY, fw, barH, barH, barH));
                    g2.setColor(new Color(255,255,255,40));
                    g2.fill(new RoundRectangle2D.Float(x, barY, fw, barH/2f, barH/2f, barH/2f));
                }
            }
            g2.dispose();
        }
    }

    // ── Pie chart ─────────────────────────────────────────────────────
    private static class PieChart extends JPanel {
        private Map<String,Long> data = new LinkedHashMap<>();
        private int hoverSlice = -1;
        static final Color[] PALETTE = DashboardPanel.DonutChart.PALETTE;

        PieChart() {
            setOpaque(false); setPreferredSize(new Dimension(0, 240));
            addMouseMotionListener(new MouseMotionAdapter() {
                public void mouseMoved(MouseEvent e) {
                    int p = hoverSlice; hoverSlice = sliceAt(e.getX(), e.getY());
                    if (hoverSlice != p) repaint();
                }
            });
            addMouseListener(new MouseAdapter() { public void mouseExited(MouseEvent e) { hoverSlice=-1; repaint(); } });
        }
        void setData(Map<String,Long> d) { this.data = d; repaint(); }

        private int sliceAt(int mx, int my) {
            if (data.isEmpty()) return -1;
            long total = data.values().stream().mapToLong(Long::longValue).sum(); if (total==0) return -1;
            int cx=getWidth()/2, cy=getHeight()/2-14, r=Math.min(getWidth(),getHeight()-32)*2/5;
            double dist = Math.sqrt((mx-cx)*(double)(mx-cx)+(my-cy)*(double)(my-cy));
            if (dist > r) return -1;
            double ang = Math.toDegrees(Math.atan2(my-cy,mx-cx))+90; if (ang<0) ang+=360;
            double sa = 0; int ci = 0;
            for (Map.Entry<String,Long> e : data.entrySet()) {
                double sw = 360.0*e.getValue()/total;
                if (ang>=sa && ang<sa+sw) return ci;
                sa+=sw; ci++;
            }
            return -1;
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.isEmpty()) {
                Graphics2D g2 = (Graphics2D)g.create(); g2.setFont(Theme.FONT_BODY); g2.setColor(Theme.TEXT_MUTED);
                String m="No data yet"; g2.drawString(m,getWidth()/2-g2.getFontMetrics().stringWidth(m)/2,getHeight()/2);
                g2.dispose(); return;
            }
            Graphics2D g2 = (Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            long total = data.values().stream().mapToLong(Long::longValue).sum(); if (total==0) { g2.dispose(); return; }
            int cx=getWidth()/2, cy=getHeight()/2-14, r=Math.min(getWidth(),getHeight()-32)*2/5;
            double angle = -90; int ci = 0;
            for (Map.Entry<String,Long> e : data.entrySet()) {
                double sweep = 360.0*e.getValue()/total;
                boolean hov = (ci==hoverSlice);
                int ox=0,oy=0;
                if (hov) { double m=Math.toRadians(angle+sweep/2); ox=(int)(6*Math.cos(m)); oy=(int)(6*Math.sin(m)); }
                Color col = PALETTE[ci%PALETTE.length];
                g2.setColor(hov ? mix(col,Color.WHITE,0.2f) : col);
                g2.fill(new Arc2D.Double(cx-r+ox,cy-r+oy,r*2,r*2,angle,sweep,Arc2D.PIE));
                g2.setColor(Theme.BG_CARD); g2.setStroke(new BasicStroke(2f));
                g2.draw(new Arc2D.Double(cx-r+ox,cy-r+oy,r*2,r*2,angle,sweep,Arc2D.OPEN));
                if (sweep > 18) {
                    double mid = Math.toRadians(angle+sweep/2);
                    int lx=(int)(cx+r*0.65*Math.cos(mid))+ox, ly=(int)(cy+r*0.65*Math.sin(mid))+oy;
                    g2.setColor(Color.WHITE); g2.setFont(new Font("Segoe UI",Font.BOLD,11));
                    String pct = Math.round(100.0*e.getValue()/total)+"%";
                    g2.drawString(pct,lx-g2.getFontMetrics().stringWidth(pct)/2,ly+4);
                }
                angle+=sweep; ci++;
            }
            // Hover tooltip
            if (hoverSlice>=0) {
                int idx=0;
                for (Map.Entry<String,Long> e : data.entrySet()) {
                    if (idx==hoverSlice) {
                        String tip=e.getKey()+": "+e.getValue();
                        g2.setFont(Theme.FONT_BODY); int tw=g2.getFontMetrics().stringWidth(tip)+20;
                        g2.setColor(new Color(14,15,26,220));
                        g2.fill(new RoundRectangle2D.Float(cx-tw/2f,cy+r+8,tw,26,8,8));
                        g2.setColor(Theme.TEXT_PRIMARY);
                        g2.drawString(tip,cx-g2.getFontMetrics().stringWidth(tip)/2,cy+r+25); break;
                    } idx++;
                }
            }
            // Legend
            int lx=8, ly=getHeight()-8; g2.setFont(Theme.FONT_SMALL); ci=0;
            for (Map.Entry<String,Long> e : data.entrySet()) {
                g2.setColor(PALETTE[ci%PALETTE.length]); g2.fillRoundRect(lx,ly-9,10,10,4,4);
                g2.setColor(Theme.TEXT_MUTED); g2.drawString(e.getKey(),lx+14,ly);
                lx+=g2.getFontMetrics().stringWidth(e.getKey())+28;
                if (lx>getWidth()-60) { lx=8; ly-=15; }
                ci++;
            }
            g2.dispose();
        }

        private static Color mix(Color a, Color b, float t) {
            return new Color(Math.min(255,(int)(a.getRed()*(1-t)+b.getRed()*t)),
                Math.min(255,(int)(a.getGreen()*(1-t)+b.getGreen()*t)),
                Math.min(255,(int)(a.getBlue()*(1-t)+b.getBlue()*t)));
        }
    }

    // ── Bar chart ─────────────────────────────────────────────────────
    private static class BarChart extends JPanel {
        private Map<String,Long> data = new LinkedHashMap<>();
        private int hoverBar = -1;
        private static final Color[] COLORS = {Theme.DANGER_FG, Theme.WARNING_FG, Theme.ACCENT_LIGHT};

        BarChart() {
            setOpaque(false); setPreferredSize(new Dimension(0,240));
            addMouseMotionListener(new MouseMotionAdapter() {
                public void mouseMoved(MouseEvent e) {
                    int prev=hoverBar; hoverBar=barAt(e.getX()); if (hoverBar!=prev) repaint();
                }
            });
            addMouseListener(new MouseAdapter() { public void mouseExited(MouseEvent e) { hoverBar=-1; repaint(); } });
        }
        void setData(Map<String,Long> d) { this.data = d; repaint(); }

        private int barAt(int mx) {
            if (data.isEmpty()) return -1;
            int pad=24, n=data.size(), barW=Math.max(30,(getWidth()-pad*2-(n-1)*20)/n), x=pad, ci=0;
            for (Map.Entry<String,Long> e : data.entrySet()) {
                if (mx>=x && mx<=x+barW) return ci;
                x+=barW+20; ci++;
            }
            return -1;
        }

        @Override protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            if (data.isEmpty()) {
                Graphics2D g2=(Graphics2D)g.create(); g2.setFont(Theme.FONT_BODY); g2.setColor(Theme.TEXT_MUTED);
                String m="No data yet"; g2.drawString(m,getWidth()/2-g2.getFontMetrics().stringWidth(m)/2,getHeight()/2);
                g2.dispose(); return;
            }
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int pad=28, chartH=getHeight()-pad*2;
            long max=data.values().stream().mapToLong(Long::longValue).max().orElse(1);
            int n=data.size(), barW=Math.max(36,(getWidth()-pad*2-(n-1)*20)/n), x=pad, ci=0;

            // Grid lines
            g2.setStroke(new BasicStroke(0.75f,BasicStroke.CAP_BUTT,BasicStroke.JOIN_MITER,1f,new float[]{4,4},0));
            g2.setColor(Theme.alpha(Theme.BORDER, 80));
            for (int gl=1; gl<=4; gl++) {
                int gy=pad+(int)(chartH*0.85*(1-gl/4.0));
                g2.drawLine(pad,gy,getWidth()-pad,gy);
                g2.setFont(new Font("Segoe UI",Font.PLAIN,9)); g2.setColor(Theme.TEXT_MUTED);
                g2.drawString(String.valueOf(max*gl/4), pad-24, gy+4);
            }
            g2.setStroke(new BasicStroke(1.5f));

            for (Map.Entry<String,Long> e : data.entrySet()) {
                int barH = max==0?0:(int)(chartH*0.85*e.getValue()/max);
                int y = pad+(int)(chartH*0.85)-barH;
                boolean hov = (ci==hoverBar);
                Color col = COLORS[ci%COLORS.length];
                // Glow on hover
                if (hov) {
                    g2.setColor(Theme.alpha(col,30));
                    g2.fill(new RoundRectangle2D.Float(x-3,y-3,barW+6,barH+6,10,10));
                }
                // Gradient fill
                g2.setPaint(new GradientPaint(x,y,hov?mix(col,Color.WHITE,0.15f):col,x,y+barH,Theme.alpha(col,140)));
                g2.fill(new RoundRectangle2D.Float(x,y,barW,barH,7,7));
                // Gloss
                g2.setColor(new Color(255,255,255, hov?18:28));
                g2.fill(new RoundRectangle2D.Float(x,y,barW,Math.min(barH/2,12),7,7));
                // Value label
                g2.setColor(Theme.TEXT_PRIMARY); g2.setFont(new Font("Segoe UI",Font.BOLD,11));
                String val=String.valueOf(e.getValue()); int vw=g2.getFontMetrics().stringWidth(val);
                if (barH>16) g2.drawString(val,x+barW/2-vw/2,y+barH/2+5);
                else g2.drawString(val,x+barW/2-vw/2,y-6);
                // Key label
                g2.setColor(Theme.TEXT_MUTED); g2.setFont(new Font("Segoe UI",Font.BOLD,10));
                String key=e.getKey(); int kw=g2.getFontMetrics().stringWidth(key);
                g2.drawString(key,x+barW/2-kw/2,pad+chartH+16);
                // Tooltip
                if (hov) {
                    long tot=data.values().stream().mapToLong(Long::longValue).sum();
                    String tip=key+": "+val+(tot>0?" ("+Math.round(e.getValue()*100.0/tot)+"%)":" ");
                    g2.setFont(Theme.FONT_BODY); int tw=g2.getFontMetrics().stringWidth(tip)+20;
                    int tx=Math.min(x,getWidth()-tw-4);
                    g2.setColor(new Color(14,15,26,220));
                    g2.fill(new RoundRectangle2D.Float(tx,y-34,tw,24,8,8));
                    g2.setColor(Theme.TEXT_PRIMARY); g2.drawString(tip,tx+10,y-17);
                }
                x+=barW+20; ci++;
            }
            // Baseline
            g2.setColor(Theme.alpha(Theme.BORDER, 160)); g2.setStroke(new BasicStroke(1f));
            g2.drawLine(pad,pad+(int)(chartH*0.85),getWidth()-pad,pad+(int)(chartH*0.85));
            g2.dispose();
        }

        private static Color mix(Color a, Color b, float t) {
            return new Color(Math.min(255,(int)(a.getRed()*(1-t)+b.getRed()*t)),
                Math.min(255,(int)(a.getGreen()*(1-t)+b.getGreen()*t)),
                Math.min(255,(int)(a.getBlue()*(1-t)+b.getBlue()*t)));
        }
    }

}