# Part A - Pseudocode (Muthu Krishnan K, 192511030)

The design explanations, layouts and complexity tables are in the report PDF.

## add
```
ALGORITHM AddPass(file, pass)
INPUT  : file - path of the pass file; pass - record with 7 fields
OUTPUT : SUCCESS or an error code
BEGIN
  1. IF any field of pass is empty OR contains '|' or a line break THEN RETURN INVALID_FIELD
  2. IF regNo is not 9 digits OR route <= 0 OR validity is not a date OR amount < 0
       THEN RETURN INVALID_FIELD
  3. line <- JOIN(id, regNo, name, route, stop, validity, amount) USING '|'
  4. OPEN file in APPEND mode (create the file if it does not exist)
  5. IF the last byte of the file is not '\n' THEN WRITE '\n'      // repair a torn last line
  6. WRITE line + '\n' with ONE write call
  7. FLUSH the buffer and FORCE the data to disk (sync)
  8. CLOSE file
  9. RETURN SUCCESS
END
```

## parse
```
ALGORITHM Parse(line)
INPUT  : line - one line of text
OUTPUT : a Pass record, or NULL when the line is damaged
BEGIN
  1. IF line is blank THEN RETURN NULL
  2. fields <- SPLIT(line, '|') keeping empty fields
  3. IF COUNT(fields) != 7 THEN RETURN NULL
  4. TRY convert route and amount to numbers and validity to a date
     CATCH conversion error THEN RETURN NULL
  5. IF regNo is not 9 digits OR route <= 0 OR amount < 0 THEN RETURN NULL
  6. RETURN record built from fields
END
```

## find
```
ALGORITHM FindPass(file, id)
INPUT  : file - path of the pass file; id - pass ID to search
OUTPUT : the matching record, or NULL
BEGIN
  1. IF file does not exist THEN RETURN NULL                 // empty store
  2. OPEN file with a buffered reader
  3. lineNo <- 0
  4. WHILE a line can be read DO
       lineNo <- lineNo + 1
       rec <- Parse(line)
       IF rec = NULL THEN LOG "damaged line", lineNo; CONTINUE   // skip, never stop
       IF rec.id = id THEN CLOSE file; RETURN rec
     END WHILE
  5. CLOSE file
  6. RETURN NULL
END
```

## list
```
ALGORITHM ListByRoute(file, route)
INPUT  : file - path of the pass file; route - route number
OUTPUT : list of valid passes on that route
BEGIN
  1. result <- empty list
  2. IF file does not exist THEN RETURN result
  3. OPEN file with a buffered reader
  4. WHILE a line can be read DO
       rec <- Parse(line)
       IF rec != NULL AND rec.route = route THEN ADD rec TO result
     END WHILE
  5. CLOSE file
  6. RETURN result
END
```

## count_slow
```
ALGORITHM CountLinesByteByByte(file)
BEGIN
  1. lines <- 0; calls <- 0
  2. OPEN file as a raw input stream
  3. REPEAT
       b <- READ ONE BYTE                    // one call to the operating system per byte
       calls <- calls + 1
       IF b = '\n' THEN lines <- lines + 1
     UNTIL b = END_OF_FILE
  4. RETURN lines                              // calls = fileSize + 1
END
```

## count_fast
```
ALGORITHM CountLinesBuffered(file)
INPUT  : file - path of the attendance log
OUTPUT : number of lines
BEGIN
  1. lines <- 0; calls <- 0
  2. buffer <- NEW byte array of 8192 bytes
  3. OPEN file as a raw input stream
  4. REPEAT
       n <- READ up to 8192 bytes INTO buffer       // one operating-system call per block
       calls <- calls + 1
       FOR i <- 0 TO n - 1 DO
         IF buffer[i] = '\n' THEN lines <- lines + 1
       END FOR
     UNTIL n = END_OF_FILE
  5. CLOSE file
  6. RETURN lines                    // calls = CEILING(fileSize / 8192) + 1
END
```

