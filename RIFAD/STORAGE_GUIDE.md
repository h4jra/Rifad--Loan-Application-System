# RIFAD - Database connection: how it works

## What was added (package `rifad.persistence`)

| Class | Role (lecture slide) |
|---|---|
| `PersistenceHandler` (interface) | The stable interface the repositories use - "write to interfaces" (slide 41) |
| `RowStoreHandler` (abstract) | What to save/load, in what order. Subclasses only say *how* one row is stored |
| `FilePersistenceHandler` | Option 1: CSV files in `rifad_data/files/` |
| `SqlPersistenceHandler` (abstract) | Builds the CREATE / INSERT / UPDATE / SELECT / DELETE text; subclasses give vendor column types |
| `MySQLHandler`, `OracleHandler` | Options 2 and 3 (`VARCHAR/INT/DOUBLE` vs `VARCHAR2/NUMBER`) |
| `DbConnection`, `ConnectionFactory` | A session with a database: `execute`, `executeQuery`, `executeUpdate`, `close` |
| `JdbcConnection` | Real JDBC exactly as slides 11-12 (`Class.forName`, `DriverManager.getConnection`, `Statement`) |
| `mockdb.MockDatabase` / `SqlEngine` | The **mock database** your sir asked for (see below) |
| `Schema`, `RecordMapper` | The tables (from the Domain Model) and object <-> row conversion |
| `NoPersistenceHandler` | Keeps data in memory only, used by `BackendCheck` |

Repositories (`UserRepository`, `ApplicationRepository`) call the handler after every change;
`AppContext` loads everything back at start-up. Controllers (UC1, UC3, UC4/5/6) were only given a one-line
`update(...)` call each - the use-case logic did not change.

## The mock database

A small database server written in Java, saved to `rifad_data/mysql_mock.db` / `oracle_mock.db`.
A new one starts with the lecture table **Student with 10 rows**:

`StudentID, Name, Age` - Ali, Sara, Ahmed, Fatima, Usman, Ayesha, Hassan, Zainab, Bilal, Hira.

It runs the commands from the slides:
- **DDL**: `CREATE TABLE` (types, NOT NULL, PRIMARY KEY, FOREIGN KEY ... REFERENCES, DEFAULT, UNIQUE), `ALTER TABLE ADD / DROP COLUMN`, `DROP TABLE`, `TRUNCATE TABLE`
- **DML**: `INSERT`, `SELECT` (columns, `*`, WHERE with AND/OR/NOT/LIKE/IN/BETWEEN/IS NULL, ORDER BY, LIMIT, COUNT/SUM/AVG/MIN/MAX), `UPDATE`, `DELETE`
- **DCL**: `GRANT`, `REVOKE` on SELECT/INSERT/UPDATE/DELETE. Users: `admin` (everything) and `user1` (nothing until granted)
- Also `SHOW TABLES`, `DESCRIBE table`. Primary-key, NOT NULL and foreign-key rules are enforced.
- Not supported (say so if asked): JOIN, GROUP BY, subqueries.

## Step by step: running the demo

1. Run `Main`. A dialog asks **where to store data**: File / MySQL / Oracle. Choose MySQL (or Oracle).
2. Register a customer, apply for a loan, log out, **close the program**.
3. Run again, choose the same storage: the customer, application, decision and disbursement are loaded back.
4. Log in as admin (`admin@rifad.com` / `Admin@123`) -> tab **Database Console**.
5. Show the sir the slide commands (pick them from "Example commands..."):
   - `SELECT * FROM Student` (10 rows) -> `UPDATE Student SET Age = 21 WHERE StudentID = 1`
   - `ALTER TABLE Student ADD Email VARCHAR(100)`
   - `GRANT SELECT, INSERT ON Student TO user1` -> change "Run as" to `user1` and run a SELECT -> back to admin, `REVOKE INSERT ...` -> user1 INSERT is denied
   - `SELECT * FROM users`, `SELECT * FROM applications` show RIFAD's own data stored by the app.

## Using a real MySQL / Oracle server instead of the mock

Add the driver jar to the build path (Connector/J or ojdbc) and in `StorageChoiceDialog` use
`new MySQLHandler("jdbc:mysql://localhost:3306/rifad", "user", "password")` or
`new OracleHandler("jdbc:oracle:thin:@localhost:1521:XE", "user", "password")`. Nothing else changes.
(The real-JDBC path could not be run here - no server or driver - only compiled.)

## OOP / design points visible in this part (for the rubric)
- **Abstraction**: `PersistenceHandler` interface, `RowStoreHandler` and `SqlPersistenceHandler` abstract classes.
- **Inheritance**: `PersistenceHandler` <- `RowStoreHandler` <- `FilePersistenceHandler` / `SqlPersistenceHandler` <- `MySQLHandler` / `OracleHandler`.
- **Polymorphism**: repositories call `persistence.saveUser(...)`; `User.toRecord()` is overridden by `Customer`; no `instanceof` used.
- **Encapsulation**: password only stored as hash; mock tables private to `MockDatabase`.
- **Patterns**: Factory (`ApplicationStates`, `ConnectionFactory`), Strategy-style swappable storage.
