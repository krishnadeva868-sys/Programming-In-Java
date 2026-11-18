# CSA09-192511039-Assignment3 – Exception Handling and Multithreading (CO3)

- **Student A:** Muthu Krishnan K – 192511039
- **Student B:** <Partner Name> – <Partner Register Number>
- **Java version:** OpenJDK 21 (works with Java 17+)
- **Report:** `Assignment3_Report_Muthu_Krishnan_K_192511039.pdf` (joint report with Student A / Student B sections)

Open a terminal in the question folder, then compile and run as shown. Every program was executed and its output is saved next to it (`output.txt` and similar). Add your own console screenshots to each folder.

| Q | Folder | Compile | Run | Result |
|---|---|---|---|---|
| Q1 ATM | `Q1` | `javac ATM.java ErrorCodeBench.java` | `java ATM`, `java ATM uncaught`, `java ErrorCodeBench` | 7 tests, each with the expected catch block; `finally` ran every time |
| Q1 catch order | `Q1` | copy `CatchOrderError.java.txt` to `CatchOrderError.java`, `javac CatchOrderError.java` | – | compile error: exception already caught |
| Q2 Complete the Code | `Q2/StorageDemo` | `javac StorageDemo.java` | `java StorageDemo` | matches expected output |
| Q2 Portal | `Q2/Portal` | `javac ExamPortal.java` | `java ExamPortal` | 5 scenarios, chained trace, lost-cause demo |
| Q2 cost of exceptions | `Q2` | `javac StackTraceBench.java` | `java StackTraceBench` | stack-trace cost table |
| Q3 | `Q3` | `javac ReportGenerator.java` | `java ReportGenerator` | leaky version leaves 2 handles open, other two 0 |
| Q4 | `Q4` | `javac *.java` | `java Scanning`, `java Experiments`, `java DaemonDemo`, `java PoolVersion` | total 132; order varies run to run |
| Q5 | `Q5` | `javac *.java` | `java SeatBooking`, `java SeatBookingUnsync`, `java SeatExperiments` | Seats sold: 10 |
| Q6 | `Q6` | `javac *.java` | `java TokenCounter`, `java CounterTests`, `java Wallets`, `java AltDesigns` | Sum of tokens collected: 210 |
| Q7 | `Q7` | `javac ResultProcessor.java` | `java ResultProcessor` | sample 6/2/2 correct; 10,000 files counted exactly |

Run `Q3` and `Q7` from inside their own folder (they read `input/` and `sample_input/`).
