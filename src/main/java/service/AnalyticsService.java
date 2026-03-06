package service;

import model.*;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class AnalyticsService {

    public int getTotalCount(List<Task> tasks) {
        return tasks.size();
    }

    public long getCompletedCount(List<Task> tasks) {
        return tasks.stream().filter(t -> t.getStatus() == Status.COMPLETED).count();
    }

    public long getPendingCount(List<Task> tasks) {
        return tasks.stream().filter(t -> t.getStatus() == Status.PENDING).count();
    }

    public long getOverdueCount(List<Task> tasks) {
        return tasks.stream().filter(Task::isOverdue).count();
    }

    public double getCompletionPercentage(List<Task> tasks) {
        if (tasks.isEmpty()) return 0.0;
        return (getCompletedCount(tasks) * 100.0) / tasks.size();
    }

    /**
     * Productivity score (0–100):
     *   60% weight on completion rate
     *   40% penalty for overdue tasks
     */
    public int getProductivityScore(List<Task> tasks) {
        if (tasks.isEmpty()) return 100;
        double completionRate = getCompletionPercentage(tasks) / 100.0;
        double overdueRatio   = (double) getOverdueCount(tasks) / tasks.size();
        double score = (completionRate * 60.0) + ((1.0 - overdueRatio) * 40.0);
        return (int) Math.max(0, Math.min(100, score));
    }

    public Map<String, Long> getCategoryDistribution(List<Task> tasks) {
        return tasks.stream()
            .filter(t -> t.getCategory() != null)
            .collect(Collectors.groupingBy(
                t -> t.getCategory().getName(),
                Collectors.counting()
            ));
    }

    public Map<String, Long> getPriorityDistribution(List<Task> tasks) {
        return tasks.stream()
            .collect(Collectors.groupingBy(
                t -> t.getPriority().name(),
                Collectors.counting()
            ));
    }
}
