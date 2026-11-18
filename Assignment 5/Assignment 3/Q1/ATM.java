import java.io.*;
import java.util.*;

/** Checked, user-defined: the caller must decide what to do when funds are short. */
class InsufficientFundsException extends Exception {
    InsufficientFundsException(String m) { super(m); }
}

/** Checked, user-defined: unknown account number. */
class AccountNotFoundException extends Exception {
    AccountNotFoundException(String m) { super(m); }
}

public class ATM {
    static final Map<String, Integer> BALANCE = new HashMap<>();
    static { BALANCE.put("1001", 5000); BALANCE.put("1002", 200); }

    static String lastCatch;
    static boolean lastFinally;

    static int withdraw(String acc, int amount)
            throws InsufficientFundsException, AccountNotFoundException {
        Integer bal = BALANCE.get(acc);
        if (bal == null) throw new AccountNotFoundException("Account " + acc + " not found");
        if (amount > bal) throw new InsufficientFundsException("Balance " + bal + " is less than " + amount);
        BALANCE.put(acc, bal - amount);
        return bal - amount;
    }

    /** Full withdrawal: card file -> parse amount -> validate -> debit. */
    static void process(String cardFile, String acc, String amt) {
        BufferedReader reader = null;
        lastCatch = "none";
        lastFinally = false;
        try {
            reader = new BufferedReader(new FileReader(cardFile));      // FileNotFoundException
            String card = reader.readLine();                            // IOException
            int amount = Integer.parseInt(amt.trim());                  // NumberFormatException
            if (amount <= 0) throw new IllegalArgumentException("Amount must be positive: " + amount);
            int left = withdraw(acc, amount);
            System.out.println("   Dispensed " + amount + " for " + card + ", balance left " + left);
        } catch (FileNotFoundException e) {                // narrower than IOException -> first
            lastCatch = "FileNotFoundException";
            System.out.println("   Card reader not available: " + e.getMessage());
        } catch (IOException e) {                          // broader checked exception -> after
            lastCatch = "IOException";
            System.out.println("   Card read error: " + e.getMessage());
        } catch (NumberFormatException e) {                // narrower than IllegalArgumentException
            lastCatch = "NumberFormatException";
            System.out.println("   Please type digits only: " + e.getMessage());
        } catch (IllegalArgumentException e) {
            lastCatch = "IllegalArgumentException";
            System.out.println("   Invalid amount: " + e.getMessage());
        } catch (InsufficientFundsException | AccountNotFoundException e) {   // multi-catch
            lastCatch = e.getClass().getSimpleName() + " (multi-catch)";
            System.out.println("   Refused: " + e.getMessage());
        } finally {
            lastFinally = true;                            // runs on success and on every failure
            if (reader != null) {
                try { reader.close(); } catch (IOException ignore) { }
            }
        }
    }

    public static void main(String[] args) throws Exception {
        if (args.length > 0 && args[0].equals("uncaught")) {
            // No try/catch here: the exception travels out of main() and the JVM prints the stack trace.
            withdraw("1001", 99999);
            return;
        }
        String[][] tests = {
            {"card_reader.txt", "1001", "1500"},   // T1 valid
            {"card_reader.txt", "1001", "abc"},    // T2 letters instead of a number
            {"card_reader.txt", "1001", "-200"},   // T3 negative amount
            {"card_reader.txt", "1002", "500"},    // T4 more than the balance
            {"no_card.txt",     "1001", "100"},    // T5 card-reader file missing
            {"card_reader.txt", "9999", "100"},    // T6 unknown account
            {"card_reader.txt", "1001", ""},       // T7 empty input
        };
        System.out.printf("%-4s %-16s %-6s %-7s | %-38s %s%n", "Test", "file", "acct", "amount", "catch block executed", "finally");
        for (int i = 0; i < tests.length; i++) {
            System.out.println("T" + (i + 1) + ":");
            process(tests[i][0], tests[i][1], tests[i][2]);
            System.out.printf("%-4s %-16s %-6s %-7s | %-38s %s%n", "T" + (i + 1), tests[i][0], tests[i][1],
                    "\"" + tests[i][2] + "\"", lastCatch, lastFinally ? "executed" : "NOT executed");
        }
    }
}
