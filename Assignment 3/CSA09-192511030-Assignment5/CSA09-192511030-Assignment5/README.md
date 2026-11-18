# CSA09-192511030-Assignment5

**Student:** Muthu Krishnan K  **Register No:** 192511030
**Course:** Programming in Java (CSA0916) - Assignment 5 (CO5): Data Persistence Engineering
**Java version:** OpenJDK 21  **Database:** MySQL-compatible server (tested on MariaDB 10.11) + JDBC driver

## Folder layout
| Folder | Content |
|---|---|
| `PartA/` | Part A pseudocode (the full design report is `Assignment5_Report_Muthu_Krishnan_K_192511030.pdf`) |
| `Task01/` | B1 - bus-pass text file store (`PassStore`, TODO 1), buffered line count, search benchmark |
| `Task02/` | B2 - unsafe vs PreparedStatement login, damaged-data tests |
| `Task03/` | B3 - `PassLoader` (TODO 1-3), SQL script, JDBC timing, transaction failure test |
| `Task04/` | B4 - migration with DatabaseMetaData, concurrency test, 800,000-record decision benchmark |

Each task folder has `src/`, input/`sql/` files, `output_*.txt` (recorded output) and `screenshots/`.

## Set-up (once)
```sql
CREATE DATABASE buspass_test;
CREATE USER 'bususer'@'localhost' IDENTIFIED BY 'buspass123';
GRANT ALL ON buspass_test.* TO 'bususer'@'localhost';
```
Download a JDBC driver jar and point `JDBC_JAR` to it (default `/usr/share/java/mariadb-java-client.jar`).
Defaults are in `Db.java`; override with environment variables `DB_URL`, `DB_USER`, `DB_PASS`.
For **MySQL Connector/J** use `DB_URL="jdbc:mysql://localhost:3306/buspass_test?rewriteBatchedStatements=true"`.

## Compile and run (in this order; Task02 needs Task01 compiled)
```bash
cd Task01 && ./run.sh          # ./run.sh quick  skips the 50 MB one-byte test
cd ../Task02 && ./run.sh
cd ../Task03 && ./run.sh
cd ../Task04 && ./run.sh
```

## Result notes
- **Task01:** find(P1003) returns the record, find(P1002) returns null (damaged line). 50 MB line count: one-byte read 11,506 ms (52.4 M calls), byte[8192] 30 ms (6,401 calls), readAllLines 326 ms (+99 MB heap). Scan search of 100,000 records: 24.7 ms per search; HashMap: 130 ms load, 0.05 ms for 200 searches.
- **Task02:** the unsafe login accepts 3 injection inputs; the PreparedStatement version rejects all. Six damaged lines out of 8 are skipped without a crash.
- **Task03:** 100,000 inserts: Statement 12,013 ms, PreparedStatement 12,442 ms, one transaction 2,008 ms, batch 2,036 ms. Forced failure: 500 rows left with auto-commit, 0 rows with a transaction.
- **Task04:** 5,000 lines -> 4,980 loaded, 20 rejected with reasons. At 800,000 passes: DB look-up 0.10 ms vs 62.8 ms text scan; 8 concurrent writers damaged 9 text lines, the database lost nothing. Decision: database.

Timings are from one machine and vary between runs.
