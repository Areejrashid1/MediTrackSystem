package meditrack.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Represents a hospital department (e.g. Cardiology, Surgery).
 * A Department is the primary organisational unit in MediTrack: it owns staff,
 * patients, and equipment. It is headed by exactly one DepartmentHead.
 *
 * Relationships (from UML class diagram):
 *   Department ◆── Staff      (aggregation, 0..* — staff can transfer)
 *   Department ◆── Patient    (aggregation, 0..*)
 *   Department ◆── Equipment  (aggregation, 0..*)
 *   Department ──  DepartmentHead  (association, exactly 1)
 */
public class Department implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique system identifier for this department (e.g. "D001"). */
    private String departmentID;

    /** Display name of the department (e.g. "Cardiology"). */
    private String name;

    /** Physical location within the hospital (e.g. "Block A, Floor 2"). */
    private String location;

    /**
     * StaffID of the DepartmentHead leading this department.
     * Exactly one head per department, as modelled in the UML class diagram.
     */
    private String headStaffID;

    // ID lists are used instead of object references to support CSV persistence.
    // Object resolution is performed by the DataService at runtime.

    private List<String> staffIDs    = new ArrayList<>();
    private List<String> patientIDs  = new ArrayList<>();
    private List<String> equipmentIDs = new ArrayList<>();

    // ── Constructors ──────────────────────────────────────────────────────────

    /** No-arg constructor for CSV deserialisation. */
    public Department() {}

    /** Full constructor for creating new department records. */
    public Department(String departmentID, String name, String location, String headStaffID) {
        this.departmentID = departmentID;
        this.name         = name;
        this.location     = location;
        this.headStaffID  = headStaffID;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getDepartmentID()             { return departmentID; }
    public void   setDepartmentID(String id)    { this.departmentID = id; }

    public String getName()                     { return name; }
    public void   setName(String name)          { this.name = name; }

    public String getLocation()                 { return location; }
    public void   setLocation(String location)  { this.location = location; }

    public String getHeadStaffID()              { return headStaffID; }
    public void   setHeadStaffID(String id)     { this.headStaffID = id; }

    public List<String> getStaffIDs()           { return staffIDs; }
    public void         setStaffIDs(List<String> staffIDs) { this.staffIDs = staffIDs; }

    public List<String> getPatientIDs()         { return patientIDs; }
    public void         setPatientIDs(List<String> patientIDs) { this.patientIDs = patientIDs; }

    public List<String> getEquipmentIDs()       { return equipmentIDs; }
    public void         setEquipmentIDs(List<String> equipmentIDs) { this.equipmentIDs = equipmentIDs; }

    // ── Staff Management ──────────────────────────────────────────────────────

    /**
     * Registers a staff member with this department.
     * Corresponds to addStaff() in the UML class diagram.
     * Duplicate additions are silently ignored.
     *
     * @param staffID ID of the staff member to add.
     */
    public void addStaff(String staffID) {
        if (!staffIDs.contains(staffID))
            staffIDs.add(staffID);
    }

    /**
     * Removes a staff member from this department (e.g. on transfer or termination).
     * Corresponds to removeStaff() in the UML class diagram.
     *
     * @param staffID ID of the staff member to remove.
     */
    public void removeStaff(String staffID) {
        staffIDs.remove(staffID);
    }

    // ── Patient Management ────────────────────────────────────────────────────

    /**
     * Registers a patient with this department.
     * Corresponds to addPatient() in the UML class diagram.
     * Duplicate additions are silently ignored.
     *
     * @param patientID ID of the patient to register.
     */
    public void addPatient(String patientID) {
        if (!patientIDs.contains(patientID))
            patientIDs.add(patientID);
    }

    /**
     * Returns all patients currently registered in this department.
     * Corresponds to getPatients() in the UML class diagram.
     *
     * @param allPatients The full system patient collection; filtered by this department.
     * @return List of Patient objects belonging to this department.
     */
    public List<Patient> getPatients(List<Patient> allPatients) {
        return allPatients.stream()
                .filter(p -> patientIDs.contains(p.getPatientID()))
                .collect(Collectors.toList());
    }

    // ── Equipment Management ──────────────────────────────────────────────────

    /**
     * Assigns an equipment item to this department.
     * Duplicate additions are silently ignored.
     *
     * @param equipmentID ID of the equipment item to assign.
     */
    public void addEquipment(String equipmentID) {
        if (!equipmentIDs.contains(equipmentID))
            equipmentIDs.add(equipmentID);
    }

    /**
     * Removes an equipment item from this department (called during reassignment).
     *
     * @param equipmentID ID of the equipment item to remove.
     */
    public void removeEquipment(String equipmentID) {
        equipmentIDs.remove(equipmentID);
    }

    // ── Object Overrides ──────────────────────────────────────────────────────

    @Override
    public String toString() {
        return String.format("[%s] %s — %s", departmentID, name, location);
    }
}