import java.util.Locale;

/** One bus-pass record. Text layout: id|regNo|name|route|stop|validity|amount */
public record Pass(String id, String regNo, String name, int route, String stop, String validity, double amount) {
    public String toLine() {
        return String.join("|", id, regNo, name, String.valueOf(route), stop, validity,
                String.format(Locale.ROOT, "%.2f", amount));
    }
}