## dao_iface
```
INTERFACE Dao<T, K>                     // T = entity type, K = primary-key type
  insert(entity : T)  -> integer          // rows inserted
  findById(key : K)   -> T or NULL
  findAll()           -> list of T
  update(entity : T)  -> integer          // rows updated
  delete(key : K)     -> integer          // rows deleted
END INTERFACE

ABSTRACT CLASS JdbcDao<T, K> IMPLEMENTS Dao<T, K>          // the COMMON steps, written once
  ABSTRACT : table, keyColumn, columns, mapRow(row) -> T, bind(stmt, entity), keyOf(entity) -> K
  insert(e):    OPEN connection; PREPARE "INSERT INTO table(columns) VALUES (?,...)"
                bind(stmt, e); RETURN EXECUTE UPDATE; CLOSE all (also on error)
  findById(k):  PREPARE "SELECT * FROM table WHERE keyColumn = ?"; SET 1st parameter <- k
                EXECUTE QUERY; IF a row exists THEN RETURN mapRow(row) ELSE RETURN NULL; CLOSE all
  findAll():    PREPARE "SELECT * FROM table"; EXECUTE QUERY; FOR EACH row ADD mapRow(row); RETURN list
  update(e):    PREPARE "UPDATE table SET col=?,... WHERE keyColumn = ?"; bind(stmt, e)
                SET last parameter <- keyOf(e); RETURN EXECUTE UPDATE
  delete(k):    PREPARE "DELETE FROM table WHERE keyColumn = ?"; SET 1st parameter <- k; RETURN EXECUTE UPDATE
END CLASS

CLASS StudentDao EXTENDS JdbcDao<Student, String>             // only the DIFFERENT parts
  table     <- "student";  keyColumn <- "reg_no"
  columns   <- (reg_no, name, department, email, study_year)
  mapRow(r) <- NEW Student(r.reg_no, r.name, r.department, r.email, r.study_year)
  bind(s,e) <- s.1 <- e.regNo; s.2 <- e.name; s.3 <- e.department; s.4 <- e.email; s.5 <- e.year
  keyOf(e)  <- e.regNo
END CLASS
```

## transfer
```
ALGORITHM TransferWallet(hostelWalletId, canteenWalletId, amount = 500)
INPUT  : two wallet IDs and the amount in rupees
OUTPUT : SUCCESS, INSUFFICIENT_BALANCE or FAILED
BEGIN
  1. conn <- OPEN database connection
  2. conn.autoCommit <- FALSE                         // start ONE transaction
  3. TRY
       a. rows1 <- EXECUTE "UPDATE wallet SET balance = balance - ?
                            WHERE id = ? AND balance >= ?"  WITH (amount, hostelWalletId, amount)
       b. IF rows1 != 1 THEN ROLLBACK; RETURN INSUFFICIENT_BALANCE
       c. rows2 <- EXECUTE "UPDATE wallet SET balance = balance + ? WHERE id = ?"
                           WITH (amount, canteenWalletId)
       d. IF rows2 != 1 THEN ROLLBACK; RETURN FAILED        // canteen wallet does not exist
       e. COMMIT                                            // both updates become permanent together
       f. RETURN SUCCESS
     CATCH any SQL error or power/network failure
       g. ROLLBACK                                          // neither update survives
       h. RETURN FAILED
     FINALLY
       i. conn.autoCommit <- TRUE; CLOSE conn
END
```

## login_unsafe
```
UNSAFE:  sql <- "SELECT * FROM users WHERE username='" + u + "' AND password='" + p + "'"
         rs  <- EXECUTE sql ; RETURN (rs has a row)

         input  u = "admin' -- "   p = anything
         sql    = SELECT * FROM users WHERE username='admin' -- ' AND password='anything'
                                                          ^^^^ everything after -- is a comment

         input  u = "' OR '1'='1"  p = "' OR '1'='1"
         sql    = ... WHERE username='' OR '1'='1' AND password='' OR '1'='1'      (always TRUE)
```

## login_safe
```
ALGORITHM SafeLogin(u, p)
INPUT  : username u and password p typed by the user
OUTPUT : TRUE when the pair exists, otherwise FALSE
BEGIN
  1. stmt <- PREPARE "SELECT 1 FROM users WHERE username = ? AND password = ?"   // fixed SQL text
  2. stmt.param(1) <- u                      // sent as DATA, never parsed as SQL
  3. stmt.param(2) <- p
  4. rs <- EXECUTE QUERY stmt
  5. found <- (rs has a row)
  6. CLOSE rs and stmt                       // try-with-resources
  7. RETURN found
END                                          // (production: store a salted hash, compare hashes)
```

