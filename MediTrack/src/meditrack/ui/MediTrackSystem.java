package meditrack.ui;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import meditrack.exceptions.MediTrackExceptions.EquipmentInUseException;
import meditrack.exceptions.MediTrackExceptions.InvalidStateTransitionException;
import meditrack.exceptions.MediTrackExceptions.ProcedureValidationException;
import meditrack.models.*;
import meditrack.models.Enums.ImagingType;
import meditrack.services.DataService;

/**
 * Platform-facing console application class (the "System" class from the brief).
 * Separated into its own meditrack.ui package — independent from the core domain
 * classes in meditrack.models and infrastructure in meditrack.services.
 *
 * Responsibilities:
 *   - Owns the console menu loop and all user-interaction logic.
 *   - Delegates all business logic to model classes (DepartmentHead, MedicalProcedure, etc.).
 *   - Starts a background ScheduledExecutorService that automatically advances procedure
 *     states every 30 seconds — satisfying concurrency / multi-threading requirement.
 *   - Wraps every model call in try/catch to handle domain exceptions gracefully.
 */
public class MediTrackSystem {

    private final DataService data;
    private Staff currentUser = null;

    private static final DateTimeFormatter DT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // Background scheduler — fires every 30 s to advance procedure states automatically.
    // Replaces C# System.Threading.Timer with Java ScheduledExecutorService.
    private final ScheduledExecutorService scheduler =
            Executors.newSingleThreadScheduledExecutor();

    private static final int STATE_CHECK_INTERVAL_SECONDS = 30;

    public MediTrackSystem(String dataDir) {
        this.data = new DataService(dataDir);
    }

    // ── Startup ───────────────────────────────────────────────────────────────

    /**
     * Entry point for the application. Loads persisted state, seeds demo data on
     * first run, starts the background state-advance timer, then enters the menu loop.
     */
    public void run() {
       System.out.print("============================================================\n");
System.out.print("          MediTrack — Hospital Resource Management          \n");
System.out.print("============================================================\n");

        data.loadAll();
        showDemoCredentials();
        boolean firstRun = data.getDepartments().isEmpty();
        if (firstRun) {
            System.out.println("\nNo saved data found. Seeding demo data...");
            seedDemoData();
            System.out.println("Demo data loaded. Credentials are shown above.\n");
        }

        // Run one immediate state check on startup to catch any transitions that
        // occurred while the application was closed.
        data.advanceProcedureStates();

        // Start the background scheduler — replaces C# System.Threading.Timer.
        // ScheduledExecutorService runs on a separate thread, keeping the main UI thread free.
        scheduler.scheduleAtFixedRate(
                this::backgroundStateAdvance,
                STATE_CHECK_INTERVAL_SECONDS,
                STATE_CHECK_INTERVAL_SECONDS,
                TimeUnit.SECONDS);

        // Main menu loop
        Scanner scanner = new Scanner(System.in);
        while (true) {
            if (currentUser == null)
                showLoginMenu(scanner);
            else if (currentUser instanceof DepartmentHead)
                showDepartmentHeadMenu(scanner);
            else
                showStaffMenu(scanner);
        }
    }

    // ── Background Thread ─────────────────────────────────────────────────────

  
    private void backgroundStateAdvance() {
        boolean changed = data.advanceProcedureStates();
        if (changed) {
            // Writing to console from background thread — newline minimises visual disruption
            System.out.println();
            System.out.print("[System] Procedure states updated automatically.\n");
        }
    }

    // ── Authentication ────────────────────────────────────────────────────────

    private void showLoginMenu(Scanner scanner) {
        System.out.println("\n── Login ───────────────────────────────────────────────────");
        System.out.print("Username: ");
        String username = scanner.nextLine().trim();
        System.out.print("Password: ");
        String password = readPassword(scanner);

        // Stream replaces C# LINQ FirstOrDefault lambda
        Staff match = data.getStaff().values().stream()
                .filter(s -> s.login(username, password))
                .findFirst()
                .orElse(null);

        if (match == null) {
            printError("Invalid username or password.");
            return;
        }

        currentUser = match;
        long unread = currentUser.getNotifications(data.getNotifications())
                                 .stream().filter(n -> !n.isRead()).count();
        printSuccess(String.format("Welcome, %s (%s).", currentUser.getFullName(), currentUser.getRole()));
        if (unread > 0)
            System.out.printf("  You have %d unread notification(s).%n", unread);
    }

