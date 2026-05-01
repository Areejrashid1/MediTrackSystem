package meditrack.models;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import meditrack.exceptions.MediTrackExceptions.InvalidStateTransitionException;
import meditrack.exceptions.MediTrackExceptions.ProcedureValidationException;

/**
 * Central scheduling entity in the MediTrack system.
 * Models the full procedure lifecycle:
 *
 *   [created] → PENDING   (via schedule(); guard: 24h advance, ≤10h duration)
 *   PENDING   → ACTIVE    (via activate(); guard: now >= startTime)
 *   ACTIVE    → COMPLETED (via complete(); guard: now >= endTime)
 *   PENDING   → CANCELLED (via DepartmentHead.cancelProcedure())
 *
 * Invalid transitions throw InvalidStateTransitionException.
 */
public class MedicalProcedure implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique system identifier (e.g. "P3A7F2C1"), auto-generated on construction. */
    private String procedureID;

    /** Human-readable name (e.g. "Cardiac Catheterisation"). */
    private String procedureName;

    /**
     * Current lifecycle state: PENDING | ACTIVE | COMPLETED | CANCELLED.
     * Transitions are guarded by methods on this class.
     */
    private ProcedureState state;

    /**
     * Scheduled start time.
     * Constraint: must be >= 24 hours from the moment of scheduling.
     */
    private LocalDateTime startTime;

    /**
     * Scheduled end time.
     * Constraint: must be no more than 10 hours after startTime.
     */
    private LocalDateTime endTime;

    /** ID of the patient undergoing this procedure. */
    private String patientID;

    /** ID of the owning department. */
    private String departmentID;

    private List<String> assignedStaffIDs     = new ArrayList<>();
    private List<String> assignedEquipmentIDs = new ArrayList<>();

    // ── Constructors ──────────────────────────────────────────────────────────

    /** No-arg constructor for deserialisation. */
    public MedicalProcedure() {}

    /**
     * Creates a new procedure in PENDING state.
     * Call schedule() after assigning staff to validate constraints.
     */
    public MedicalProcedure(String procedureName, LocalDateTime startTime,
                             LocalDateTime endTime, String patientID, String departmentID) {
        this.procedureID   = "P" + UUID.randomUUID().toString()
                                       .replace("-", "")
                                       .substring(0, 7)
                                       .toUpperCase();
        this.procedureName = procedureName;
        this.startTime     = startTime;
        this.endTime       = endTime;
        this.patientID     = patientID;
        this.departmentID  = departmentID;
        this.state         = ProcedureState.PENDING;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String          getProcedureID()                               { return procedureID; }
    public void            setProcedureID(String procedureID)             { this.procedureID = procedureID; }

    public String          getProcedureName()                             { return procedureName; }
    public void            setProcedureName(String procedureName)         { this.procedureName = procedureName; }

    public ProcedureState  getState()                                     { return state; }
    public void            setState(ProcedureState state)                 { this.state = state; }

    public LocalDateTime   getStartTime()                                 { return startTime; }
    public void            setStartTime(LocalDateTime startTime)          { this.startTime = startTime; }

    public LocalDateTime   getEndTime()                                   { return endTime; }
    public void            setEndTime(LocalDateTime endTime)              { this.endTime = endTime; }

    public String          getPatientID()                                 { return patientID; }
    public void            setPatientID(String patientID)                 { this.patientID = patientID; }

    public String          getDepartmentID()                              { return departmentID; }
    public void            setDepartmentID(String departmentID)           { this.departmentID = departmentID; }

    public List<String>    getAssignedStaffIDs()                          { return assignedStaffIDs; }
    public void            setAssignedStaffIDs(List<String> ids)          { this.assignedStaffIDs = ids; }

    public List<String>    getAssignedEquipmentIDs()                      { return assignedEquipmentIDs; }
    public void            setAssignedEquipmentIDs(List<String> ids)      { this.assignedEquipmentIDs = ids; }

    // ── Validation ────────────────────────────────────────────────────────────

    /**
     * Validates the two key scheduling constraints:
     *   1. startTime >= now + 24h
     *   2. Duration <= 10 hours (600 minutes)
     * Also checks endTime > startTime and at least one staff member is assigned.
     * Corresponds to isValid() in the UML class diagram.
     *
     * Returns a String error message, or null if valid.
     */
    public String validate() {
        if (startTime.isBefore(LocalDateTime.now().plusHours(24)))
            return "Start time must be at least 24 hours from now.";
        if (!endTime.isAfter(startTime))
            return "End time must be after start time.";
        if (getDuration() > 600)
            return "Procedure duration cannot exceed 10 hours (600 minutes).";
        if (assignedStaffIDs.isEmpty())
            return "At least one staff member must be assigned before scheduling.";
        return null; // null = valid
    }

    // ── State Transitions ─────────────────────────────────────────────────────

    /**
     * Validates all constraints and formally sets the procedure state to PENDING.
     * Entry point for the state machine (Init → PENDING transition).
     * Corresponds to schedule() in the UML class diagram.
     *
     * @throws ProcedureValidationException if scheduling constraints fail.
     */
    public void schedule() throws ProcedureValidationException {
        String error = validate();
        if (error != null)
            throw new ProcedureValidationException(error);
        this.state = ProcedureState.PENDING;
    }

    /**
     * Transitions PENDING → ACTIVE when now >= startTime.
     * Corresponds to activate() in the UML class diagram.
     *
     * @return true if the transition occurred; false if guard not yet met.
     * @throws InvalidStateTransitionException if not in PENDING state.
     */
    public boolean activate() throws InvalidStateTransitionException {
        if (state != ProcedureState.PENDING)
            throw new InvalidStateTransitionException(state.toString(), "ACTIVE");
        if (LocalDateTime.now().isBefore(startTime))
            return false; // Guard not met — not an error, just not yet time
        this.state = ProcedureState.ACTIVE;
        return true;
    }

    /**
     * Transitions ACTIVE → COMPLETED when now >= endTime.
     * Entry action: equipment is released back to the department pool.
     * Corresponds to complete() in the UML class diagram.
     *
     * @return true if the transition occurred; false if guard not yet met.
     * @throws InvalidStateTransitionException if not in ACTIVE state.
     */
    public boolean complete() throws InvalidStateTransitionException {
        if (state != ProcedureState.ACTIVE)
            throw new InvalidStateTransitionException(state.toString(), "COMPLETED");
        if (LocalDateTime.now().isBefore(endTime))
            return false; // Guard not met
        this.state = ProcedureState.COMPLETED;
        return true;
    }

    // ── Notifications ─────────────────────────────────────────────────────────

    /**
     * Sends a schedule-updated notification to every assigned staff member and
     * adds a ScheduleEntry to each staff member's WorkSchedule.
     * Corresponds to notifyStaff() in the UML class diagram.
     *
     * @param allStaff          All staff in the system; only assigned staff are contacted.
     * @param notificationStore System notification list; new items are appended here.
     */
    public void notifyStaff(List<Staff> allStaff, Collection<Notification> notificationStore) {
        ScheduleEntry entry = new ScheduleEntry(procedureID, procedureName, startTime, endTime);

        allStaff.stream()
                .filter(s -> assignedStaffIDs.contains(s.getStaffID()))
                .forEach(member -> {
                    member.updateSchedule(entry);
                    Notification note = new Notification(
                            String.format("You have been assigned to '%s' on %s.",
                                    procedureName, startTime.format(DT_FORMAT)),
                            member.getStaffID());
                    note.send();
                    notificationStore.add(note);
                });
    }

    // ── Utilities ─────────────────────────────────────────────────────────────

    /**
     * Returns duration in whole minutes (endTime − startTime).
     * Corresponds to getDuration() in the UML class diagram.
     */
    public int getDuration() {
        return (int) java.time.Duration.between(startTime, endTime).toMinutes();
    }

    /** Adds a staff ID to the assignment list (idempotent). */
    public void addStaff(String staffID) {
        if (!assignedStaffIDs.contains(staffID))
            assignedStaffIDs.add(staffID);
    }

    /** Adds an equipment ID to the assignment list (idempotent). */
    public void addEquipment(String equipmentID) {
        if (!assignedEquipmentIDs.contains(equipmentID))
            assignedEquipmentIDs.add(equipmentID);
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | %s | %s → %s (%d min)",
                procedureID, procedureName, state,
                startTime.format(DT_FORMAT),
                endTime.format(DateTimeFormatter.ofPattern("HH:mm")),
                getDuration());
    }
}