package service;

import java.awt.AWTException;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.RenderingHints;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.image.BufferedImage;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

import model.Status;
import model.Task;

public class ReminderService {

    // ── Reminder stages ───────────────────────────────────────────────
    // Each task can fire up to 4 reminders, one per stage.
    // A composite key "taskId:stage" is stored once a stage fires,
    // so each stage only ever triggers once per task per session.
    private enum Stage {
        ONE_HOUR,       // 50 – 60 min before due
        THIRTY_MIN,     // 25 – 35 min before due
        FIFTEEN_MIN,    // 10 – 20 min before due
        AT_DUE,         //  1 min window at due time
        OVERDUE_30      // 29 – 31 min after due time
    }

    // ── State ─────────────────────────────────────────────────────────
    private final Set<String> firedKeys =
        Collections.synchronizedSet(new HashSet<>());

    private static final DateTimeFormatter FMT =
        DateTimeFormatter.ofPattern("MMM d, yyyy  hh:mm a");

    // ── Scheduler ─────────────────────────────────────────────────────
    private final ScheduledExecutorService scheduler =
        Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "ReminderService");
            t.setDaemon(true);
            return t;
        });

    // ── System Tray ───────────────────────────────────────────────────
    private TrayIcon trayIcon;
    private boolean  trayAvailable = false;

    /**
     * Call once at application start to register the system tray icon.
     * Safe to call even if the platform doesn't support system tray.
     */
    public void initTray() {
        if (!SystemTray.isSupported()) return;
        try {
            SystemTray tray = SystemTray.getSystemTray();
            trayIcon = new TrayIcon(buildTrayImage(), "TaskFlow");
            trayIcon.setImageAutoSize(true);
            trayIcon.setToolTip("TaskFlow — Task Manager");
            tray.add(trayIcon);
            trayAvailable = true;
        } catch (AWTException e) {
            trayAvailable = false;
        }
    }

    /** Builds a small gradient circle as the tray icon — no external image needed. */
    private Image buildTrayImage() {
        int size = 16;
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = img.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setPaint(new GradientPaint(0, 0, new Color(79, 140, 255),
                                      size, size, new Color(118, 80, 200)));
        g2.fillOval(0, 0, size, size);
        g2.setColor(Color.WHITE);
        g2.setFont(new Font("Segoe UI", Font.BOLD, 7));
        FontMetrics fm = g2.getFontMetrics();
        g2.drawString("TF",
            (size - fm.stringWidth("TF")) / 2,
            (size + fm.getAscent() - fm.getDescent()) / 2);
        g2.dispose();
        return img;
    }

    // ── Background Scheduler — checks every 60 seconds ────────────────
    public void start(Supplier<List<Task>> taskSupplier) {
        scheduler.scheduleAtFixedRate(() -> {
            try {
                checkReminders(taskSupplier.get());
            } catch (Exception ignored) {}
        }, 0, 1, TimeUnit.MINUTES);
    }

    // ── Core check logic ──────────────────────────────────────────────
    private void checkReminders(List<Task> tasks) {
        LocalDateTime now = LocalDateTime.now();

        for (Task task : tasks) {
            if (task.getStatus() == Status.COMPLETED) continue;
            if (task.getDueDate() == null)             continue;

            LocalDateTime due = task.getDueDate();
            long minutesUntilDue = java.time.Duration.between(now, due).toMinutes();

            // Stage 1 — 1 hour before  (fires when 50–60 min remain)
            if (minutesUntilDue >= 50 && minutesUntilDue <= 60) {
                tryFire(task, Stage.ONE_HOUR,
                    "⏰  1 Hour Reminder",
                    "Reminder: You have a task due soon\n" +
                    "Task: " + task.getTitle() + "\n" +
                    "Due at: " + due.format(FMT) + "\n" +
                    "⏳  1 hour remaining");
            }

            // Stage 2 — 30 minutes before  (fires when 25–35 min remain)
            if (minutesUntilDue >= 25 && minutesUntilDue <= 35) {
                tryFire(task, Stage.THIRTY_MIN,
                    "⏰  30 Minute Reminder",
                    "Reminder: You have a task due soon\n" +
                    "Task: " + task.getTitle() + "\n" +
                    "Due at: " + due.format(FMT) + "\n" +
                    "⏳  30 minutes remaining");
            }

            // Stage 3 — 15 minutes before  (fires when 10–20 min remain)
            if (minutesUntilDue >= 10 && minutesUntilDue <= 20) {
                tryFire(task, Stage.FIFTEEN_MIN,
                    "⚡  15 Minute Reminder",
                    "Reminder: You have a task due soon\n" +
                    "Task: " + task.getTitle() + "\n" +
                    "Due at: " + due.format(FMT) + "\n" +
                    "⚡  Only 15 minutes left!");
            }

            // Stage 4 — At due time  (fires within 1 min of due time, either side)
            if (minutesUntilDue >= -1 && minutesUntilDue <= 1) {
                tryFire(task, Stage.AT_DUE,
                    "🔔  Task Due Now!",
                    "Reminder: You have a task due soon\n" +
                    "Task: " + task.getTitle() + "\n" +
                    "Due at: " + due.format(FMT) + "\n" +
                    "🔔  This task is due RIGHT NOW!");
            }

            // Stage 5 — 30 minutes overdue  (fires between 29–31 min after due)
            if (minutesUntilDue >= -31 && minutesUntilDue <= -29) {
                tryFire(task, Stage.OVERDUE_30,
                    "⚠  Task Overdue!",
                    "Reminder: You have a task due soon\n" +
                    "Task: " + task.getTitle() + "\n" +
                    "Was due: " + due.format(FMT) + "\n" +
                    "⚠  This task is 30 minutes overdue!");
            }
        }
    }

    /**
     * Fires a reminder for a given task + stage if it hasn't fired before.
     * Uses a composite key "taskId:STAGE" to track per-task, per-stage state.
     */
    private void tryFire(Task task, Stage stage, String title, String message) {
        String key = task.getId() + ":" + stage.name();
        if (!firedKeys.add(key)) return;  // already fired this stage for this task
        SwingUtilities.invokeLater(() -> fireReminder(task, title, message));
    }

    // ── Dispatch: popup + tray together ──────────────────────────────
    private void fireReminder(Task task, String title, String message) {
        showPopup(title, message);
        showTrayNotification(task, title);
    }

    // ── Popup Reminder ────────────────────────────────────────────────
    private void showPopup(String title, String message) {
        JOptionPane.showMessageDialog(null, message, title, JOptionPane.WARNING_MESSAGE);
    }

    // ── System Tray Notification ──────────────────────────────────────
    private void showTrayNotification(Task task, String title) {
        if (!trayAvailable || trayIcon == null) return;
        trayIcon.displayMessage(
            "TaskFlow Reminder",
            "Complete your task: " + task.getTitle(),
            TrayIcon.MessageType.WARNING);
    }

    // ── Overdue Task Alert (called from UI on startup) ─────────────────
    /**
     * Shows a single warning popup if any pending overdue tasks exist.
     * Must be called on the EDT. Gate with a boolean flag in the caller
     * so this only fires once per session.
     */
    public static void checkAndShowOverdueAlert(List<Task> tasks) {
        long count = tasks.stream()
            .filter(t -> t.getStatus() == Status.PENDING && t.isOverdue())
            .count();
        if (count == 0) return;
        String msg = "⚠  You have " + count + " overdue task" + (count == 1 ? "" : "s");
        JOptionPane.showMessageDialog(null, msg, "Overdue Tasks", JOptionPane.WARNING_MESSAGE);
    }

    // ── Cleanup ───────────────────────────────────────────────────────
    /** Call when a task is edited or completed so its stages can re-fire if rescheduled. */
    public void clearTask(int taskId) {
        firedKeys.removeIf(k -> k.startsWith(taskId + ":"));
    }

    public void stop() {
        scheduler.shutdownNow();
        if (trayAvailable && trayIcon != null) {
            try { SystemTray.getSystemTray().remove(trayIcon); }
            catch (Exception ignored) {}
        }
    }
}