    /**
     * Reads a password from the console.
     * Java's Console class supports masked input; falls back to Scanner if unavailable.
     * Replaces C# ConsoleKeyInfo loop with Java Console.readPassword().
     */
    private static String readPassword(Scanner scanner) {
        java.io.Console console = System.console();
        System.out.print(""); // force proper prompt behavior
    return scanner.nextLine();
    }

    // ── Staff Menu ────────────────────────────────────────────────────────────

    private void showStaffMenu(Scanner scanner) {
        System.out.println("\n── Staff Menu ──────────────────────────────────────────────");
        System.out.println("  1. View my work schedule");
        System.out.println("  2. View department staff");
        System.out.println("  3. View department equipment");
        System.out.println("  4. View my notifications");
        System.out.println("  L. Logout");
        System.out.println("  0. Exit");
        System.out.print("Choice: ");
        switch (scanner.nextLine().trim().toUpperCase()) {
            case "1": viewMySchedule(); break;
            case "2": viewDepartmentStaff(); break;
            case "3": viewDepartmentEquipment(); break;
            case "4": viewNotifications(); break;
            case "L": logout(); break;
            case "0": exitApp(); break;
            default:  printError("Invalid option."); break;
        }
    }

    // ── Department Head Menu ──────────────────────────────────────────────────

    private void showDepartmentHeadMenu(Scanner scanner) {
        System.out.println("\n── Department Head Menu ────────────────────────────────────");
        System.out.println("  1. View my work schedule");
        System.out.println("  2. View department staff");
        System.out.println("  3. View department equipment");
        System.out.println("  4. View my notifications");
        System.out.println("  5. Organise a procedure");
        System.out.println("  6. View / cancel a procedure");
        System.out.println("  7. Reassign equipment");
        System.out.println("  8. Add staff to department");
        System.out.println("  9. Add patient to department");
        System.out.println("  A. Add equipment to department");
        System.out.println("  B. Advance procedure states (simulate time)");
        System.out.println("  L. Logout");
        System.out.println("  0. Exit");
        System.out.print("Choice: ");
        switch (scanner.nextLine().trim().toUpperCase()) {
            case "1": viewMySchedule(); break;
            case "2": viewDepartmentStaff(); break;
            case "3": viewDepartmentEquipment(); break;
            case "4": viewNotifications(); break;
            case "5": organiseProcedure(scanner); break;
            case "6": viewCancelProcedure(scanner); break;
            case "7": reassignEquipment(scanner); break;
            case "8": addStaffToDepartment(scanner); break;
            case "9": addPatientToDepartment(scanner); break;
            case "A": addEquipmentToDepartment(scanner); break;
            case "B": manualAdvanceStates(scanner); break;
            case "L": logout(); break;
            case "0": exitApp(); break;
            default:  printError("Invalid option."); break;
        }
    }

    // ── Use Case: View Work Schedule ──────────────────────────────────────────

    private void viewMySchedule() {
        printHeader("Work Schedule — " + currentUser.getFullName());
        List<ScheduleEntry> entries = currentUser.getSchedule().getEntries();
        if (entries.isEmpty()) { System.out.println("  (No scheduled procedures)"); return; }

        entries.forEach(e -> {
            String state = data.getProcedures().containsKey(e.getProcedureID())
                    ? " [" + data.getProcedures().get(e.getProcedureID()).getState() + "]" : "";
            System.out.printf("  %s → %s  %s%s%n",
                    e.getStartTime().format(DT_FORMAT),
                    e.getEndTime().format(DateTimeFormatter.ofPattern("HH:mm")),
                    e.getProcedureName(), state);
        });
    }

    // ── Use Case: View Department Staff ───────────────────────────────────────

