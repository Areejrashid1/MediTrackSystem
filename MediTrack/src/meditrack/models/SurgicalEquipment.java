package meditrack.models;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import meditrack.models.Enums.EquipmentType;

public class SurgicalEquipment extends Equipment {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private LocalDate sterilisationDate;
    private String usageType;

    public SurgicalEquipment() {
        this.type = EquipmentType.SURGICAL;
    }

    public SurgicalEquipment(String equipmentID, String make, String model,
                             String serialNumber, String departmentID,
                             LocalDate sterilisationDate, String usageType) {
        super(equipmentID, make, model, serialNumber, departmentID);
        this.type = EquipmentType.SURGICAL;
        this.sterilisationDate = sterilisationDate;
        this.usageType = usageType;
    }

    public LocalDate getSterilisationDate() { return sterilisationDate; }
    public void setSterilisationDate(LocalDate date) { this.sterilisationDate = date; }

    public String getUsageType() { return usageType; }
    public void setUsageType(String usageType) { this.usageType = usageType; }

    @Override
    public String getTypeLabel() {
        return "Surgical - " + usageType;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s %s | %s | Sterilised: %s",
                getEquipmentID(), getMake(), getModel(),
                usageType, sterilisationDate.format(DATE_FORMAT));
    }
}