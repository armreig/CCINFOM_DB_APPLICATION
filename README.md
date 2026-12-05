# Taft Academic Library Network: Circulation and Inventory System

A relational database and Java Swing desktop application built with **MySQL 8.0+ (InnoDB)** and **Java (JDBC)** for *Introduction to Database Systems (CCINFOM)*.

## Repository Structure
- `database/`: MySQL schema and seed script (`Cabrera_LibManagementDB.sql`), analytical SQL queries, and MySQL Workbench model.
- `docs/`: Updated Project Case Specification (`Taft_Academic_Library_Network_Project_Case_Updated-v2.docx`).
- `src/`: Java Swing desktop GUI (`ui/`), Data Access Objects (`dao/`), 3NF entity models (`model/`), security/validation utilities (`util/`), and `MainApp.java`.

## Database Architecture (`cabrera_libmanagementdb`)
Contains **10,150 connected records** across six normalized (3NF) tables:
1. `authors` (`AUT-0001` to `AUT-1000`): 1,000 primary author records.
2. `books` (`BOK-0001` to `BOK-2000`): 2,000 bibliographic catalog titles and shelf call numbers.
3. `book_copies` (`CPY-0001` to `CPY-6000`): 6,000 barcoded physical volumes and live shelf statuses.
4. `members` (`MEM-0001` to `MEM-0500`): 500 students, faculty, clerks, and admins with SHA-256 credentials.
5. `loans` (`LON-0001` to `LON-0500`): 500 borrowing transactions, due dates, renewals, and return dates.
6. `fines` (`FIN-0001` to `FIN-0150`): 150 overdue and damaged book penalty records.

## Key Features
- **Java Swing Desktop GUI:** Card-based login screen, sidebar navigation, live KPI summary cards, semantic status tables, and one-click CSV report export.
- **ACID Multi-Table Transactions:** Atomic book checkouts and check-in physical condition inspections that automatically generate `OVERDUE` (`PHP 10.00/day`) or `DAMAGED_BOOK` (`PHP 250.00`) fines.
- **Security and Privacy:** SHA-256 password verification, Role-Based Access Control (`ADMIN`, `CLERK`, `FACULTY`, `STUDENT`), `PreparedStatement` parameterization, and PII masking for non-Admin viewers.
- **Analytical Reports:** Includes all 4 module reports plus 2 subquery reports (Zero-Stock High-Demand Procurement and Department-by-Genre Circulation Share Matrix).

## Setup and Running Instructions
1. **Load MySQL Database:** Open `database/Cabrera_LibManagementDB.sql` in MySQL Workbench and execute the script to create `cabrera_libmanagementdb`.
2. **Configure JDBC Connection:** Duplicate `src/util/DBConnection.example.java`, rename the copy to `DBConnection.java`, and enter your local MySQL password. Place `mysql-connector-j-*.jar` inside `lib/`.
3. **Compile and Run (Windows PowerShell):**
   ```powershell
   javac -encoding UTF-8 -cp "lib\*" -d bin src\model\*.java src\util\*.java src\dao\*.java src\ui\*.java src\MainApp.java
   java -cp "bin;lib\*" MainApp

## Default Seed Password
- **Library@2026** (for example, MEM-0001 for Admin, MEM-0006 for Clerk, or MEM-0021 for Student).