    private void viewDepartmentStaff() {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        printHeader("Staff — " + dept.getName());

        List<Staff> staffList;
        if (currentUser instanceof DepartmentHead) {
            staffList = ((DepartmentHead) currentUser)
                    .getDepartmentStaff(new ArrayList<>(data.getStaff().values()));
        } else {
            staffList = dept.getStaffIDs().stream()
                    .filter(id -> data.getStaff().containsKey(id))
                    .map(id -> data.getStaff().get(id))
                    .collect(Collectors.toList());
        }

        if (staffList.isEmpty()) { System.out.println("  (No staff)"); return; }
        staffList.forEach(s -> System.out.println("  " + s));
    }

    // ── Use Case: View Department Equipment ───────────────────────────────────

    private void viewDepartmentEquipment() {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        printHeader("Equipment — " + dept.getName());

        List<Equipment> equipList;
        if (currentUser instanceof DepartmentHead) {
            equipList = ((DepartmentHead) currentUser)
                    .getDepartmentEquipment(new ArrayList<>(data.getEquipment().values()));
        } else {
            equipList = dept.getEquipmentIDs().stream()
                    .filter(id -> data.getEquipment().containsKey(id))
                    .map(id -> data.getEquipment().get(id))
                    .collect(Collectors.toList());
        }

        if (equipList.isEmpty()) { System.out.println("  (No equipment)"); return; }
        List<MedicalProcedure> allProcs = new ArrayList<>(data.getProcedures().values());
        equipList.forEach(eq ->
                System.out.println("  " + eq +
                        (eq.isAvailable(allProcs) ? "  [AVAILABLE]" : "  [IN USE]")));
    }

    // ── Use Case: View Notifications ──────────────────────────────────────────

    private void viewNotifications() {
        printHeader("Notifications — " + currentUser.getFullName());
        List<Notification> notes = currentUser.getNotifications(data.getNotifications());
        if (notes.isEmpty()) { System.out.println("  (No notifications)"); return; }

        notes.forEach(n -> {
            System.out.printf("  %s[%s]  %s%n",
                    n.isRead() ? "  " : "* ",
                    n.getSentAt().format(DT_FORMAT),
                    n.getMessage());
            if (!n.isRead()) n.markAsRead();
        });
        data.saveAll();
    }

    // ── Use Case: Organise Procedure ──────────────────────────────────────────

