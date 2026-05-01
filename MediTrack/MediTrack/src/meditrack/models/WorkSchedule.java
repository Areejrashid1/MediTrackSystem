package meditrack.models;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;


public class WorkSchedule implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    /**
     * Unique identifier for this schedule, used as a foreign key to link
     * entries back to their owning staff member.
     */
    private String scheduleID;

    private List<ScheduleEntry> entries = new ArrayList<>();

    // ── Constructors ──────────────────────────────────────────────────────────

    /**
     * Creates a new, empty work schedule and generates a random scheduleID.
     * Called automatically when a new Staff object is constructed.
     */
    public WorkSchedule() {
        this.scheduleID = UUID.randomUUID().toString()
                              .replace("-", "")
                              .substring(0, 8)
                              .toUpperCase();
    }

    /**
     * Restores a work schedule from persisted data with a known scheduleID.
     * Used by the data service during load.
     */
    public WorkSchedule(String scheduleID) {
        this.scheduleID = scheduleID;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String getScheduleID()               { return scheduleID; }
    public void   setScheduleID(String id)      { this.scheduleID = id; }

    // ── Operations ────────────────────────────────────────────────────────────

    /**
     * Adds a new procedure time-slot to this schedule.
     * Corresponds to addEntry() in the UML class diagram.
     * Called by Staff.updateSchedule() when a procedure is scheduled.
     *
     * @param entry The schedule entry to append.
     */
    public void addEntry(ScheduleEntry entry) {
        entries.add(entry);
    }

    /**
     * Removes the time-slot associated with a given procedure from this schedule.
     * Corresponds to removeEntry() in the UML class diagram.
     * Called when a procedure is cancelled so the slot is freed.
     *
     * @param procedureID The ID of the procedure whose slot should be removed.
     */
    public void removeEntry(String procedureID) {
        entries.removeIf(e -> e.getProcedureID().equals(procedureID));
    }

    /**
     * Returns all schedule entries sorted chronologically by start time.
     * Corresponds to getEntries() in the UML class diagram.
     */
    public List<ScheduleEntry> getEntries() {
        return entries.stream()
                .sorted(Comparator.comparing(ScheduleEntry::getStartTime))
                .collect(Collectors.toList());
    }

    /** Used by the data service to restore entries after load. */
    public void setEntries(List<ScheduleEntry> entries) {
        this.entries = entries;
    }
}