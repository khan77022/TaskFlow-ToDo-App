# Task Manager — MySQL JDBC Setup Guide

## Project Files
```
TaskManagerUI.java   ← Main UI (run this)
DatabaseManager.java ← DB connection & auto-setup
TaskDAO.java         ← All SQL queries (INSERT/SELECT/UPDATE/DELETE)
Task.java            ← Task model
setup.sql            ← Optional: manual DB setup script
```

---

## Step 1 — Configure your MySQL credentials

Open `DatabaseManager.java` and update lines 8–12:

```java
private static final String HOST     = "localhost";
private static final String PORT     = "3306";
private static final String DATABASE = "task_manager_db";
private static final String USER     = "root";
private static final String PASSWORD = "your_password_here";   // <-- change this
```

---

## Step 2 — Download MySQL JDBC Driver

1. Go to: https://dev.mysql.com/downloads/connector/j/
2. Select **Platform Independent** → download the ZIP
3. Extract and find `mysql-connector-j-*.jar`
4. Place the JAR in your project folder (same folder as .java files)

---

## Step 3 — Compile

```bash
# Windows
javac -cp ".;mysql-connector-j-*.jar" *.java

# macOS / Linux
javac -cp ".:mysql-connector-j-*.jar" *.java
```

---

## Step 4 — Run

```bash
# Windows
java -cp ".;mysql-connector-j-*.jar" TaskManagerUI

# macOS / Linux
java -cp ".:mysql-connector-j-*.jar" TaskManagerUI
```

---

## What the app does automatically

- Creates `task_manager_db` database if it doesn't exist
- Creates the `tasks` table if it doesn't exist
- Loads all saved tasks from MySQL on startup
- Saves every Add / Complete / Delete directly to MySQL
- Shows a status bar at the bottom confirming each DB operation

---

## MySQL Table Structure

```sql
CREATE TABLE tasks (
    id          INT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(255)  NOT NULL,
    priority    VARCHAR(20)   NOT NULL,
    status      VARCHAR(20)   NOT NULL DEFAULT 'Pending',
    due_date    DATETIME      NOT NULL,
    created_at  DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP
);
```

---

## In IntelliJ IDEA (easier setup)

1. File → Project Structure → Libraries → + → Java
2. Select your `mysql-connector-j-*.jar`
3. Click Apply → OK
4. Run `TaskManagerUI.java` normally
