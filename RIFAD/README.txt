RIFAD - Automated Loan Approval & Disbursement System
Java + JavaFX with File / MySQL / Oracle storage (built-in mock database servers, nothing to install). Strategy pattern (eligibility rules), State pattern (application lifecycle).

HOW TO OPEN IN ECLIPSE
1. File > Import > General > Existing Projects into Workspace > select the RIFAD folder.
2. Download the JavaFX SDK (gluonhq.com/products/javafx) and unzip it. Note its lib folder.
3. Right-click the project > Build Path > Configure Build Path > Libraries > Classpath > Add External JARs...
   and add every .jar inside <javafx-sdk>/lib.
4. Do NOT create a module-info.java.

HOW TO RUN THE APP (rifad.Main)
Run > Run Configurations > Java Application > Main class: rifad.Main > Arguments tab > VM arguments:
  --module-path "<javafx-sdk>/lib" --add-modules javafx.controls
(Example: --module-path "C:\javafx-sdk-21\lib" --add-modules javafx.controls)

STORAGE
  At start-up a window asks where to keep the data: File, MySQL or Oracle. Close the program, run it again and choose
  the same storage: customers, applications, decisions, disbursements and the admin's rule changes are loaded back.
  Data is kept in the folder rifad_data (next to the project). Delete that folder to start from nothing.
  Admin > Database Console: run SQL (SELECT/INSERT/UPDATE/DELETE, CREATE/ALTER/DROP, GRANT/REVOKE) on the database.
  Demo: SELECT * FROM Student, then GRANT SELECT, INSERT ON Student TO user1, switch "Run as" to user1,
  and run a command that was not granted: it is denied. See STORAGE_GUIDE.md.

LOGIN
  Admin:    admin@rifad.com / Admin@123
  Customer: ali@mail.com / Pass1234   (demo data: also sara@mail.com / Sara1234, bilal@mail.com / Bilal1234)
  The two "demo" buttons on the login screen fill these in.
  Demo data is created by rifad.DemoData; remove the DemoData.load(ctx) line in Main for an empty system.
  Registration: CNIC 13 digits (dashes allowed), phone 11 digits, password 8+ chars with a letter and a digit,
  credit score 300-850.

OTHER PROGRAMS (no JavaFX needed)
  rifad.BackendCheck           console test of the use cases, prints PASS/FAIL
  rifad.employee.EmployeeDemo  Deliverable 4 payroll console menu (option 4 loads the sample data)

PACKAGES
  rifad.model       User/Admin/Customer, LoanApplication, Decision, DisbursementLog, ...
  rifad.state       ApplicationState, AbstractApplicationState + Submitted, UnderReview, Approved, Rejected, Disbursed
  rifad.strategy    EligibilityStrategy, EligibilityRule, Auto/Personal/HomeLoanRule
  rifad.persistence PersistenceHandler (interface), File/MySQL/Oracle handlers, mock database + SQL engine
  rifad.repository  UserRepository, ApplicationRepository
  rifad.service     EligibilityService
  rifad.controller  Auth, Profile, LoanApplication, Disbursement, EligibilityRule controllers, Validator
  rifad.ui          JavaFX screens (they only talk to controllers)
                    LoginScreen, RegisterScreen, DashboardShell (sidebar layout),
                    CustomerDashboard, AdminDashboard, DetailsDialog, UiKit, TableHelper, rifad.css, logo.png
  rifad.employee    Employee, Faculty, Staff, ResearchAssistant, EmployeeService, EmployeeDemo
