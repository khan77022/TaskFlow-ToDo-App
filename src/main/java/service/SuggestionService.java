package service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import model.Priority;
import model.Status;
import model.Task;

public class SuggestionService {

    // ── Suggestion model ──────────────────────────────────────────────
    public static class Suggestion {
        public enum Severity { CRITICAL, WARNING, INFO, SUCCESS, TIP }

        public final Severity severity;
        public final String   icon;
        public final String   title;
        public final String   detail;
        public final String   action;  // short CTA label (may be null)

        public Suggestion(Severity severity, String icon,
                          String title, String detail, String action) {
            this.severity = severity;
            this.icon     = icon;
            this.title    = title;
            this.detail   = detail;
            this.action   = action;
        }
    }

    /**
     * Full structured suggestions (max 8) sorted by severity.
     */
    public List<Suggestion> getDetailedSuggestions(List<Task> tasks) {
        List<Suggestion> out = new ArrayList<>();

        List<Task> pending = tasks.stream()
            .filter(t -> t.getStatus() == Status.PENDING)
            .collect(Collectors.toList());

        List<Task> overdue   = pending.stream().filter(Task::isOverdue).collect(Collectors.toList());
        List<Task> dueToday  = pending.stream().filter(Task::isDueToday).collect(Collectors.toList());
        List<Task> highPri   = pending.stream().filter(t -> t.getPriority() == Priority.HIGH).collect(Collectors.toList());
        List<Task> noDueDate = pending.stream().filter(t -> t.getDueDate() == null).collect(Collectors.toList());

        // CRITICAL — overdue
        if (!overdue.isEmpty()) {
            Optional<Task> oldest = overdue.stream()
                .filter(t -> t.getDueDate() != null)
                .min(Comparator.comparing(Task::getDueDate));
            String detail = oldest.map(t -> {
                long d = ChronoUnit.DAYS.between(t.getDueDate().toLocalDate(), LocalDate.now());
                return "\"" + t.getTitle() + "\" is " + d + " day" + (d == 1 ? "" : "s")
                    + " overdue. Address these immediately to stay on track.";
            }).orElse("Some tasks have passed their deadlines. Address these immediately.");
            out.add(new Suggestion(Suggestion.Severity.CRITICAL, "⚡",
                overdue.size() + " Overdue Task" + (overdue.size() == 1 ? "" : "s"),
                detail, "Go to Tasks"));
        }

        // WARNING — due today
        if (!dueToday.isEmpty()) {
            String names = dueToday.stream().limit(2)
                .map(Task::getTitle).collect(Collectors.joining(", "));
            if (dueToday.size() > 2) names += " +" + (dueToday.size() - 2) + " more";
            out.add(new Suggestion(Suggestion.Severity.WARNING, "🗓",
                dueToday.size() + " Task" + (dueToday.size() == 1 ? " is" : "s are") + " Due Today",
                names + ". Plan your day around completing these first.",
                "Focus Mode"));
        }

        // WARNING — priority overload
        if (highPri.size() >= 4) {
            out.add(new Suggestion(Suggestion.Severity.WARNING, "🔴",
                "Priority Overload — " + highPri.size() + " HIGH tasks",
                "When everything is urgent, nothing is. Consider downgrading tasks "
                    + "that aren't truly critical, or break them into smaller subtasks.",
                "Review Tasks"));
        }

        // INFO — category pile-up
        Map<String, List<Task>> byCat = pending.stream()
            .filter(t -> t.getCategory() != null)
            .collect(Collectors.groupingBy(t -> t.getCategory().getName()));
        byCat.entrySet().stream()
            .filter(e -> e.getValue().size() >= 3)
            .sorted((a, b) -> b.getValue().size() - a.getValue().size())
            .limit(2)
            .forEach(e -> out.add(new Suggestion(Suggestion.Severity.INFO, "📂",
                e.getValue().size() + " tasks piling up in \"" + e.getKey() + "\"",
                "Schedule a dedicated block for " + e.getKey()
                    + " work. Batch processing similar tasks boosts efficiency by up to 40%.",
                "Time Block")));

        // INFO — no due dates
        if (noDueDate.size() >= 3) {
            out.add(new Suggestion(Suggestion.Severity.INFO, "📅",
                noDueDate.size() + " Tasks Have No Deadline",
                "Tasks without deadlines are 3× more likely to remain incomplete. "
                    + "Set dates even if approximate — it creates accountability.",
                "Set Dates"));
        }

        // TIP — busy tomorrow
        LocalDate tomorrow = LocalDate.now().plusDays(1);
        long tmrCount = pending.stream()
            .filter(t -> t.getDueDate() != null
                && t.getDueDate().toLocalDate().equals(tomorrow)).count();
        if (tmrCount >= 3) {
            out.add(new Suggestion(Suggestion.Severity.TIP, "📆",
                "Busy Day Tomorrow — " + tmrCount + " tasks due",
                "You have " + tmrCount + " tasks due tomorrow. Consider completing "
                    + "some today or rescheduling lower-priority ones.",
                "Plan Ahead"));
        }

        // TIP — long task (no subtasks)
        long longTasks = pending.stream()
            .filter(t -> t.getSubtasks().isEmpty()
                && t.getDescription() != null
                && t.getDescription().length() > 120).count();
        if (longTasks >= 2) {
            out.add(new Suggestion(Suggestion.Severity.TIP, "✂",
                longTasks + " Complex Tasks Could Use Subtasks",
                "Breaking large tasks into smaller steps increases completion rate "
                    + "and gives you visible momentum throughout the day.",
                "Add Subtasks"));
        }

        // SUCCESS — completed today
        long doneToday = tasks.stream()
            .filter(t -> t.getStatus() == Status.COMPLETED
                && t.getDueDate() != null
                && t.getDueDate().toLocalDate().equals(LocalDate.now()))
            .count();
        if (doneToday >= 3) {
            out.add(new Suggestion(Suggestion.Severity.SUCCESS, "🏆",
                "You're on a roll — " + doneToday + " tasks completed today!",
                "Excellent momentum. Productivity compounds when you build consistent daily habits. Keep it up!",
                null));
        }

        // All good
        if (out.isEmpty()) {
            double pct = tasks.isEmpty() ? 100.0
                : tasks.stream().filter(t -> t.getStatus() == Status.COMPLETED).count() * 100.0 / tasks.size();
            if (pct >= 80) {
                out.add(new Suggestion(Suggestion.Severity.SUCCESS, "✅",
                    "Outstanding — " + (int) pct + "% Complete",
                    "Your task list is nearly clear. Consider adding upcoming goals "
                        + "or reviewing long-term projects.",
                    null));
            } else {
                out.add(new Suggestion(Suggestion.Severity.TIP, "💡",
                    "Workflow Looks Balanced",
                    "No critical issues detected. Focus on your highest-priority items "
                        + "and maintain your current pace.",
                    null));
            }
        }

        // Sort by severity
        out.sort(Comparator.comparingInt(s -> severityOrder(s.severity)));
        return out;
    }

    private int severityOrder(Suggestion.Severity s) {
        switch (s) {
            case CRITICAL: return 0;
            case WARNING:  return 1;
            case INFO:     return 2;
            case TIP:      return 3;
            case SUCCESS:  return 4;
            default:       return 5;
        }
    }

    // Legacy compat
    public List<String> getSuggestions(List<Task> tasks) {
        return getDetailedSuggestions(tasks).stream()
            .map(s -> s.title + ": " + s.detail)
            .collect(Collectors.toList());
    }
}