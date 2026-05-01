package meditrack.models;

import java.io.Serializable;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Represents a patient registered in a hospital department.
 * A Patient is composed with MedicalProcedure: every procedure must
 * involve exactly one patient, and a patient may have many procedures over time.
 *
 * Relationships (from UML class diagram):
 *   Department ◆── Patient        (aggregation, 0..*)
 *   MedicalProcedure ◆── Patient  (composition, exactly 1 per procedure)
 */
public class Patient implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique system identifier for this patient (e.g. "PT001"). */
    private String patientID;

    /** Patient's given (first) name. */
    private String firstName;

    /** Patient's family (last) name. */
    private String lastName;

    /**
     * Date of birth — used to calculate patient age and for identity verification.
     * Corresponds to the dateOfBirth attribute in the UML class diagram.
     */
    private LocalDate dateOfBirth;

    /**
     * The hospital's medical record number — the primary cross-system identifier.
     * Corresponds to the medicalRecordNo attribute in the UML class diagram.
     */
    private String medicalRecordNo;

    /** ID of the department this patient is currently registered under. */
    private String departmentID;

    // ── Constructors ──────────────────────────────────────────────────────────

    /** No-arg constructor for CSV deserialisation. */
    public Patient() {}

    /** Full constructor for creating new patient records. */
    public Patient(String patientID, String firstName, String lastName,
                   LocalDate dateOfBirth, String medicalRecordNo, String departmentID) {
        this.patientID       = patientID;
        this.firstName       = firstName;
        this.lastName        = lastName;
        this.dateOfBirth     = dateOfBirth;
        this.medicalRecordNo = medicalRecordNo;
        this.departmentID    = departmentID;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String    getPatientID()                      { return patientID; }
    public void      setPatientID(String patientID)      { this.patientID = patientID; }

    public String    getFirstName()                      { return firstName; }
    public void      setFirstName(String firstName)      { this.firstName = firstName; }

    public String    getLastName()                       { return lastName; }
    public void      setLastName(String lastName)        { this.lastName = lastName; }

    public LocalDate getDateOfBirth()                    { return dateOfBirth; }
    public void      setDateOfBirth(LocalDate dob)       { this.dateOfBirth = dob; }

    public String    getMedicalRecordNo()                { return medicalRecordNo; }
    public void      setMedicalRecordNo(String mrn)      { this.medicalRecordNo = mrn; }

    public String    getDepartmentID()                   { return departmentID; }
    public void      setDepartmentID(String departmentID){ this.departmentID = departmentID; }

    // ── Computed Properties ───────────────────────────────────────────────────

    /**
     * Convenience method returning "FirstName LastName".
     */
    public String getFullName() {
        return firstName + " " + lastName;
    }

    // ── Object Overrides ──────────────────────────────────────────────────────

    @Override
    public String toString() {
        return String.format("[%s] %s (DOB: %s, MRN: %s)",
                patientID, getFullName(),
                dateOfBirth.format(DATE_FORMAT),
                medicalRecordNo);
    }
}