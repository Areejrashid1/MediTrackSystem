package meditrack.models;

import meditrack.exceptions.MediTrackExceptions.*;
import meditrack.models.Enums.StaffRole;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Specialisation of Staff with elevated privileges.
 * Can organise/cancel procedures, assign staff and equipment,
 * and reassign equipment between departments.
 */
public class DepartmentHead extends Staff implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DT_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    // ── Constructors ──────────────────────────────────────────────────────────

    /** No-arg constructor for deserialisation. */
    public DepartmentHead() {
        setRole(StaffRole.DEPARTMENT_HEAD);
    }

    /** Full constructor for creating a new department head record. */
    public DepartmentHead(String staffID, String firstName, String lastName,
                          String username, String password, String contactEmail) {
        super(staffID, firstName, lastName, username, password,
              StaffRole.DEPARTMENT_HEAD, contactEmail);
    }

    // ── Attributes ────────────────────────────────────────────────────────────

    /**
     * Always true; differentiates DepartmentHead from other Staff.
     * Corresponds to canOrganiseProcedures in the UML class diagram.
     */
    public boolean canOrganiseProcedures() { return true; }

    // ── Procedure Management ──────────────────────────────────────────────────

    /**
     * Creates a new MedicalProcedure for the given patient.
     * Corresponds to organiseProcedure() in the UML class diagram.
     *
     * @param procedureName Name of the procedure.
     * @param startTime     Scheduled start time.
     * @param endTime       Scheduled end time.
     * @param patientID     ID of the patient.
     * @param departmentID  ID of the owning department.
     * @return A new MedicalProcedure in PENDING state.
     */
    public MedicalProcedure organiseProcedure(String procedureName,
            LocalDateTime startTime, LocalDateTime endTime,
            String patientID, String departmentID) {
        return new MedicalProcedure(procedureName, startTime, endTime,
                patientID, departmentID);
    }

    /**
     * Assigns a staff member to a procedure.
     * Corresponds to assignStaff() in the UML class diagram.
     *
     * @param proc  The procedure to assign staff to.
     * @param staff The staff member to assign.
     * @throws IllegalArgumentException if proc or staff is null.
     */
    public void assignStaff(MedicalProcedure proc, Staff staff) {
        if (proc == null)  throw new IllegalArgumentException("proc must not be null");
        if (staff == null) throw new IllegalArgumentException("staff must not be null");
        proc.addStaff(staff.getStaffID());
    }

    /**
     * Assigns a piece of equipment to a procedure, provided it is currently available.
     * Corresponds to assignEquipment() in the UML class diagram.
     *
     * @param proc          The procedure to assign equipment to.
     * @param equipment     The equipment to assign.
     * @param allProcedures All procedures in the system (for availability check).
     * @throws EquipmentInUseException  if the equipment is already in use.
     * @throws IllegalArgumentException if proc or equipment is null.
     */
    public void assignEquipment(MedicalProcedure proc, Equipment equipment,
                                List<MedicalProcedure> allProcedures)
            throws EquipmentInUseException {
        if (proc == null)      throw new IllegalArgumentException("proc must not be null");
        if (equipment == null) throw new IllegalArgumentException("equipment must not be null");
        if (!equipment.isAvailable(allProcedures))
            throw new EquipmentInUseException(equipment.getEquipmentID());
        proc.addEquipment(equipment.getEquipmentID());
    }

    /**
     * Cancels a PENDING procedure and notifies all assigned staff.
     * Corresponds to cancelProcedure() in the UML class diagram.
     *
     * @param proc              The procedure to cancel.
     * @param allStaff          All staff in the system.
     * @param notificationStore System notification list.
     * @return true if successfully cancelled.
     * @throws InvalidStateTransitionException if the procedure is not in PENDING state.
     * @throws IllegalArgumentException        if proc is null.
     */
    public boolean cancelProcedure(MedicalProcedure proc,
                                   List<Staff> allStaff,
                                   Collection<Notification> notificationStore)
            throws InvalidStateTransitionException {

        if (proc == null)
            throw new IllegalArgumentException("proc must not be null");
        if (proc.getState() != ProcedureState.PENDING)
            throw new InvalidStateTransitionException(
                    proc.getState().toString(), "CANCELLED");

        proc.setState(ProcedureState.CANCELLED);

        // Remove schedule entries and send cancellation notifications
        for (String sid : proc.getAssignedStaffIDs()) {
            allStaff.stream()
                    .filter(s -> s.getStaffID().equals(sid))
                    .findFirst()
                    .ifPresent(m -> m.getWorkSchedule()
                                     .removeEntry(proc.getProcedureID()));

            Notification note = new Notification(
                    String.format("Procedure '%s' (ID: %s) on %s has been CANCELLED.",
                            proc.getProcedureName(),
                            proc.getProcedureID(),
                            proc.getStartTime().format(DT_FORMAT)),
                    sid);
            note.send();
            notificationStore.add(note);
        }
        return true;
    }

    /**
     * Reassigns a piece of equipment to another department.
     * Implements the full activity diagram: availability check → update dept → notify.
     * Corresponds to reassignEquipment() in the UML class diagram.
     *
     * @param equipment         The equipment to reassign.
     * @param fromDepartment    The department losing the equipment.
     * @param toDepartment      The department gaining the equipment.
     * @param effectiveDate     Must be in the future.
     * @param allProcedures     All procedures (for availability check).
     * @param notificationStore System notification list.
     * @param targetHeadStaffID StaffID of the target department's head (to notify).
     * @throws EquipmentInUseException  if the equipment is currently in use.
     * @throws IllegalArgumentException if effectiveDate is not in the future.
     */
    public void reassignEquipment(Equipment equipment,
                                  Department fromDepartment,
                                  Department toDepartment,
                                  LocalDateTime effectiveDate,
                                  List<MedicalProcedure> allProcedures,
                                  Collection<Notification> notificationStore,
                                  String targetHeadStaffID)
            throws EquipmentInUseException {

        if (!equipment.isAvailable(allProcedures))
            throw new EquipmentInUseException(equipment.getEquipmentID());

        if (!effectiveDate.isAfter(LocalDateTime.now()))
            throw new IllegalArgumentException("Effective date must be in the future.");

        // Update memberships and ownership
        fromDepartment.removeEquipment(equipment.getEquipmentID());
        toDepartment.addEquipment(equipment.getEquipmentID());
        equipment.setDepartmentID(toDepartment.getDepartmentID());

        // Build notification message
        String msg = String.format(
                "Equipment '%s %s' (S/N: %s) reassigned from %s to %s, effective %s.",
                equipment.getMake(), equipment.getModel(), equipment.getSerialNumber(),
                fromDepartment.getName(), toDepartment.getName(),
                effectiveDate.format(DT_FORMAT));

        // Notify this department head
        Notification n1 = new Notification(msg, getStaffID());
        n1.send();
        notificationStore.add(n1);

        // Notify target department head (if different)
        if (targetHeadStaffID != null
                && !targetHeadStaffID.isEmpty()
                && !targetHeadStaffID.equals(getStaffID())) {
            Notification n2 = new Notification(msg, targetHeadStaffID);
            n2.send();
            notificationStore.add(n2);
        }
    }

    // ── Browse Operations ─────────────────────────────────────────────────────

    /**
     * Returns all staff in the same department as this head.
     * Corresponds to getDepartmentStaff() in the UML class diagram.
     *
     * @param allStaff All staff in the system.
     * @return List of staff in this department.
     */
    public List<Staff> getDepartmentStaff(List<Staff> allStaff) {
        return allStaff.stream()
                .filter(s -> getDepartmentID() != null
                          && getDepartmentID().equals(s.getDepartmentID()))
                .collect(Collectors.toList());
    }

    /**
     * Returns all equipment in the same department as this head.
     * Corresponds to getDepartmentEquipment() in the UML class diagram.
     *
     * @param allEquipment All equipment in the system.
     * @return List of equipment in this department.
     */
    public List<Equipment> getDepartmentEquipment(List<Equipment> allEquipment) {
        return allEquipment.stream()
                .filter(e -> getDepartmentID() != null
                          && getDepartmentID().equals(e.getDepartmentID()))
                .collect(Collectors.toList());
    }

    // ── Object Overrides ──────────────────────────────────────────────────────

    @Override
    public String toString() {
        return String.format("[%s] Head %s", getStaffID(), getFullName());
    }
}