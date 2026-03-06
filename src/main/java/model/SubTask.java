package model;

public class SubTask {
    private int    id;
    private int    taskId;
    private String title;
    private Status status;

    public SubTask() {}

    public SubTask(int id, int taskId, String title, Status status) {
        this.id     = id;
        this.taskId = taskId;
        this.title  = title;
        this.status = status;
    }

    public int    getId()                  { return id; }
    public void   setId(int id)            { this.id = id; }
    public int    getTaskId()              { return taskId; }
    public void   setTaskId(int taskId)    { this.taskId = taskId; }
    public String getTitle()               { return title; }
    public void   setTitle(String title)   { this.title = title; }
    public Status getStatus()              { return status; }
    public void   setStatus(Status status) { this.status = status; }
    public boolean isCompleted()           { return status == Status.COMPLETED; }
}
