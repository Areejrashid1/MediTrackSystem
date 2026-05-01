package meditrack.models;

/**
 * Enumerates the possible lifecycle states of a MedicalProcedure.
 * Valid transitions modelled in the UML state diagram:
 *
 *   PENDING   — Scheduled and validated; staff notified; equipment reserved.
 *   ACTIVE    — Currently in progress (now >= startTime).
 *   COMPLETED — Finished (now >= endTime); equipment released.
 *   CANCELLED — Cancelled by a DepartmentHead before activation. Terminal state.
 */
public enum ProcedureState {

    /** Scheduled and validated; awaiting start time. */
    PENDING,

    /** Currently in progress — started but not yet ended. */
    ACTIVE,

    /** Successfully finished; equipment released. */
    COMPLETED,

    /** Cancelled by a DepartmentHead before activation. */
    CANCELLED
}