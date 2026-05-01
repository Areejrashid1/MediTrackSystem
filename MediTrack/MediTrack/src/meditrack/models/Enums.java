package meditrack.models;

/**
 * MediTrack — Domain Enumerations
 * Using enumerations instead of plain strings removes the possibility of invalid
 * data and improves IDE support and readability.
 */
public class Enums {

    // ── Equipment Type ────────────────────────────────────────────────────────

    /**
     * Discriminates between the two concrete subtypes of Equipment.
     * Corresponds to the EquipmentType discriminator in the UML class diagram.
     */
    public enum EquipmentType {
        /** Diagnostic imaging device (e.g. MRI, CT, X-Ray). */
        DIAGNOSTIC,

        /** Surgical instrument or theatre device (e.g. anaesthesia machine). */
        SURGICAL
    }

    // ── Imaging Type ──────────────────────────────────────────────────────────

    /**
     * Defines the imaging modalities supported by DiagnosticEquipment.
     * Corresponds to the imagingType attribute in the UML class diagram.
     */
    public enum ImagingType {
        /** Magnetic Resonance Imaging. */
        MRI,

        /** Computed Tomography (CT scan). */
        CT,

        /** Conventional X-ray radiography. */
        XRAY,

        /** High-frequency sound wave imaging. */
        ULTRASOUND,

        /** Positron Emission Tomography. */
        PET,

        /** Catch-all for less common modalities not listed above. */
        OTHER
    }

    // ── Staff Role ────────────────────────────────────────────────────────────

    /**
     * Identifies the role a staff member performs within the hospital system.
     * Corresponds to the role attribute on the Staff class in the UML class diagram.
     */
    public enum StaffRole {
        /** Medical doctor with a clinical specialisation. */
        DOCTOR,

        /** Nursing staff assigned to a ward. */
        NURSE,

        /**
         * A staff member with elevated privileges who can organise procedures
         * and reassign equipment. Maps to the DepartmentHead subclass.
         */
        DEPARTMENT_HEAD
    }
}