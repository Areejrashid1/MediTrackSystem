package meditrack.models;

import java.io.Serializable;
import java.util.List;
import java.util.stream.Collectors;
import meditrack.models.Enums.EquipmentType;

/**
 * Abstract base class for all medical equipment.
 */
public abstract class Equipment implements Serializable {

    private static final long serialVersionUID = 1L;

    private String equipmentID;
    private String make;
    private String model;
    private String serialNumber;
    private String departmentID;

    protected EquipmentType type;

    protected Equipment() {}

    protected Equipment(String equipmentID, String make, String model,
                        String serialNumber, String departmentID) {
        this.equipmentID  = equipmentID;
        this.make         = make;
        this.model        = model;
        this.serialNumber = serialNumber;
        this.departmentID = departmentID;
    }

    public String getEquipmentID() { return equipmentID; }
    public void setEquipmentID(String equipmentID) { this.equipmentID = equipmentID; }

    public String getMake() { return make; }
    public void setMake(String make) { this.make = make; }

    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }

    public String getSerialNumber() { return serialNumber; }
    public void setSerialNumber(String serialNumber) { this.serialNumber = serialNumber; }

    public String getDepartmentID() { return departmentID; }
    public void setDepartmentID(String departmentID) { this.departmentID = departmentID; }

    public EquipmentType getType() { return type; }

    public boolean isAvailable(List<MedicalProcedure> allProcedures) {
        return allProcedures.stream().noneMatch(p ->
                (p.getState() == ProcedureState.PENDING || p.getState() == ProcedureState.ACTIVE)
                        && p.getAssignedEquipmentIDs().contains(equipmentID));
    }

    public List<MedicalProcedure> getActiveProcedures(List<MedicalProcedure> allProcedures) {
        return allProcedures.stream()
                .filter(p ->
                        (p.getState() == ProcedureState.PENDING || p.getState() == ProcedureState.ACTIVE)
                                && p.getAssignedEquipmentIDs().contains(equipmentID))
                .collect(Collectors.toList());
    }

    public abstract String getTypeLabel();

    @Override
    public String toString() {
        return String.format("[%s] %s %s (S/N: %s) [%s]",
                equipmentID, make, model, serialNumber, getTypeLabel());
    }
}