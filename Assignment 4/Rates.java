import java.util.LinkedHashMap;
import java.util.Map;

/** Conversion logic kept outside the windows. Fixed illustrative rates (units per 1 USD). */
public class Rates {
    private static final Map<String, Double> PER_USD = new LinkedHashMap<>();
    static { PER_USD.put("USD", 1.0); PER_USD.put("INR", 83.0); PER_USD.put("EUR", 0.92); PER_USD.put("GBP", 0.79); PER_USD.put("JPY", 150.0); }
    public static final String[] CODES = PER_USD.keySet().toArray(new String[0]);
    public static double convert(double amount, String from, String to) { return amount / PER_USD.get(from) * PER_USD.get(to); }
}
