package meditrack.models;

import java.io.Serializable;
import meditrack.models.Enums.StaffRole;

/**
 * Represents a medical doctor. Adds a clinical specialisation field.
 * A Doctor may be assigned to procedures but cannot organise them.
 */
public class Doctor extends Staff implements Serializable {

    private static final long serialVersionUID = 1L;

    private String specialisation;

    /** No-arg constructor for deserialisation. */
    public Doctor() {
        setRole(StaffRole.DOCTOR);
    }

    /** Full constructor for creating a new doctor record. */
    public Doctor(String staffID, String firstName, String lastName,
                  String username, String password,
                  String contactEmail, String specialisation) {
        super(staffID, firstName, lastName, username, password,
              StaffRole.DOCTOR, contactEmail);
        this.specialisation = specialisation;
    }

    public String getSpecialisation()                      { return specialisation; }
    public void   setSpecialisation(String specialisation) { this.specialisation = specialisation; }

    @Override
    public String toString() {
        return String.format("[%s] Dr. %s — %s",
                getStaffID(), getFullName(), specialisation);
    }
}