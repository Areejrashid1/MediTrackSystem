package meditrack.models;

import java.io.Serializable;
import meditrack.models.Enums.StaffRole;

/**
 * Represents a nurse. Adds a wardID identifying their home ward.
 * Nurses may be assigned to procedures and update their own schedules.
 */
public class Nurse extends Staff implements Serializable {

    private static final long serialVersionUID = 1L;

    private String wardID;

    /** No-arg constructor for deserialisation. */
    public Nurse() {
        setRole(StaffRole.NURSE);
    }

    /** Full constructor for creating a new nurse record. */
    public Nurse(String staffID, String firstName, String lastName,
                 String username, String password,
                 String contactEmail, String wardID) {
        super(staffID, firstName, lastName, username, password,
              StaffRole.NURSE, contactEmail);
        this.wardID = wardID;
    }

    public String getWardID()              { return wardID; }
    public void   setWardID(String wardID) { this.wardID = wardID; }

    @Override
    public String toString() {
        return String.format("[%s] Nurse %s — Ward %s",
                getStaffID(), getFullName(), wardID);
    }
}