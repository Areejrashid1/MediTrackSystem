package meditrack.models;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import meditrack.models.Enums.EquipmentType;
import meditrack.models.Enums.ImagingType;

public class DiagnosticEquipment extends Equipment {

    private static final long serialVersionUID = 1L;
    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private ImagingType imagingType;
    private LocalDate calibrationDate;

    public DiagnosticEquipment() {
        this.type = EquipmentType.DIAGNOSTIC;
    }

    public DiagnosticEquipment(String equipmentID, String make, String model,
                               String serialNumber, String departmentID,
                               ImagingType imagingType, LocalDate calibrationDate) {
        super(equipmentID, make, model, serialNumber, departmentID);
        this.type = EquipmentType.DIAGNOSTIC;
        this.imagingType = imagingType;
        this.calibrationDate = calibrationDate;
    }

    public ImagingType getImagingType() { return imagingType; }
    public void setImagingType(ImagingType imagingType) { this.imagingType = imagingType; }

    public LocalDate getCalibrationDate() { return calibrationDate; }
    public void setCalibrationDate(LocalDate date) { this.calibrationDate = date; }

    @Override
    public String getTypeLabel() {
        return "Diagnostic - " + imagingType;
    }

    @Override
    public String toString() {
        return String.format("[%s] %s %s | %s | Calibrated: %s",
                getEquipmentID(), getMake(), getModel(),
                imagingType, calibrationDate.format(DATE_FORMAT));
    }
}