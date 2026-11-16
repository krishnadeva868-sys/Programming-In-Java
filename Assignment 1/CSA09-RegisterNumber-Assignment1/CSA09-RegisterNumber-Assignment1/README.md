# CSA09-<RegisterNumber>-Assignment1 – Campus Smart-Parking System

- **Name:** <Your Name>
- **Register Number:** <RegisterNumber>
- **Java version:** 21 (works with Java 17+)

Full answers for Tasks 1–12 are in [REPORT.md](REPORT.md).

## How to compile and run

| Task | Folder | Compile | Run | Result |
|---|---|---|---|---|
| 3 – Complete the Code (ParkingFacility) | `Task03` | `javac ParkingFacility.java` | `java ParkingFacility` | matches expected output |
| 8 – Complete the Code (FeeDemo) | `Task08` | `javac FeeDemo.java` | `java FeeDemo` | matches expected output |
| 11 – Full system + tests | `Task11` | `javac -d out $(find src -name "*.java")` | `java -cp out parking.app.Main` | 18/18 tests pass |
| 11 – Benchmark (array vs ArrayList vs HashMap) | `Task11` | `javac Benchmark.java` | `java Benchmark` | HashMap is O(1), others O(n) |
| 12 – Changed requirements (e-bike, van, day pass, 5 floors) | `Task12` | `javac -d out $(find src -name "*.java")` | `java -cp out parking.app.Main` | 14/14 tests pass |

On Windows, replace `$(find ...)` with `javac -d out src\parking\model\*.java src\parking\service\*.java src\parking\app\*.java`.

Each task folder has an `output.txt` with the program output. Add your own screenshots of the console to each folder (`screenshot.png`).

Tasks 1, 2, 4, 5, 6, 7, 9, 10 are theory/design tasks answered in `REPORT.md`.
