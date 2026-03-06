package model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Task {
    private int           id;
    private String        title;
    private String        description;
    private String        notes;
    private Priority      priority;
    private Status        status;
    private LocalDateTime dueDate;
    private Category      category;
    private LocalDateTime createdAt;
    private List<SubTask>    subtasks    = new ArrayList<>();
    private List<Attachment> attachments = new ArrayList<>();

    public Task() {}

    public Task(int id, String title, String description, Priority priority,
                Status status, LocalDateTime dueDate, Category category, LocalDateTime createdAt) {
        this.id=id; this.title=title; this.description=description;
        this.priority=priority; this.status=status;
        this.dueDate=dueDate; this.category=category; this.createdAt=createdAt;
    }

    public boolean isOverdue() {
        return status==Status.PENDING && dueDate!=null && dueDate.isBefore(LocalDateTime.now());
    }
    public boolean isDueToday() {
        if(dueDate==null) return false;
        return dueDate.toLocalDate().equals(LocalDateTime.now().toLocalDate());
    }
    public boolean isDueSoon() {
        if(dueDate==null||status==Status.COMPLETED) return false;
        LocalDateTime now=LocalDateTime.now();
        return dueDate.isAfter(now)&&dueDate.isBefore(now.plusHours(24));
    }
    public int getSubtaskProgress() {
        if(subtasks.isEmpty()) return 0;
        long done=subtasks.stream().filter(SubTask::isCompleted).count();
        return (int)(done*100/subtasks.size());
    }

    public int           getId()              { return id; }
    public void          setId(int id)        { this.id=id; }
    public String        getTitle()           { return title; }
    public void          setTitle(String t)   { this.title=t; }
    public String        getDescription()     { return description; }
    public void          setDescription(String d){ this.description=d; }
    public String        getNotes()           { return notes; }
    public void          setNotes(String n)   { this.notes=n; }
    public Priority      getPriority()        { return priority; }
    public void          setPriority(Priority p){ this.priority=p; }
    public Status        getStatus()          { return status; }
    public void          setStatus(Status s)  { this.status=s; }
    public LocalDateTime getDueDate()         { return dueDate; }
    public void          setDueDate(LocalDateTime d){ this.dueDate=d; }
    public Category      getCategory()        { return category; }
    public void          setCategory(Category c){ this.category=c; }
    public LocalDateTime getCreatedAt()       { return createdAt; }
    public void          setCreatedAt(LocalDateTime c){ this.createdAt=c; }
    public List<SubTask>    getSubtasks()     { return subtasks; }
    public void          setSubtasks(List<SubTask> l){ this.subtasks=l; }
    public List<Attachment> getAttachments()  { return attachments; }
    public void          setAttachments(List<Attachment> l){ this.attachments=l; }
}