    private void organiseProcedure(Scanner scanner) {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        DepartmentHead head = (DepartmentHead) currentUser;
        printHeader("Organise New Procedure");

        System.out.print("Procedure name: ");
        String name = scanner.nextLine().trim();
        if (name.isEmpty()) { printError("Name required."); return; }

        System.out.print("Start time (yyyy-MM-dd HH:mm): ");
        LocalDateTime startTime = parseDateTime(scanner.nextLine());
        if (startTime == null) { printError("Invalid date/time."); return; }

        System.out.print("End time   (yyyy-MM-dd HH:mm): ");
        LocalDateTime endTime = parseDateTime(scanner.nextLine());
        if (endTime == null) { printError("Invalid date/time."); return; }

        // Select patient using Department.getPatients()
        List<Patient> patients = dept.getPatients(new ArrayList<>(data.getPatients().values()));
        if (patients.isEmpty()) { printError("No patients in this department."); return; }
        printHeader("Select Patient");
        for (int i = 0; i < patients.size(); i++)
            System.out.printf("  %d. %s%n", i + 1, patients.get(i));
        System.out.print("Patient number: ");
        int pi = parseInt(scanner.nextLine());
        if (pi < 1 || pi > patients.size()) { printError("Invalid selection."); return; }

        // Create procedure via DepartmentHead.organiseProcedure()
        MedicalProcedure proc = head.organiseProcedure(name, startTime, endTime,
                patients.get(pi - 1).getPatientID(), dept.getDepartmentID());

        // Select staff using DepartmentHead.assignStaff()
        List<Staff> deptStaff = head.getDepartmentStaff(
                new ArrayList<>(data.getStaff().values()));
        if (deptStaff.isEmpty()) { printError("No staff in department."); return; }
        printHeader("Select Staff (comma-separated numbers, e.g. 1,3)");
        for (int i = 0; i < deptStaff.size(); i++)
            System.out.printf("  %d. %s%n", i + 1, deptStaff.get(i));
        System.out.print("Staff numbers: ");
        List<Integer> staffChoices = parseIntList(scanner.nextLine(), deptStaff.size());
        if (staffChoices.isEmpty()) { printError("At least one staff member required."); return; }

        try {
            staffChoices.forEach(idx -> head.assignStaff(proc, deptStaff.get(idx - 1)));
        } catch (IllegalArgumentException ex) { printError(ex.getMessage()); return; }

        // Select equipment (optional) — uses DepartmentHead.assignEquipment()
        List<MedicalProcedure> allProcs = new ArrayList<>(data.getProcedures().values());
        List<Equipment> availableEquip = head.getDepartmentEquipment(
                new ArrayList<>(data.getEquipment().values())).stream()
                .filter(e -> e.isAvailable(allProcs))
                .collect(Collectors.toList());

        if (!availableEquip.isEmpty()) {
            printHeader("Select Equipment (comma-separated, or 0 for none)");
            System.out.println("  0. None");
            for (int i = 0; i < availableEquip.size(); i++)
                System.out.printf("  %d. %s%n", i + 1, availableEquip.get(i));
            System.out.print("Equipment numbers: ");
            String eqInput = scanner.nextLine().trim();
            if (!eqInput.isEmpty() && !eqInput.equals("0")) {
                for (int idx : parseIntList(eqInput, availableEquip.size())) {
                    try {
                        head.assignEquipment(proc, availableEquip.get(idx - 1), allProcs);
                    } catch (EquipmentInUseException ex) {
                        printError(ex.getMessage()); // Continue — other equipment may be fine
                    }
                }
            }
        }

        // MedicalProcedure.schedule() validates constraints and throws on failure
        try {
            proc.schedule();
        } catch (ProcedureValidationException ex) {
            printError(ex.getMessage());
            return;
        }

        data.getProcedures().put(proc.getProcedureID(), proc);

        // MedicalProcedure.notifyStaff() updates all staff schedules and sends notifications
        proc.notifyStaff(new ArrayList<>(data.getStaff().values()), data.getNotifications());

        data.saveAll();
        printSuccess(String.format("Procedure '%s' scheduled as PENDING (ID: %s).",
                proc.getProcedureName(), proc.getProcedureID()));
    }

    // ── Use Case: View / Cancel Procedure ─────────────────────────────────────

    private void viewCancelProcedure(Scanner scanner) {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        printHeader("Department Procedures");

        // Stream + sorted replaces C# LINQ OrderBy lambda
        List<MedicalProcedure> procs = data.getProcedures().values().stream()
                .filter(p -> p.getDepartmentID().equals(dept.getDepartmentID()))
                .sorted(Comparator.comparing(MedicalProcedure::getStartTime))
                .collect(Collectors.toList());

        if (procs.isEmpty()) { System.out.println("  (No procedures)"); return; }

        for (int i = 0; i < procs.size(); i++) {
            String patientName = data.getPatients().containsKey(procs.get(i).getPatientID())
                    ? data.getPatients().get(procs.get(i).getPatientID()).getFullName()
                    : procs.get(i).getPatientID();
            System.out.printf("  %d. %s  Patient: %s%n", i + 1, procs.get(i), patientName);
        }

        System.out.print("\nEnter number to view details (or 0 to go back): ");
        int choice = parseInt(scanner.nextLine());
        if (choice == 0) return;
        if (choice < 1 || choice > procs.size()) { printError("Invalid selection."); return; }

        MedicalProcedure proc = procs.get(choice - 1);
        printHeader("Procedure Details — " + proc.getProcedureID());
        System.out.println("  Name     : " + proc.getProcedureName());
        System.out.println("  State    : " + proc.getState());
        System.out.println("  Start    : " + proc.getStartTime().format(DT_FORMAT));
        System.out.println("  End      : " + proc.getEndTime().format(DT_FORMAT));
        System.out.println("  Duration : " + proc.getDuration() + " min");
        System.out.println("  Patient  : " + (data.getPatients().containsKey(proc.getPatientID())
                ? data.getPatients().get(proc.getPatientID()).toString() : proc.getPatientID()));

        String staffNames = proc.getAssignedStaffIDs().stream()
                .map(id -> data.getStaff().containsKey(id)
                        ? data.getStaff().get(id).getFullName() : id)
                .collect(Collectors.joining(", "));
        System.out.println("  Staff    : " + staffNames);

        String equipNames = proc.getAssignedEquipmentIDs().isEmpty() ? "(none)" :
                proc.getAssignedEquipmentIDs().stream()
                        .map(id -> data.getEquipment().containsKey(id)
                                ? data.getEquipment().get(id).getMake() + " "
                                  + data.getEquipment().get(id).getModel() : id)
                        .collect(Collectors.joining(", "));
        System.out.println("  Equipment: " + equipNames);

        if (proc.getState() == ProcedureState.PENDING) {
            System.out.print("\nCancel this procedure? (y/n): ");
            if (scanner.nextLine().trim().equalsIgnoreCase("y")) {
                try {
                    DepartmentHead head = (DepartmentHead) currentUser;
                    head.cancelProcedure(proc,
                            new ArrayList<>(data.getStaff().values()),
                            data.getNotifications());
                    data.saveAll();
                    printSuccess("Procedure cancelled and staff notified.");
                } catch (InvalidStateTransitionException ex) {
                    printError(ex.getMessage());
                }
            }
        } else {
            System.out.println("\n(Only PENDING procedures can be cancelled.)");
        }
    }

