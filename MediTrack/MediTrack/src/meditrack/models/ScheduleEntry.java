package meditrack.models;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ScheduleEntry implements Serializable {

    private static final long serialVersionUID = 1L;

    private String procedureID;
    private String procedureName;
    private LocalDateTime startTime;
    private LocalDateTime endTime;

    public ScheduleEntry() {}

    public ScheduleEntry(String procedureID, String procedureName,
                         LocalDateTime startTime, LocalDateTime endTime) {
        this.procedureID   = procedureID;
        this.procedureName = procedureName;
        this.startTime     = startTime;
        this.endTime       = endTime;
    }

    public String        getProcedureID()                        { return procedureID; }
    public void          setProcedureID(String procedureID)      { this.procedureID = procedureID; }

    public String        getProcedureName()                      { return procedureName; }
    public void          setProcedureName(String procedureName)  { this.procedureName = procedureName; }

    public LocalDateTime getStartTime()                          { return startTime; }
    public void          setStartTime(LocalDateTime startTime)   { this.startTime = startTime; }

    public LocalDateTime getEndTime()                            { return endTime; }
    public void          setEndTime(LocalDateTime endTime)       { this.endTime = endTime; }
}