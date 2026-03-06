package service;

import dao.CategoryDAO;
import dao.TaskDAO;
import model.*;

import java.io.*;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

public class TaskService {

    private final TaskDAO     taskDAO     = new TaskDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private static final DateTimeFormatter DTF =
        DateTimeFormatter.ofPattern("MMM d yyyy  HH:mm");

    public void init() throws SQLException { taskDAO.createSchema(); }

    // ── Tasks ─────────────────────────────────────────────────────────
    public List<Task> getAllTasks() throws SQLException { return taskDAO.findAll(); }

    public List<Task> getTasksSorted(List<Task> tasks) {
        return tasks.stream()
            .sorted(Comparator
                .comparingInt((Task t)->(t.isOverdue()&&t.getPriority()==Priority.HIGH)?0:1)
                .thenComparingInt(t->t.isDueToday()?0:1)
                .thenComparingInt(t->t.getPriority().getSortOrder())
                .thenComparingInt(t->t.getStatus()==Status.COMPLETED?1:0)
                .thenComparing(t->t.getDueDate()==null?LocalDateTime.MAX:t.getDueDate()))
            .collect(Collectors.toList());
    }

    public List<Task> getFocusTasks(List<Task> all) {
        LocalDateTime start=LocalDateTime.now().toLocalDate().atStartOfDay();
        LocalDateTime end=start.plusDays(1);
        return all.stream()
            .filter(t->t.getStatus()==Status.PENDING)
            .filter(t->t.getPriority()==Priority.HIGH
                ||(t.getDueDate()!=null&&!t.getDueDate().isBefore(start)&&t.getDueDate().isBefore(end)))
            .sorted(Comparator.comparingInt(t->t.getPriority().getSortOrder()))
            .collect(Collectors.toList());
    }

    public Task addTask(String title, String description, Priority priority,
                        LocalDateTime dueDate, Category category) throws SQLException {
        Task t=new Task();
        t.setTitle(title); t.setDescription(description);
        t.setPriority(priority); t.setStatus(Status.PENDING);
        t.setDueDate(dueDate); t.setCategory(category);
        t.setCreatedAt(LocalDateTime.now());
        return taskDAO.insert(t);
    }

    public void completeTask(int id) throws SQLException { taskDAO.updateStatus(id,Status.COMPLETED); }
    public void deleteTask(int id)   throws SQLException { taskDAO.delete(id); }
    public void updateTask(Task t)   throws SQLException { taskDAO.update(t); }

    /** Returns true if a task with this title already exists (case-insensitive). */
    public boolean taskTitleExists(String title) throws SQLException {
        return taskDAO.existsByTitle(title);
    }

    /** Removes completed tasks older than 48 hours. Returns count deleted. */
    public int purgeOldCompletedTasks() throws SQLException {
        return taskDAO.purgeOldCompleted();
    }

    public void updateNotes(int taskId, String notes) throws SQLException {
        Task t=taskDAO.findById(taskId);
        if(t!=null){ t.setNotes(notes); taskDAO.update(t); }
    }

    // ── Subtasks ──────────────────────────────────────────────────────
    public SubTask addSubtask(int taskId,String title) throws SQLException {
        return taskDAO.insertSubtask(taskId,title);
    }
    public void completeSubtask(int id) throws SQLException { taskDAO.updateSubtaskStatus(id,Status.COMPLETED); }
    public void deleteSubtask(int id)   throws SQLException { taskDAO.deleteSubtask(id); }

    // ── Attachments ───────────────────────────────────────────────────
    public Attachment addAttachment(int taskId, java.io.File file) throws SQLException, IOException {
        java.io.File dir=new java.io.File(System.getProperty("user.home"),
            ".taskflow/attachments/"+taskId);
        dir.mkdirs();
        java.io.File dest=new java.io.File(dir, file.getName());
        int n=1;
        while(dest.exists()){
            String base=file.getName().replaceAll("\\.[^.]+$","");
            String ext=file.getName().contains(".")?file.getName().substring(file.getName().lastIndexOf(".")):"";
            dest=new java.io.File(dir,base+"_"+n++ +ext);
        }
        try(InputStream in=new FileInputStream(file);
            OutputStream out=new FileOutputStream(dest)){ in.transferTo(out); }
        return taskDAO.insertAttachment(taskId,file.getName(),dest.getAbsolutePath(),file.length());
    }

    public void deleteAttachment(int attachId, String filePath) throws SQLException {
        taskDAO.deleteAttachment(attachId);
        if(filePath!=null) new java.io.File(filePath).delete();
    }