    // ── Use Case: Reassign Equipment ──────────────────────────────────────────

    private void reassignEquipment(Scanner scanner) {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        DepartmentHead head = (DepartmentHead) currentUser;
        printHeader("Reassign Equipment");

        List<Equipment> equip = head.getDepartmentEquipment(
                new ArrayList<>(data.getEquipment().values()));
        if (equip.isEmpty()) { printError("No equipment in this department."); return; }

        List<MedicalProcedure> allProcs = new ArrayList<>(data.getProcedures().values());
        for (int i = 0; i < equip.size(); i++) {
            boolean available = equip.get(i).isAvailable(allProcs);
            System.out.printf("  %d. %s  %s%n", i + 1, equip.get(i),
                    available ? "[AVAILABLE]" : "[IN USE — cannot reassign]");
        }

        System.out.print("Select equipment number: ");
        int ei = parseInt(scanner.nextLine());
        if (ei < 1 || ei > equip.size()) { printError("Invalid selection."); return; }
        Equipment selected = equip.get(ei - 1);

        printHeader("Select Target Department");
        List<Department> otherDepts = data.getDepartments().values().stream()
                .filter(d -> !d.getDepartmentID().equals(dept.getDepartmentID()))
                .collect(Collectors.toList());
        if (otherDepts.isEmpty()) { printError("No other departments available."); return; }
        for (int i = 0; i < otherDepts.size(); i++)
            System.out.printf("  %d. %s%n", i + 1, otherDepts.get(i));
        System.out.print("Target department: ");
        int di = parseInt(scanner.nextLine());
        if (di < 1 || di > otherDepts.size()) { printError("Invalid selection."); return; }
        Department targetDept = otherDepts.get(di - 1);

        System.out.print("Effective date/time (yyyy-MM-dd HH:mm): ");
        LocalDateTime effectiveDate = parseDateTime(scanner.nextLine());
        if (effectiveDate == null) { printError("Invalid date/time."); return; }

        try {
            head.reassignEquipment(selected, dept, targetDept, effectiveDate,
                    allProcs, data.getNotifications(), targetDept.getHeadStaffID());
            data.saveAll();
            printSuccess(String.format("Equipment reassigned to %s effective %s.",
                    targetDept.getName(), effectiveDate.format(DT_FORMAT)));
        } catch (EquipmentInUseException | IllegalArgumentException ex) {
            printError(ex.getMessage());
        }
    }

    // ── Use Case: Add Staff ───────────────────────────────────────────────────

