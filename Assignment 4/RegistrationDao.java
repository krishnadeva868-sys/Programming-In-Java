import java.util.List;

/** Data-access layer contract (JDBC implementation + in-memory test implementation). */
public interface RegistrationDao {
    List<EventInfo> events() throws Exception;
    void insert(String regNo, String name, String email, int eventId) throws Exception;   // throws DuplicateRegistrationException
    List<Registration> find(int eventId, int limit, int offset) throws Exception;          // eventId 0 = all events
    long count(int eventId) throws Exception;
}
