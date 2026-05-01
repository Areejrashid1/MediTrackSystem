package meditrack.services;

import java.io.*;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import meditrack.models.*;

/**
 * Manages persistent storage and in-memory access to all MediTrack system data.
 *
 * Storage method: Java Object Serialisation via ObjectOutputStream/ObjectInputStream.
 * The entire SystemState object graph is written to a single binary file (meditrack.ser).
 *
 * Thread safety: all public methods acquire the 'lock' monitor so the background
 * state-advance timer (on a separate thread) cannot corrupt in-memory state while
 * the main thread is responding to menu input.
 */
public class DataService {

    private final String serPath;
    private SystemState state;

    /**
     * Lock object — all public methods synchronize on this before reading or writing state.
     * Satisfies concurrency support for time-sensitive transitions.
     */
    private final Object lock = new Object();

    // ── Exposed Collections (thread-safe pass-through to SystemState) ─────────

    /** All departments, keyed by departmentID. */
    public Map<String, Department> getDepartments() {
        synchronized (lock) { return state.departments; }
    }

    /** All staff (Doctor, Nurse, DepartmentHead), keyed by staffID. */
    public Map<String, Staff> getStaff() {
        synchronized (lock) { return state.staff; }
    }

    /** All patients, keyed by patientID. */
    public Map<String, Patient> getPatients() {
        synchronized (lock) { return state.patients; }
    }

    /** All equipment (Diagnostic, Surgical), keyed by equipmentID. */
    public Map<String, Equipment> getEquipment() {
        synchronized (lock) { return state.equipment; }
    }

    /** All procedures in any state, keyed by procedureID. */
    public Map<String, MedicalProcedure> getProcedures() {
        synchronized (lock) { return state.procedures; }
    }

    /** System-wide notification list. */
    public List<Notification> getNotifications() {
        synchronized (lock) { return state.notifications; }
    }

    // ── Constructor ───────────────────────────────────────────────────────────

    /**
     * Initialises the data service, pointing at the given data directory.
     * The .ser file will be created inside this directory on first save.
     */
    public DataService(String dataDir) {
        new File(dataDir).mkdirs();
        this.serPath = dataDir + File.separator + "meditrack.ser";
        this.state   = new SystemState();
    }

    // ── Load / Save ───────────────────────────────────────────────────────────

    /**
     * Loads the full system state from the binary serialisation file.
     * If the file does not exist (first run), the in-memory state remains empty
     * so the caller can seed demo data.
     */
    public void loadAll() {
        synchronized (lock) {
            File file = new File(serPath);
            if (!file.exists())
                return; // First run — state stays empty

            try (ObjectInputStream ois = new ObjectInputStream(new FileInputStream(file))) {
                state = (SystemState) ois.readObject();
            } catch (Exception ex) {
                // If the file is corrupt, start fresh rather than crashing.
                // The old file is renamed so it can be inspected.
                System.out.println("[Warning] Could not load save file: " + ex.getMessage());
                System.out.println("[Warning] Starting with empty state.");
                file.renameTo(new File(serPath + ".corrupt." + System.currentTimeMillis()));
                state = new SystemState();
            }
        }
    }

    /**
     * Serialises the full system state to the binary .ser file.
     * Called after every mutation to ensure no data is lost on unexpected exit.
     */
    public void saveAll() {
        synchronized (lock) {
            try (ObjectOutputStream oos =
                         new ObjectOutputStream(new FileOutputStream(serPath))) {
                oos.writeObject(state);
            } catch (IOException ex) {
                System.out.println("[Error] Could not save state: " + ex.getMessage());
            }
        }
    }

    // ── Notifications Helper ──────────────────────────────────────────────────

    /** Appends a notification to the system list. */
    public void addNotification(Notification n) {
        synchronized (lock) { state.notifications.add(n); }
    }

    // ── Procedure State Advancement ───────────────────────────────────────────

    /**
     * Checks all PENDING and ACTIVE procedures against the current time and
     * performs any due state transitions (PENDING→ACTIVE, ACTIVE→COMPLETED).
     * Designed to be called from both the main thread (on login) and the
     * background timer thread — synchronization ensures thread safety.
     *
     * @return true if at least one procedure changed state.
     */
    public boolean advanceProcedureStates() {
        synchronized (lock) {
            boolean changed = false;
            LocalDateTime now = LocalDateTime.now();

            // Use snapshot lists to avoid modifying the collection mid-iteration
            List<MedicalProcedure> pendingDue = state.procedures.values().stream()
                    .filter(p -> p.getState() == ProcedureState.PENDING
                              && !now.isBefore(p.getStartTime()))
                    .collect(Collectors.toList());

            List<MedicalProcedure> activeDue = state.procedures.values().stream()
                    .filter(p -> p.getState() == ProcedureState.ACTIVE
                              && !now.isBefore(p.getEndTime()))
                    .collect(Collectors.toList());

            // PENDING → ACTIVE transitions
            for (MedicalProcedure proc : pendingDue) {
                try {
                    proc.setState(ProcedureState.ACTIVE); // Direct set avoids re-checking guard
                    changed = true;
                } catch (Exception e) { /* guard not met — skip */ }
            }

            // ACTIVE → COMPLETED transitions; release equipment from staff schedules
            for (MedicalProcedure proc : activeDue) {
                try {
                    proc.setState(ProcedureState.COMPLETED);
                    // Remove completed entries from staff schedules
                    for (String sid : proc.getAssignedStaffIDs()) {
                        if (state.staff.containsKey(sid))
                            state.staff.get(sid).getWorkSchedule()
                                       .removeEntry(proc.getProcedureID());
                    }
                    changed = true;
                } catch (Exception e) { /* guard not met — skip */ }
            }

            if (changed)
                saveAll(); // Persist immediately after any state change

            return changed;
        }
    }
}