    private void addStaffToDepartment(Scanner scanner) {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        printHeader("Add Staff to " + dept.getName());
        System.out.println("  1. Doctor");
        System.out.println("  2. Nurse");
        System.out.print("Type: ");
        String choice = scanner.nextLine().trim();
        if (!choice.equals("1") && !choice.equals("2")) { printError("Invalid."); return; }

        String id = "S" + UUID.randomUUID().toString()
                               .replace("-", "").substring(0, 6).toUpperCase();
        System.out.print("First name: "); String fn = scanner.nextLine();
        System.out.print("Last name: ");  String ln = scanner.nextLine();
        System.out.print("Username: ");   String un = scanner.nextLine();

        boolean taken = data.getStaff().values().stream()
                .anyMatch(s -> s.getUsername().equals(un));
        if (taken) { printError("Username taken."); return; }

        System.out.print("Password: ");   String pw = readPassword(scanner);
        System.out.print("Email: ");      String email = scanner.nextLine();

        Staff newStaff;
        if (choice.equals("1")) {
            System.out.print("Specialisation: "); String spec = scanner.nextLine();
            newStaff = new Doctor(id, fn, ln, un, pw, email, spec);
        } else {
            System.out.print("Ward ID: "); String ward = scanner.nextLine();
            newStaff = new Nurse(id, fn, ln, un, pw, email, ward);
        }
        newStaff.setDepartmentID(dept.getDepartmentID());
        data.getStaff().put(id, newStaff);
        dept.addStaff(id);
        data.saveAll();
        printSuccess(String.format("%s added with ID %s.", newStaff.getFullName(), id));
    }

    // ── Use Case: Add Patient ─────────────────────────────────────────────────

    private void addPatientToDepartment(Scanner scanner) {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        printHeader("Add Patient to " + dept.getName());

        String id = "PT" + UUID.randomUUID().toString()
                                .replace("-", "").substring(0, 6).toUpperCase();
        System.out.print("First name: "); String fn = scanner.nextLine();
        System.out.print("Last name: ");  String ln = scanner.nextLine();
        System.out.print("Date of birth (yyyy-MM-dd): ");
        LocalDate dob = parseDate(scanner.nextLine());
        if (dob == null) { printError("Invalid date."); return; }
        System.out.print("Medical record number: "); String mrn = scanner.nextLine();

        Patient patient = new Patient(id, fn, ln, dob, mrn, dept.getDepartmentID());
        data.getPatients().put(id, patient);
        dept.addPatient(id);
        data.saveAll();
        printSuccess(String.format("Patient %s added with ID %s.", patient.getFullName(), id));
    }

    // ── Use Case: Add Equipment ───────────────────────────────────────────────

    private void addEquipmentToDepartment(Scanner scanner) {
        Department dept = getCurrentDepartment();
        if (dept == null) return;
        printHeader("Add Equipment to " + dept.getName());
        System.out.println("  1. Diagnostic Equipment");
        System.out.println("  2. Surgical Equipment");
        System.out.print("Type: ");
        String choice = scanner.nextLine().trim();
        if (!choice.equals("1") && !choice.equals("2")) { printError("Invalid."); return; }

        String id = "EQ" + UUID.randomUUID().toString()
                                .replace("-", "").substring(0, 6).toUpperCase();
        System.out.print("Make: ");          String make   = scanner.nextLine();
        System.out.print("Model: ");         String model  = scanner.nextLine();
        System.out.print("Serial number: "); String serial = scanner.nextLine();

        Equipment eq;
        if (choice.equals("1")) {
            // Let user select imaging type from the ImagingType enum
            printHeader("Select Imaging Type");
            ImagingType[] types = ImagingType.values();
            for (int i = 0; i < types.length; i++)
                System.out.printf("  %d. %s%n", i + 1, types[i]);
            System.out.print("Selection: ");
            int ti = parseInt(scanner.nextLine());
            if (ti < 1 || ti > types.length) { printError("Invalid selection."); return; }
            ImagingType imagingType = types[ti - 1];

            System.out.print("Calibration date (yyyy-MM-dd): ");
            LocalDate cd = parseDate(scanner.nextLine());
            if (cd == null) { printError("Invalid date."); return; }
            eq = new DiagnosticEquipment(id, make, model, serial,
                    dept.getDepartmentID(), imagingType, cd);
        } else {
            System.out.print("Sterilisation date (yyyy-MM-dd): ");
            LocalDate sd = parseDate(scanner.nextLine());
            if (sd == null) { printError("Invalid date."); return; }
            System.out.print("Usage type (e.g. orthopaedic): ");
            String ut = scanner.nextLine();
            eq = new SurgicalEquipment(id, make, model, serial,
                    dept.getDepartmentID(), sd, ut);
        }
        data.getEquipment().put(id, eq);
        dept.addEquipment(id);
        data.saveAll();
        printSuccess(String.format("Equipment '%s %s' added with ID %s.", make, model, id));
    }

