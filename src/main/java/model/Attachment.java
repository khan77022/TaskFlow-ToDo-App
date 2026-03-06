package model;

import java.time.LocalDateTime;

public class Attachment {
    private int           id;
    private int           taskId;
    private String        fileName;
    private String        filePath;
    private long          fileSize;
    private LocalDateTime uploadedAt;

    public Attachment() {}
    public Attachment(int id, int taskId, String fileName, String filePath,
                      long fileSize, LocalDateTime uploadedAt) {
        this.id = id; this.taskId = taskId; this.fileName = fileName;
        this.filePath = filePath; this.fileSize = fileSize; this.uploadedAt = uploadedAt;
    }

    public int           getId()              { return id; }
    public void          setId(int id)        { this.id = id; }
    public int           getTaskId()          { return taskId; }
    public void          setTaskId(int t)     { this.taskId = t; }
    public String        getFileName()        { return fileName; }
    public void          setFileName(String n){ this.fileName = n; }
    public String        getFilePath()        { return filePath; }
    public void          setFilePath(String p){ this.filePath = p; }
    public long          getFileSize()        { return fileSize; }
    public void          setFileSize(long s)  { this.fileSize = s; }
    public LocalDateTime getUploadedAt()      { return uploadedAt; }
    public void          setUploadedAt(LocalDateTime u){ this.uploadedAt = u; }

    public String getFormattedSize() {
        if (fileSize < 1024)        return fileSize + " B";
        if (fileSize < 1024*1024)   return String.format("%.1f KB", fileSize/1024.0);
        return                             String.format("%.1f MB", fileSize/(1024.0*1024));
    }

    public String getIcon() {
        String n = fileName!=null ? fileName.toLowerCase() : "";
        if (n.endsWith(".pdf"))  return "📄";
        if (n.matches(".*\\.(png|jpg|jpeg|gif|bmp|webp)")) return "🖼";
        if (n.matches(".*\\.(xls|xlsx|csv)"))              return "📊";
        if (n.matches(".*\\.(doc|docx|txt|md)"))           return "📝";
        if (n.matches(".*\\.(zip|rar|7z|gz)"))             return "🗜";
        return "📎";
    }
}
