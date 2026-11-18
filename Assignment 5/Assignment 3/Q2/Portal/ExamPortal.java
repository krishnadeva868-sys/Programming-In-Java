import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Set;

/* ---------- exception hierarchy (all checked: each is a recoverable, expected business failure) ---------- */
class ExamException extends Exception {
    ExamException(String m) { super(m); }
    ExamException(String m, Throwable cause) { super(m, cause); }
}
class ExamClosedException extends ExamException {
    ExamClosedException(String m) { super(m); }
}
class NotRegisteredException extends ExamException {
    NotRegisteredException(String m) { super(m); }
}
class FileTooLargeException extends ExamException {
    FileTooLargeException(String m) { super(m); }
}
class SubmissionStorageException extends ExamException {
    SubmissionStorageException(String m, Throwable cause) { super(m, cause); }
}

/* ---------- storage layer: translates low-level IOException into a meaningful exception ---------- */
class StorageLayer {
    void store(String student, String file) throws SubmissionStorageException {
        try {
            if (file.startsWith("bad")) throw new IOException("Disk quota exceeded");   // simulated failure
            System.out.println("   [storage] stored " + file + " for " + student);
        } catch (IOException e) {
            throw new SubmissionStorageException("Could not store " + file, e);          // chained, cause kept
        }
    }
}

/* ---------- service layer: business rules, declares throws ExamException ---------- */
class ServiceLayer {
    static final long MAX_KB = 500;
    final Set<String> registered = Set.of("S100", "S101");
    final LocalDateTime deadline = LocalDateTime.of(2026, 11, 20, 17, 0);
    final StorageLayer storage = new StorageLayer();

    void submit(String student, String file, long kb, LocalDateTime now) throws ExamException {
        if (now.isAfter(deadline)) throw new ExamClosedException("Exam window closed at " + deadline);
        if (!registered.contains(student)) throw new NotRegisteredException(student + " is not registered for this course");
        if (kb > MAX_KB) throw new FileTooLargeException(file + " is " + kb + " KB; the limit is " + MAX_KB + " KB");
        storage.store(student, file);
    }
}

/* ---------- controller: the one place where every ExamException is finally handled ---------- */
class Controller {
    final ServiceLayer service = new ServiceLayer();
    static String lastClass;
    static Throwable lastCause;

    String handle(String student, String file, long kb, LocalDateTime now) {
        lastClass = "-"; lastCause = null;
        try {
            service.submit(student, file, kb, now);
            return "Submission accepted";
        } catch (SubmissionStorageException e) {
            lastClass = e.getClass().getSimpleName(); lastCause = e.getCause();
            return "Sorry, your answer could not be saved. Please try again.";   // technical detail hidden
        } catch (ExamException e) {
            lastClass = e.getClass().getSimpleName();
            return e.getMessage();
        }
    }
}

public class ExamPortal {
    /** Re-throws WITHOUT the cause: the original IOException is lost. */
    static void storeLosingCause() throws ExamException {
        try {
            throw new IOException("Disk quota exceeded");
        } catch (IOException e) {
            throw new ExamException("Could not store answer");       // cause not passed
        }
    }

    static void storeKeepingCause() throws ExamException {
        try {
            throw new IOException("Disk quota exceeded");
        } catch (IOException e) {
            throw new ExamException("Could not store answer", e);    // cause kept
        }
    }

    public static void main(String[] args) {
        Controller c = new Controller();
        LocalDateTime open = LocalDateTime.of(2026, 11, 20, 10, 0);
        LocalDateTime late = LocalDateTime.of(2026, 11, 20, 17, 30);

        System.out.println("=== Failure scenarios (one per exception) ===");
        Object[][] sc = {
            {"S100", "answer.pdf",   120L, open},
            {"S100", "answer.pdf",   120L, late},
            {"S999", "answer.pdf",   120L, open},
            {"S100", "answer.pdf",   800L, open},
            {"S100", "bad_disk.pdf", 120L, open},
        };
        String[] names = {"valid submission", "exam window closed", "student not registered", "file too large", "storage failure"};
        for (int i = 0; i < sc.length; i++) {
            String msg = c.handle((String) sc[i][0], (String) sc[i][1], (Long) sc[i][2], (LocalDateTime) sc[i][3]);
            System.out.printf("S%d %-24s -> exception: %-26s | student sees: %s%n", i + 1, names[i], Controller.lastClass, msg);
            if (Controller.lastCause != null) System.out.println("     logged cause: " + Controller.lastCause);
        }

        System.out.println("\n=== Chaining kept: getCause() and full chained stack trace ===");
        try {
            new ServiceLayer().submit("S100", "bad_disk.pdf", 120, open);
        } catch (ExamException e) {
            System.out.println("getMessage(): " + e.getMessage());
            System.out.println("getCause():   " + e.getCause());
            e.printStackTrace(System.out);
        }

        System.out.println("\n=== Cause lost when re-thrown without it ===");
        try { storeKeepingCause(); } catch (ExamException e) {
            System.out.println("with cause   : getCause() = " + e.getCause());
        }
        try { storeLosingCause(); } catch (ExamException e) {
            System.out.println("without cause: getCause() = " + e.getCause());
            e.printStackTrace(System.out);
            try { System.out.println("Cause: " + e.getCause().getMessage()); }
            catch (NullPointerException npe) { System.out.println("StorageDemo-style line e.getCause().getMessage() -> NullPointerException"); }
        }
    }
}
