package meditrack.models;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a system-generated message delivered to a staff member.
 * Notifications are created when:
 *   - A procedure is scheduled (staff are added to it).
 *   - A procedure is cancelled (assigned staff are informed).
 *   - Equipment is reassigned (both department heads are informed).
 */
public class Notification implements Serializable {

    private static final long serialVersionUID = 1L;

    // ── Fields ────────────────────────────────────────────────────────────────

    /** Unique system identifier (e.g. "A3F2B1C0"). Auto-generated on construction. */
    private String notificationID;

    /**
     * Human-readable notification text describing the event.
     * Corresponds to the message attribute in the UML class diagram.
     */
    private String message;

    /**
     * StaffID of the Staff member this notification is addressed to.
     * Corresponds to the recipient : Staff attribute in the UML class diagram.
     */
    private String recipientStaffID;

    /**
     * Date and time at which this notification was created and dispatched.
     * Corresponds to the sentAt attribute in the UML class diagram.
     */
    private LocalDateTime sentAt;

    /**
     * Whether the recipient has viewed this notification.
     * Corresponds to the isRead attribute in the UML class diagram.
     */
    private boolean isRead;

    // ── Constructors ──────────────────────────────────────────────────────────

    /** No-arg constructor for CSV deserialisation. */
    public Notification() {}

    /**
     * Creates a new unread notification addressed to the specified staff member.
     * The ID and timestamp are auto-generated.
     *
     * @param message          The notification body text.
     * @param recipientStaffID StaffID of the intended recipient.
     */
    public Notification(String message, String recipientStaffID) {
        this.notificationID    = UUID.randomUUID().toString()
                                     .replace("-", "")
                                     .substring(0, 8)
                                     .toUpperCase();
        this.message           = message;
        this.recipientStaffID  = recipientStaffID;
        this.sentAt            = LocalDateTime.now();
        this.isRead            = false;
    }

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public String        getNotificationID()                          { return notificationID; }
    public void          setNotificationID(String notificationID)     { this.notificationID = notificationID; }

    public String        getMessage()                                 { return message; }
    public void          setMessage(String message)                   { this.message = message; }

    public String        getRecipientStaffID()                        { return recipientStaffID; }
    public void          setRecipientStaffID(String recipientStaffID) { this.recipientStaffID = recipientStaffID; }

    public LocalDateTime getSentAt()                                  { return sentAt; }
    public void          setSentAt(LocalDateTime sentAt)              { this.sentAt = sentAt; }

    public boolean       isRead()                                     { return isRead; }
    public void          setRead(boolean read)                        { this.isRead = read; }

    // ── Operations ────────────────────────────────────────────────────────────

    /**
     * Dispatches this notification to the recipient.
     * In this prototype the notification is persisted to storage by DataService
     * after this method is called.
     * Corresponds to send() in the UML class diagram.
     */
    public void send() {
        // Delivery handled externally by DataService.
        // In production: trigger email/SMS via messaging service here.
    }

    /**
     * Marks this notification as read, hiding the unread indicator in the UI.
     * Called when the staff member views their notification inbox.
     * Corresponds to markAsRead() in the UML class diagram.
     */
    public void markAsRead() {
        this.isRead = true;
    }
}