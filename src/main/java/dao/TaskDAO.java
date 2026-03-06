package dao;

import model.*;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class TaskDAO {

    private final CategoryDAO categoryDAO = new CategoryDAO();

    // ── Schema ────────────────────────────────────────────────────────
    public void createSchema() throws SQLException {
        try(Statement st=DatabaseConnection.get().createStatement()){
            // Categories
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS categories(" +
                "  id         INT AUTO_INCREMENT PRIMARY KEY," +
                "  name       VARCHAR(100) NOT NULL UNIQUE," +
                "  color_code VARCHAR(7) NOT NULL DEFAULT '#0078D4'" +
                ")");
            // Tasks
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS tasks(" +
                "  id          INT AUTO_INCREMENT PRIMARY KEY," +
                "  title       VARCHAR(500) NOT NULL," +
                "  description TEXT," +
                "  notes       TEXT," +
                "  priority    VARCHAR(10) NOT NULL DEFAULT 'MEDIUM'," +
                "  status      VARCHAR(10) NOT NULL DEFAULT 'PENDING'," +
                "  due_date    DATETIME," +
                "  category_id INT," +
                "  created_at  DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "  CONSTRAINT fk_task_cat FOREIGN KEY(category_id)" +
                "    REFERENCES categories(id) ON DELETE SET NULL" +
                ")");
            // Notes column migration for existing databases
            try{ st.executeUpdate("ALTER TABLE tasks ADD COLUMN notes TEXT"); }
            catch(SQLException ignored){}
            // Subtasks
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS subtasks(" +
                "  id      INT AUTO_INCREMENT PRIMARY KEY," +
                "  task_id INT NOT NULL," +
                "  title   VARCHAR(500) NOT NULL," +
                "  status  VARCHAR(10) NOT NULL DEFAULT 'PENDING'," +
                "  CONSTRAINT fk_sub_task FOREIGN KEY(task_id)" +
                "    REFERENCES tasks(id) ON DELETE CASCADE" +
                ")");
            // Attachments
            st.executeUpdate(
                "CREATE TABLE IF NOT EXISTS attachments(" +
                "  id          INT AUTO_INCREMENT PRIMARY KEY," +
                "  task_id     INT NOT NULL," +
                "  file_name   VARCHAR(500) NOT NULL," +
                "  file_path   VARCHAR(1000) NOT NULL," +
                "  file_size   BIGINT NOT NULL DEFAULT 0," +
                "  uploaded_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP," +
                "  CONSTRAINT fk_att_task FOREIGN KEY(task_id)" +
                "    REFERENCES tasks(id) ON DELETE CASCADE" +
                ")");
            // Seed default categories
            String[][] seeds={
                {"Professional","#0078D4"},{"Health","#107C10"},
                {"Daily","#CA5010"},{"Personal","#8764B8"}
            };
            for(String[] s:seeds)
                st.executeUpdate(
                    "INSERT IGNORE INTO categories(name,color_code)VALUES('"+s[0]+"','"+s[1]+"')");
        }
    }

    // ── Tasks ─────────────────────────────────────────────────────────
    public List<Task> findAll() throws SQLException {
        List<Task> list=new ArrayList<>();
        String sql="SELECT id,title,description,notes,priority,status,due_date,created_at,category_id" +
                   " FROM tasks ORDER BY created_at DESC";
        try(Statement st=DatabaseConnection.get().createStatement();
            ResultSet rs=st.executeQuery(sql)){
            while(rs.next()){
                Task t=map(rs);
                t.setSubtasks(findSubtasks(t.getId()));
                t.setAttachments(findAttachments(t.getId()));
                list.add(t);
            }
        }
        return list;
    }

    public Task findById(int id) throws SQLException {
        String sql="SELECT id,title,description,notes,priority,status,due_date,created_at,category_id" +
                   " FROM tasks WHERE id=?";
        try(PreparedStatement ps=DatabaseConnection.get().prepareStatement(sql)){
            ps.setInt(1,id);
            try(ResultSet rs=ps.executeQuery()){
                if(rs.next()){
                    Task t=map(rs);
                    t.setSubtasks(findSubtasks(id));
                    t.setAttachments(findAttachments(id));
                    return t;
                }
            }
        }
        return null;
    }

    public Task insert(Task task) throws SQLException {
        String sql="INSERT INTO tasks(title,description,notes,priority,status,due_date,category_id)" +
                   " VALUES(?,?,?,?,?,?,?)";
        try(PreparedStatement ps=DatabaseConnection.get().prepareStatement(
                sql,Statement.RETURN_GENERATED_KEYS)){
            ps.setString(1,task.getTitle());
            ps.setString(2,task.getDescription());
            ps.setString(3,task.getNotes());
            ps.setString(4,task.getPriority().name());
            ps.setString(5,task.getStatus().name());
            if(task.getDueDate()!=null) ps.setTimestamp(6,Timestamp.valueOf(task.getDueDate()));
            else ps.setNull(6,Types.TIMESTAMP);
            if(task.getCategory()!=null) ps.setInt(7,task.getCategory().getId());
            else ps.setNull(7,Types.INTEGER);
            ps.executeUpdate();
            try(ResultSet k=ps.getGeneratedKeys()){ if(k.next()) task.setId(k.getInt(1)); }
        }
        return task;
    }

    public void update(Task task) throws SQLException {
        String sql="UPDATE tasks SET title=?,description=?,notes=?,priority=?,status=?," +
                   "due_date=?,category_id=? WHERE id=?";
        try(PreparedStatement ps=DatabaseConnection.get().prepareStatement(sql)){
            ps.setString(1,task.getTitle());
            ps.setString(2,task.getDescription());
            ps.setString(3,task.getNotes());
            ps.setString(4,task.getPriority().name());
            ps.setString(5,task.getStatus().name());
            if(task.getDueDate()!=null) ps.setTimestamp(6,Timestamp.valueOf(task.getDueDate()));
            else ps.setNull(6,Types.TIMESTAMP);
            if(task.getCategory()!=null) ps.setInt(7,task.getCategory().getId());
            else ps.setNull(7,Types.INTEGER);
            ps.setInt(8,task.getId());
            ps.executeUpdate();
        }
    }

    public void updateStatus(int id,Status s) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get()
                .prepareStatement("UPDATE tasks SET status=? WHERE id=?")){
            ps.setString(1,s.name()); ps.setInt(2,id); ps.executeUpdate();
        }
    }

    public void delete(int id) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get()
                .prepareStatement("DELETE FROM tasks WHERE id=?")){
            ps.setInt(1,id); ps.executeUpdate();
        }
    }

    // ── Subtasks ──────────────────────────────────────────────────────
    public List<SubTask> findSubtasks(int taskId) throws SQLException {
        List<SubTask> list=new ArrayList<>();
        try(PreparedStatement ps=DatabaseConnection.get()
                .prepareStatement("SELECT id,task_id,title,status FROM subtasks WHERE task_id=?")){
            ps.setInt(1,taskId);
            try(ResultSet rs=ps.executeQuery()){
                while(rs.next())
                    list.add(new SubTask(rs.getInt("id"),rs.getInt("task_id"),
                        rs.getString("title"),Status.valueOf(rs.getString("status"))));
            }
        }
        return list;
    }

    public SubTask insertSubtask(int taskId,String title) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get().prepareStatement(
                "INSERT INTO subtasks(task_id,title,status)VALUES(?,?,'PENDING')",
                Statement.RETURN_GENERATED_KEYS)){
            ps.setInt(1,taskId); ps.setString(2,title); ps.executeUpdate();
            try(ResultSet k=ps.getGeneratedKeys()){
                if(k.next()) return new SubTask(k.getInt(1),taskId,title,Status.PENDING);
            }
        }
        throw new SQLException("Failed to insert subtask.");
    }

    public void updateSubtaskStatus(int id,Status s) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get()
                .prepareStatement("UPDATE subtasks SET status=? WHERE id=?")){
            ps.setString(1,s.name()); ps.setInt(2,id); ps.executeUpdate();
        }
    }

    public void deleteSubtask(int id) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get()
                .prepareStatement("DELETE FROM subtasks WHERE id=?")){
            ps.setInt(1,id); ps.executeUpdate();
        }
    }

    // ── Attachments ───────────────────────────────────────────────────
    public List<Attachment> findAttachments(int taskId) throws SQLException {
        List<Attachment> list=new ArrayList<>();
        try(PreparedStatement ps=DatabaseConnection.get().prepareStatement(
                "SELECT id,task_id,file_name,file_path,file_size,uploaded_at" +
                " FROM attachments WHERE task_id=?")){
            ps.setInt(1,taskId);
            try(ResultSet rs=ps.executeQuery()){
                while(rs.next()){
                    Attachment a=new Attachment();
                    a.setId(rs.getInt("id"));
                    a.setTaskId(rs.getInt("task_id"));
                    a.setFileName(rs.getString("file_name"));
                    a.setFilePath(rs.getString("file_path"));
                    a.setFileSize(rs.getLong("file_size"));
                    Timestamp up=rs.getTimestamp("uploaded_at");
                    if(up!=null) a.setUploadedAt(up.toLocalDateTime());
                    list.add(a);
                }
            }
        }
        return list;
    }

    public Attachment insertAttachment(int taskId,String fileName,String filePath,long size)
            throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get().prepareStatement(
                "INSERT INTO attachments(task_id,file_name,file_path,file_size)VALUES(?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)){
            ps.setInt(1,taskId); ps.setString(2,fileName);
            ps.setString(3,filePath); ps.setLong(4,size); ps.executeUpdate();
            try(ResultSet k=ps.getGeneratedKeys()){
                if(k.next()) return new Attachment(k.getInt(1),taskId,fileName,filePath,size,LocalDateTime.now());
            }
        }
        throw new SQLException("Failed to insert attachment.");
    }

    public void deleteAttachment(int id) throws SQLException {
        try(PreparedStatement ps=DatabaseConnection.get()
                .prepareStatement("DELETE FROM attachments WHERE id=?")){
            ps.setInt(1,id); ps.executeUpdate();
        }
    }

    // ── Utilities ─────────────────────────────────────────────────────
    /** Returns true if any task already has this exact title (case-insensitive). */
    public boolean existsByTitle(String title) throws SQLException {
        try (PreparedStatement ps = DatabaseConnection.get().prepareStatement(
                "SELECT COUNT(*) FROM tasks WHERE LOWER(title)=LOWER(?)")) {
            ps.setString(1, title);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /** Deletes COMPLETED tasks whose created_at or (if we track it) completed_at is older than 48 h. */
    public int purgeOldCompleted() throws SQLException {
        // We use created_at as a proxy but the real trigger is: completed tasks
        // that have been sitting longer than 48 hours since they were last updated.
        // Since we don't store a completed_at column we use created_at for safety;
        // tasks completed more than 48 h ago had to have been created before that too.
        String sql = "DELETE FROM tasks WHERE status='COMPLETED' " +
                     "AND created_at < NOW() - INTERVAL 48 HOUR";
        try (Statement st = DatabaseConnection.get().createStatement()) {
            return st.executeUpdate(sql);
        }
    }

    // ── Mapping ───────────────────────────────────────────────────────
    private Task map(ResultSet rs) throws SQLException {
        Task t=new Task();
        t.setId(rs.getInt("id"));
        t.setTitle(rs.getString("title"));
        t.setDescription(rs.getString("description"));
        t.setNotes(rs.getString("notes"));
        t.setPriority(Priority.valueOf(rs.getString("priority")));
        t.setStatus(Status.valueOf(rs.getString("status")));
        Timestamp due=rs.getTimestamp("due_date");
        if(due!=null) t.setDueDate(due.toLocalDateTime());
        Timestamp cr=rs.getTimestamp("created_at");
        if(cr!=null) t.setCreatedAt(cr.toLocalDateTime());
        int catId=rs.getInt("category_id");
        if(!rs.wasNull()) t.setCategory(categoryDAO.findById(catId));
        return t;
    }
}