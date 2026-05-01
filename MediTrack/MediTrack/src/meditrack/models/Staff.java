package meditrack.models;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;
import meditrack.models.Enums.StaffRole;

/**
 * Abstract base class for all clinical personnel.
 * Inherits authentication from User and adds scheduling,
 * notification, and role-based behaviour.
 * Concrete subtypes: Doctor, Nurse, DepartmentHead.
 */
public abstract class Staff extends User implements Serializable {

    private static final long serialVersionUID = 1L;

    private String staffID;
    private String firstName;
    private String lastName;
    private StaffRole role;
    private String contactEmail;
    private String departmentID;
    private WorkSchedule workSchedule;

    // ── Constructors ──────────────────────────────────────────────────────────

    protected Staff() {
        this.workSchedule = new WorkSchedule();
    }

    protected Staff(String staffID, String firstName, String lastName,
                    String username, String password,
                    StaffRole role, String contactEmail) {
        super(username, password);
        this.staffID      = staffID;
        this.firstName    = firstName;
        this.lastName     = lastName;
        this.role         = role;
        this.contactEmail = contactEmail;
        this.workSchedule = new WorkSchedule();
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String      getStaffID()                          { return staffID; }
    public void        setStaffID(String staffID)            { this.staffID = staffID; }

    public String      getFirstName()                        { return firstName; }
    public void        setFirstName(String firstName)        { this.firstName = firstName; }

    public String      getLastName()                         { return lastName; }
    public void        setLastName(String lastName)          { this.lastName = lastName; }

    public StaffRole   getRole()                             { return role; }
    public void        setRole(StaffRole role)               { this.role = role; }

    public String      getContactEmail()                     { return contactEmail; }
    public void        setContactEmail(String contactEmail)  { this.contactEmail = contactEmail; }

    public String      getDepartmentID()                     { return departmentID; }
    public void        setDepartmentID(String departmentID)  { this.departmentID = departmentID; }

    public WorkSchedule getWorkSchedule()                    { return workSchedule; }
    public void         setWorkSchedule(WorkSchedule ws)     { this.workSchedule = ws; }

    public String getFullName() { return firstName + " " + lastName; }

    // ── Schedule Operations ───────────────────────────────────────────────────

    public void updateSchedule(ScheduleEntry entry) {
        workSchedule.addEntry(entry);
    }

    public WorkSchedule getSchedule() {
        return workSchedule;
    }

    // ── Notification Operations ───────────────────────────────────────────────

    public List<Notification> getNotifications(List<Notification> allNotifications) {
        return allNotifications.stream()
                .filter(n -> n.getRecipientStaffID().equals(staffID))
                .sorted((a, b) -> b.getSentAt().compareTo(a.getSentAt()))
                .collect(Collectors.toList());
    }

    @Override
    public String toString() {
        return String.format("[%s] %s (%s)", staffID, getFullName(), role);
    }
}