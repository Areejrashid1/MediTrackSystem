package meditrack.services;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import meditrack.models.*;

/**
 * Serialisable container holding the complete runtime state of the MediTrack system.
 * The entire object graph is written to / read from a single meditrack.ser file
 * using Java Object Serialisation (ObjectOutputStream / ObjectInputStream).
 *
 * Using object serialisation (rather than plain text) is more robust because:
 *   - The full object graph (including polymorphic types like Doctor/Nurse) is
 *     preserved exactly — no manual parsing of type columns required.
 *   - Enum values (StaffRole, EquipmentType, ImagingType) round-trip as their
 *     ordinal values, never as fragile strings.
 *   - Adding new fields to model classes requires no schema migration.
 *
 * Implements Serializable — must be present on this class and every type it contains.
 */
public class SystemState implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Collections ───────────────────────────────────────────────────────────

    /** All departments, keyed by departmentID. */
    public Map<String, Department> departments = new HashMap<>();

    /**
     * All staff members (Doctor, Nurse, DepartmentHead), keyed by staffID.
     * Java serialisation preserves the actual runtime type, so polymorphism
     * (Doctor vs Nurse vs DepartmentHead) is restored correctly on deserialisation.
     */
    public Map<String, Staff> staff = new HashMap<>();

    /** All patients, keyed by patientID. */
    public Map<String, Patient> patients = new HashMap<>();

    /**
     * All equipment items (DiagnosticEquipment, SurgicalEquipment), keyed by equipmentID.
     * Polymorphic types are preserved by Java serialisation.
     */
    public Map<String, Equipment> equipment = new HashMap<>();

    /** All procedures (in any state), keyed by procedureID. */
    public Map<String, MedicalProcedure> procedures = new HashMap<>();

    /** System-wide notification list, ordered by creation time. */
    public List<Notification> notifications = new ArrayList<>();
}