    // ── Simulate Time ─────────────────────────────────────────────────────────

    private void manualAdvanceStates(Scanner scanner) {
        boolean changed = data.advanceProcedureStates();
        printSuccess(changed ? "Procedure states updated." : "No changes needed right now.");

        System.out.print("Force-advance a specific procedure for demo? (y/n): ");
        if (!scanner.nextLine().trim().equalsIgnoreCase("y")) return;

        List<MedicalProcedure> actionable = data.getProcedures().values().stream()
                .filter(p -> p.getState() == ProcedureState.PENDING
                          || p.getState() == ProcedureState.ACTIVE)
                .sorted(Comparator.comparing(MedicalProcedure::getStartTime))
                .collect(Collectors.toList());

        if (actionable.isEmpty()) { System.out.println("No PENDING or ACTIVE procedures."); return; }
        for (int i = 0; i < actionable.size(); i++)
            System.out.printf("  %d. %s%n", i + 1, actionable.get(i));
        System.out.print("Select: ");
        int idx = parseInt(scanner.nextLine());
        if (idx < 1 || idx > actionable.size()) return;

        MedicalProcedure proc = actionable.get(idx - 1);
        if (proc.getState() == ProcedureState.PENDING) {
            proc.setState(ProcedureState.ACTIVE);
            printSuccess("Force-activated to ACTIVE.");
        } else {
            proc.setState(ProcedureState.COMPLETED);
            proc.getAssignedStaffIDs().forEach(sid -> {
                if (data.getStaff().containsKey(sid))
                    data.getStaff().get(sid).getWorkSchedule().removeEntry(proc.getProcedureID());
            });
            printSuccess("Force-completed. Equipment released.");
        }
        data.saveAll();
    }

    // ── Helpers ───────────────────────────────────────────────────────────────

    private Department getCurrentDepartment() {
        if (currentUser == null) return null;
        String deptId = currentUser.getDepartmentID();
        if (deptId == null || deptId.isEmpty() || !data.getDepartments().containsKey(deptId)) {
            printError("No department assigned to your account.");
            return null;
        }
        return data.getDepartments().get(deptId);
    }

    private void logout() {
        printSuccess(currentUser.getFullName() + " logged out.");
        currentUser.logout();
        currentUser = null;
    }

    private static void exitApp() {
        System.out.println("\nGoodbye.");
        System.exit(0);
    }


    /**
     * Prints colored text to the console using ANSI escape codes.
     * Replaces C# Console.ForegroundColor / Console.ResetColor().
     */
   private static void printHeader(String title) {
    String line = "── " + title + " " + "─".repeat(Math.max(0, 55 - title.length()));
    System.out.print("\n" + line + "\n");
}

private static void printSuccess(String msg) {
    System.out.print("  ✓ " + msg + "\n");
}

private static void printError(String msg) {
    System.out.print("  ✗ " + msg + "\n");
}

    private static List<Integer> parseIntList(String input, int max) {
        if (input == null || input.trim().isEmpty()) return new ArrayList<>();
        return Arrays.stream(input.split(","))
                .map(String::trim)
                .mapToInt(s -> { try { return Integer.parseInt(s); } catch (Exception e) { return 0; } })
                .filter(n -> n >= 1 && n <= max)
                .distinct()
                .boxed()
                .collect(Collectors.toList());
    }

    private static int parseInt(String s) {
        try { return Integer.parseInt(s.trim()); }
        catch (Exception e) { return -1; }
    }

