package meditrack.exceptions;

/**
 * MediTrack — Domain Exception Hierarchy
 *
 * Using custom exceptions (rather than returning bool/null) means the platform
 * layer (meditrack.ui) is forced to handle every failure case explicitly.
 *
 * All exceptions are nested inside this class to mirror the single C# file structure.
 * They all inherit from MediTrackException so the UI can catch the base type.
 */
public class MediTrackExceptions {

    // ── Base Exception ────────────────────────────────────────────────────────

    /**
     * Base class for all MediTrack domain exceptions.
     * Catching this type handles any domain-level error without caring about
     * the specific sub-type.
     */
    public static class MediTrackException extends Exception {
        public MediTrackException(String message) {
            super(message);
        }
        public MediTrackException(String message, Throwable cause) {
            super(message, cause);
        }
    }

    // ── Procedure Validation ──────────────────────────────────────────────────

    /**
     * Thrown by MedicalProcedure.schedule() when the procedure fails one of
     * the scheduling constraints:
     *   - startTime must be >= 24 hours from now.
     *   - Duration must be <= 10 hours.
     *   - endTime must be after startTime.
     *   - At least one staff member must be assigned.
     */
    public static class ProcedureValidationException extends MediTrackException {
        public ProcedureValidationException(String message) {
            super(message);
        }
    }

    // ── Equipment In Use ──────────────────────────────────────────────────────

    /**
     * Thrown when an attempt is made to reassign equipment that is currently
     * allocated to a PENDING or ACTIVE procedure.
     * Implements the guard condition from the Reassign Equipment activity diagram.
     */
    public static class EquipmentInUseException extends MediTrackException {

        private final String equipmentID;

        /** ID of the equipment item that is in use. */
        public String getEquipmentID() { return equipmentID; }

        public EquipmentInUseException(String equipmentID) {
            super(String.format(
                "Equipment '%s' is currently assigned to an active or pending " +
                "procedure and cannot be reassigned.", equipmentID));
            this.equipmentID = equipmentID;
        }
    }

    // ── Unauthorised Operation ────────────────────────────────────────────────

    /**
     * Thrown when a staff member attempts an operation that requires
     * DepartmentHead privileges (e.g. organising a procedure or reassigning equipment).
     */
    public static class UnauthorisedOperationException extends MediTrackException {
        public UnauthorisedOperationException(String operation) {
            super(String.format(
                "Operation '%s' requires DepartmentHead privileges.", operation));
        }
    }

    // ── Invalid State Transition ──────────────────────────────────────────────

    /**
     * Thrown when a state transition on a MedicalProcedure is attempted that is
     * not permitted by the UML state diagram — for example, trying to activate a
     * COMPLETED procedure or cancel an ACTIVE one.
     */
    public static class InvalidStateTransitionException extends MediTrackException {

        private final String fromState;
        private final String toState;

        /** The state the procedure was in when the illegal transition was attempted. */
        public String getFromState() { return fromState; }

        /** The state that was (illegally) requested. */
        public String getToState()   { return toState; }

        public InvalidStateTransitionException(String fromState, String toState) {
            super(String.format(
                "Cannot transition procedure from %s to %s.", fromState, toState));
            this.fromState = fromState;
            this.toState   = toState;
        }
    }
}