    // ── Categories ────────────────────────────────────────────────────
    public List<Category> getAllCategories() throws SQLException { return categoryDAO.findAll(); }
    public Category addCategory(String name,String color) throws SQLException {
        return categoryDAO.insert(name,color);
    }
    public void deleteCategory(int id) throws SQLException { categoryDAO.delete(id); }
    public void updateCategoryColor(int id, String colorCode) throws SQLException {
        categoryDAO.updateColorCode(id, colorCode);
    }

    // ── CSV Export ────────────────────────────────────────────────────
    public void exportToCsv(List<Task> tasks, java.io.File dest) throws IOException {
        try(PrintWriter pw=new PrintWriter(new OutputStreamWriter(new FileOutputStream(dest),"UTF-8"))){
            pw.println("ID,Title,Description,Priority,Status,Due Date,Category,Subtasks,Progress%,Notes,Attachments");
            for(Task t:tasks){
                pw.printf("%d,%s,%s,%s,%s,%s,%s,%d,%d,%s,%d%n",
                    t.getId(),
                    esc(t.getTitle()),
                    esc(t.getDescription()),
                    t.getPriority().name(),
                    t.getStatus().name(),
                    t.getDueDate()!=null?t.getDueDate().format(DTF):"",
                    t.getCategory()!=null?esc(t.getCategory().getName()):"",
                    t.getSubtasks().size(),
                    t.getSubtaskProgress(),
                    esc(t.getNotes()),
                    t.getAttachments().size()
                );
            }
        }
    }

    // ── Plain-text report ─────────────────────────────────────────────
    public void exportToTextReport(List<Task> tasks, java.io.File dest) throws IOException {
        try(PrintWriter pw=new PrintWriter(new OutputStreamWriter(new FileOutputStream(dest),"UTF-8"))){
            String line="=".repeat(72);
            pw.println(line);
            pw.println("  TASKFLOW — Task Report");
            pw.println("  Generated: "+LocalDateTime.now().format(DTF));
            pw.println(line);
            pw.println();
            long completed=tasks.stream().filter(t->t.getStatus()==Status.COMPLETED).count();
            long overdue  =tasks.stream().filter(Task::isOverdue).count();
            pw.println("SUMMARY");
            pw.printf ("  Total     : %d%n", tasks.size());
            pw.printf ("  Completed : %d%n", completed);
            pw.printf ("  Pending   : %d%n", tasks.size()-completed);
            pw.printf ("  Overdue   : %d%n", overdue);
            pw.println();
            pw.println("TASKS");
            pw.println("-".repeat(72));
            for(Task t:tasks){
                String flag=t.getStatus()==Status.COMPLETED?"✓":t.isOverdue()?"!OVERDUE":" ";
                pw.printf("  [%s] #%d  %s%n",flag,t.getId(),t.getTitle());
                pw.printf("       Priority   : %s%n",t.getPriority().name());
                pw.printf("       Status     : %s%n",t.getStatus().name());
                pw.printf("       Due        : %s%n",
                    t.getDueDate()!=null?t.getDueDate().format(DTF):"—");
                pw.printf("       Category   : %s%n",
                    t.getCategory()!=null?t.getCategory().getName():"—");
                if(t.getDescription()!=null&&!t.getDescription().isBlank())
                    pw.printf("       Description: %s%n",t.getDescription().replace("\n"," "));
                if(t.getNotes()!=null&&!t.getNotes().isBlank())
                    pw.printf("       Notes      : %s%n",t.getNotes().replace("\n"," "));
                if(!t.getSubtasks().isEmpty())
                    pw.printf("       Subtasks   : %d total  |  %d%% complete%n",
                        t.getSubtasks().size(),t.getSubtaskProgress());
                if(!t.getAttachments().isEmpty())
                    pw.printf("       Attachments: %s%n",
                        t.getAttachments().stream().map(Attachment::getFileName).collect(Collectors.joining(", ")));
                pw.println("       "+"-".repeat(58));
            }
            pw.println(); pw.println(line);
            pw.println("  End of Report — TaskFlow");
            pw.println(line);
        }
    }

    // ── CSV helpers ───────────────────────────────────────────────────
    private String esc(String s){
        if(s==null) return "";
        s=s.replace("\"","\"\"");
        if(s.contains(",")||s.contains("\n")||s.contains("\"")) s="\""+s+"\"";
        return s;
    }
}