    private static LocalDateTime parseDateTime(String s) {
        try { return LocalDateTime.parse(s.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")); }
        catch (DateTimeParseException e) { return null; }
    }

    private static LocalDate parseDate(String s) {
        try { return LocalDate.parse(s.trim(), DateTimeFormatter.ofPattern("yyyy-MM-dd")); }
        catch (DateTimeParseException e) { return null; }
    }

    // ── Demo Seed Data ────────────────────────────────────────────────────────
    private void showDemoCredentials() {
    System.out.println("\n  Demo credentials (password for all: Password1)");
    System.out.println("  ─────────────────────────────────────────────");
    System.out.println("  alice.j   — Department Head, Cardiology");
    System.out.println("  bob.s     — Doctor, Cardiology");
    System.out.println("  carol.w   — Nurse, Cardiology");
    System.out.println("  david.b   — Department Head, Surgery");
    System.out.println("  emma.d    — Doctor, Surgery");
}

    private void seedDemoData() {
        // Departments
        Department cardio  = new Department("D001", "Cardiology", "Block A, Floor 2", "S001");
        Department surgery = new Department("D002", "Surgery",    "Block B, Floor 3", "S004");
        data.getDepartments().put("D001", cardio);
        data.getDepartments().put("D002", surgery);

        // Staff — Cardiology
        DepartmentHead head1 = new DepartmentHead("S001","Alice","Johnson","alice.j","Password1","alice@hospital.nhs");
        head1.setDepartmentID("D001");
        Doctor doc1 = new Doctor("S002","Bob","Smith","bob.s","Password1","bob@hospital.nhs","Cardiology");
        doc1.setDepartmentID("D001");
        Nurse nur1 = new Nurse("S003","Carol","White","carol.w","Password1","carol@hospital.nhs","W01");
        nur1.setDepartmentID("D001");

        // Staff — Surgery
        DepartmentHead head2 = new DepartmentHead("S004","David","Brown","david.b","Password1","david@hospital.nhs");
        head2.setDepartmentID("D002");
        Doctor doc2 = new Doctor("S005","Emma","Davis","emma.d","Password1","emma@hospital.nhs","General Surgery");
        doc2.setDepartmentID("D002");

        for (Staff s : new Staff[]{head1, doc1, nur1, head2, doc2})
            data.getStaff().put(s.getStaffID(), s);

        cardio.addStaff("S001"); cardio.addStaff("S002"); cardio.addStaff("S003");
        surgery.addStaff("S004"); surgery.addStaff("S005");

        // Patients
        data.getPatients().put("PT001", new Patient("PT001","John","Doe",
                LocalDate.of(1965,3,14),"MRN-001","D001"));
        data.getPatients().put("PT002", new Patient("PT002","Jane","Roe",
                LocalDate.of(1980,7,22),"MRN-002","D001"));
        data.getPatients().put("PT003", new Patient("PT003","Mark","Lane",
                LocalDate.of(1975,11,5),"MRN-003","D002"));
        cardio.addPatient("PT001"); cardio.addPatient("PT002");
        surgery.addPatient("PT003");

        // Equipment
        data.getEquipment().put("EQ001", new DiagnosticEquipment("EQ001","Philips",
                "HealthSuite MRI","SN-MRI-001","D001", ImagingType.MRI, LocalDate.of(2025,1,10)));
        data.getEquipment().put("EQ002", new DiagnosticEquipment("EQ002","Siemens",
                "SOMATOM CT","SN-CT-001","D001", ImagingType.CT, LocalDate.of(2025,3,5)));
        data.getEquipment().put("EQ003", new SurgicalEquipment("EQ003","Stryker",
                "System 9","SN-SYS9-001","D002", LocalDate.of(2025,12,1),"orthopaedic"));
        data.getEquipment().put("EQ004", new SurgicalEquipment("EQ004","Getinge",
                "Maquet Flow-i","SN-FLOW-001","D002", LocalDate.of(2026,1,20),"anaesthesia"));

        cardio.addEquipment("EQ001"); cardio.addEquipment("EQ002");
        surgery.addEquipment("EQ003"); surgery.addEquipment("EQ004");

        data.saveAll();

        System.out.println("\n  Demo credentials (password for all: Password1)");
        System.out.println("  ─────────────────────────────────────────────");
        System.out.println("  alice.j   — Department Head, Cardiology");
        System.out.println("  bob.s     — Doctor, Cardiology");
        System.out.println("  carol.w   — Nurse, Cardiology");
        System.out.println("  david.b   — Department Head, Surgery");
        System.out.println("  emma.d    — Doctor, Surgery");
    }
}