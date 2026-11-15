# CSA09-192511039-Assignment2 — Programming in Java (CO2: Strings and Collections)

- Name: Muthu Krishnan K
- Register number: 192511039
- Java version: OpenJDK 21 (any Java 17+ works)

## How to run (from this folder)
Each program is a single file, so no separate compile step is needed:

| Task | Command | Result |
|---|---|---|
| Q1 | `java Q1/TicketBench.java` | `String +` is up to ~250x slower than StringBuilder on big tickets |
| Q2 | `java Q2/PlaylistBench.java` | ArrayList wins on get/middle ops; LinkedList only wins at the front; ArrayDeque for Up Next |
| Q3 | `cd Q3/CompleteTheCode && java StudentBefore.java` then `java StudentAfter.java`; `cd .. && java ContractExperiments.java` | Before TODO 1: 3 unique. After: 2 unique |
| Q4 | `java Q4/PharmacyBench.java` | HashMap/LinkedHashMap lookups are fastest; TreeMap gives code order natively |
| Q5 | `java Q5/RankingDemo.java` | Comparator chain ranks correctly; subtraction comparator breaks transitivity |
| Q6 | `cd Q6 && java Triage.java` and `java TriageExperiments.java` | Output matches the hand-worked order; aging fixes starvation |
| Q7 | `java Q7/PharmacyRedesign.java` | Dual index (LinkedHashMap + TreeMap) cuts report time from 2.7 s to 0.2 s |

(To compile normally: `javac File.java && java File`.)

Each folder has `output.txt` with the recorded output. Add your own output screenshots in each folder.
Answers and analysis are in `REPORT.md`.
