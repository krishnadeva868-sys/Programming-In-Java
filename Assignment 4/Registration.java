/** One row of the registrations list. */
public record Registration(long id, String regNo, String name, String email, int eventId, String eventName, String registeredAt) { }
