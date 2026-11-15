import java.util.HashSet;
import java.util.Set;

public class StudentBefore {
    public static void main(String[] args) {
        Set<Student> scans = new HashSet<>();
        scans.add(new Student("192511039", "Muthu"));
        scans.add(new Student("192511040", "Arun"));
        scans.add(new Student("192511039", "Muthu"));   // same student scanned again at another gate
        System.out.println("Unique students: " + scans.size());
    }
}

class Student {
    private final String regNo;
    private final String name;
    Student(String regNo, String name) { this.regNo = regNo; this.name = name; }

    @Override public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Student)) return false;
        return regNo.equals(((Student) o).regNo);
    }
    // TODO 1: hashCode() NOT overridden yet (run 1 = before completing TODO 1)
}
