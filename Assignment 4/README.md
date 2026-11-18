# CSA09-192511039-Assignment4 - Event-Driven GUI Design (CO4)

- Name: Muthu Krishnan K
- Register number: 192511039
- Course: Programming in Java (CSA0916)
- Java version: OpenJDK 21 (Java 17+ works)

## Compile and run (inside each task folder)
```
javac *.java            # Task 6 DAO also needs mysql-connector-j.jar only to RUN against MySQL (compile does not need it)
java <MainClass>
```

| Task | Main class to run | Result note |
|---|---|---|
| Task01 GUI design review | `FeePanel` (GUI), `FeeServiceTest` (tests) | Window only collects input; `FeeService` validates; 7 service tests + 2 GUI tests pass. `BadFeeWindow.java` is the original flawed design (compile only). |
| Task02 Appointment desk | `AppointmentDesk` (GUI, prints window events), `DeskTest` | Department change refreshes doctors; booking rules tested; Map cache: 4 queries vs 500 queries. |
| Task03 Library search | `LibrarySearch` (GUI), `ResizeShots` | Results area grows with the window; search row and button row keep 33 px height at 3 sizes. |
| Task04 Drawing pad | `DrawingPad` (fixed), `Evidence` | Supplied program: 0 handler runs; fixed program: label = 5 and dots survive repaint. |
| Task05 Currency converter | `ConverterActionListener`, `ConverterNamedInner`, `ConverterAnonymous`, `ConverterLambda`, `Evidence` | Same behaviour in all four styles; button, Enter key and invalid amount tested. |
| Task06 Event registration | `EventApp --demo` (no DB) or `EventApp` (MySQL), `Evidence`, `PagingBenchmark` | Normal, invalid and duplicate registrations tested; paging and SwingWorker used. |

## Task 6 with MySQL
1. Run `sql/schema.sql` (and optionally `sql/seed_100k.sql`) in MySQL 8.
2. Put MySQL Connector/J on the class path and run:
   `java -cp .:mysql-connector-j.jar -Ddb.url=jdbc:mysql://localhost:3306/campus_events -Ddb.user=root -Ddb.password=YOURPASSWORD EventApp`
   (on Windows use `;` instead of `:`).

## Screenshots
The screenshots in each `screenshots/` folder were produced by the `Evidence`/`ResizeShots`/`FeeServiceTest`/`DeskTest` programs, which lay out the same Swing panels and paint them to PNG. Run the GUI classes on your own computer to capture window screenshots as well.

The full report is `Assignment4_Report.pdf`.
