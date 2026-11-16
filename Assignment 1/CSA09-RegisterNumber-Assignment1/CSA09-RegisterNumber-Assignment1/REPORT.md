# Assignment 1 (CO1) – Campus Smart-Parking System

**Name:** <Your Name>  **Register No:** <RegisterNumber>
**GitHub:** https://github.com/<username>/CSA09-<RegisterNumber>-Assignment1

---

## Task 1 – Understand the Problem and Identify the Objects

**Inputs:** vehicle type, registration number, pass type (none / monthly), entry time, exit time, kWh used (EVs).
**Outputs:** allocated {floor, slot}, ticket number, fee, "full" message, error messages.

**Candidate classes and why they are needed**

| Class | Responsibility |
|---|---|
| `Vehicle` (abstract) + `TwoWheeler`, `Car`, `ElectricCar` | holds reg. no.; each type knows its own hourly rate |
| `Chargeable` (interface) | capability only EVs have: `chargingFee(kWh)` |
| `ParkingTicket` | ticket no., vehicle, slot, entry time, pass |
| `ParkingFacility` | the slots; allocate and release |
| `ParkingService` | enter/exit workflow; connects ticket, slot and fee |
| `VehicleFactory` | creates a vehicle from a type string; rejects unknown types |

**Business rules:** a slot holds at most one vehicle; a ticket number is never reused; a reg. number can be parked only once at a time; monthly-pass holders pay nothing; every started hour is billed; daily maximum is 8 billable hours; invalid slot release returns false.
**Assumptions:** any vehicle can use any slot; time is given as `LocalDateTime`; EV charging is Rs 9/kWh; rates: two-wheeler Rs 10/h, car Rs 30/h, EV Rs 40/h.

**Alternative (parallel String arrays `regNo[]`, `type[]`, `entryTime[]`):** search by reg. no. is O(n) in both designs when scanning, but the object design stores one reference per vehicle (header ≈ 16 B + fields) and adding an attribute means adding one field; with parallel arrays a new attribute means a new array and every insert/delete must keep all arrays in step (easy to break). Space per vehicle is similar, O(1) per vehicle in both, but objects carry header overhead.

## Task 2 – Data Representation

| Field | Type | Reason |
|---|---|---|
| slot / floor number | `int` | small whole numbers, array indices |
| vehicle number | `String` | contains letters and digits |
| entry time | `LocalDateTime` | safe date/time arithmetic |
| duration | `int` minutes | whole minutes |
| fee | `double` | rupees may be fractional (Rs 0.5 rates possible) |
| slots | `String[][]` jagged array | each floor can have a different size |

Input is read through method arguments in the test driver (`Main`); `Scanner` can be used in the same way for a console version.

**Casting risk:** `double hours = minutes / 60;` with `minutes = 130` gives `2.0`, not `2.17`, so the fee is charged for 2 hours instead of 3. Fix: integer ceiling `(minutes + 59) / 60` (no cast, no floating point).

**Alternative (1-D array, index = floor × slotsPerFloor + slot, or `ArrayList<String[]>`):** 1-D works only if every floor has the same size; with different sizes the formula breaks, so an offset table is needed. Locating a slot is O(1) in the jagged array and the 1-D array, O(1) in ArrayList (`get(f)[s]`). Space: all O(F×S); the 1-D array wastes space if sized for the largest floor.

## Task 3 – Control Logic

**Pseudocode – allocate**
```
FUNCTION allocate(vehicleNo)
    FOR each floor f FROM 0 TO floors - 1
        FOR each slot s FROM 0 TO slotsOnFloor(f) - 1
            IF slots[f][s] IS NULL THEN
                slots[f][s] <- vehicleNo
                RETURN {f, s}          // search stops at first free slot
            END IF
        END FOR
    END FOR
    RETURN NULL                         // facility full
END FUNCTION
```

**Pseudocode – fee**
```
FUNCTION computeFee(minutes, rate, pass)
    IF pass = MONTHLY THEN RETURN 0
    hours <- (minutes + 59) DIV 60
    IF hours > 8 THEN hours <- 8        // daily maximum
    RETURN hours * rate
END FUNCTION
```
Fee slabs are `if` tests (pass, daily maximum); the vehicle type is chosen by a `switch` in `VehicleFactory`. Code: `Task03/ParkingFacility.java`; output matches the expected output.

**Alternative (free count per floor + stack of free slots):** `allocate` becomes pop from the stack, O(1); `release` pushes the slot, O(1). The scanning version is O(F×S) worst case for `allocate` and O(1) for `release`. Extra space: scanning O(1); stack O(F×S) plus O(F) counters.

## Task 4 – Classes, Objects and Constructors

`ParkingTicket` has two constructors: the full one, and one that omits the entry time and calls `this(..., LocalDateTime.now())` (constructor chaining). Every field is set in the constructor, so a ticket can never exist half-built. `Vehicle` validates the reg. no. in its constructor.

**Alternative (default constructor + setters / static factory):** with setters an object can exist in an invalid state until all setters are called; a factory method can validate before returning. Creating n tickets is O(n) time and O(n) space in all three approaches; setters add a few extra method calls per object.

## Task 5 – static Members and Object Life Cycle

- `static int counter` in `ParkingTicket` – one counter for all tickets; an instance variable would restart at zero for each ticket and reuse numbers. `static { counter = 1000; }` initialises it.
- `static` methods: `ParkingTicket.issuedCount()`, `VehicleFactory.create()` (no object needed).
- After exit, the ticket reference in `active[f][s]` is set to `null`, so the ticket has no references and is eligible for garbage collection.
- Objects are passed by reference value: `enter(Vehicle, PassType, LocalDateTime)` receives references and returns a `ParkingTicket` reference.

**Alternative (non-static counter held in a manager object):** works but the manager must be shared and passed everywhere; static is simpler. Both O(1) per ticket and O(1) space for the counter.

## Task 6 – Inheritance Hierarchy

```
        «interface»          Vehicle (abstract)
        Chargeable          - regNo : String
        + chargingFee()     + calculateFee(minutes)
             ▲              # ratePerHour() {abstract}
             .                  ▲        ▲
             .           TwoWheeler      Car
             .                            ▲
             └─ implements ──────── ElectricCar
```
Type: **hierarchical** (TwoWheeler and Car extend Vehicle) and **multilevel** (ElectricCar → Car → Vehicle). Subclasses inherit `regNo`, `getRegNo()`, `calculateFee()`; each adds/overrides `ratePerHour()`; `ElectricCar` adds `chargingFee()`. `super(regNo)` passes data up to the constructor.

**Constructor trace for `new ElectricCar("TN03C3")`:** `ElectricCar()` → calls `Car()` → calls `Vehicle()` (sets `regNo`) → body of `Car` → body of `ElectricCar`. Execution order: Vehicle, Car, ElectricCar.

**Alternative (composition: Vehicle has-a VehicleType holding the rate):** one `Vehicle` class and a `VehicleType` object; no hierarchy but behaviour that differs (like EV charging) is awkward. Time per call O(1) both; space has one extra object reference per vehicle.

## Task 7 – Method Overriding and final

- `ratePerHour()` is overridden in each subclass because the rate differs; `calculateFee()` is shared in `Vehicle` and calls it (template-style).
- `@Override` makes the compiler check the signature; rules: same name/parameters, compatible return type, access not reduced.
- `final`: `regNo` (never changes after creation), `DAILY_MAX_HOURS` (constant), and `static final` constants.
- `equals()` compares reg. no.; `hashCode()` uses `regNo.hashCode()` (equal objects have equal hash codes); `toString()` returns `Type[regNo]`.

**Alternative (one `calculateFee` with `switch` on a type field):** time per fee is O(1) for a `switch` (or up to O(k) with if-else); but adding a type means editing that method (1 existing class changes) instead of adding a new class (0 existing classes change).

## Task 8 – Polymorphism

- Compile-time: overloading – `calculateFee(int)` and `calculateFee(int, LocalDateTime)` (Task 12).
- Runtime: `Vehicle v = new Car(..); v.calculateFee(130);` – declared type `Vehicle`, actual object `Car`, method executed `Vehicle.calculateFee` which calls `Car.ratePerHour()` chosen at run time.
- No if-else chain on vehicle type is needed in the fee code.

`Task08/FeeDemo.java` output matches the expected output. The last line prints `true` because `equals()` compares only reg. no. For a real car park this is correct: a reg. number identifies one physical vehicle, so the same number can't be parked twice.

**Alternative (`instanceof` + casts):** each call does up to k checks, O(k) vs O(1) dispatch, and every new type adds another branch in each place such code is used.

## Task 9 – Abstract Classes and Interfaces

`Vehicle` is an **abstract class** because it holds state (`regNo`), a constructor and shared code. `Chargeable` is an **interface** because charging is a capability that unrelated classes could have, and a class can implement several interfaces. A `default` method in an interface is useful for adding behaviour without breaking existing implementers.

**Alternative (Vehicle as an interface, Chargeable as abstract class):** an interface can't have constructors or instance state, so `regNo` would need to live in every class; an abstract `Chargeable` would stop `ElectricCar` from also extending `Car` (single class inheritance). Time per call and space per object are about the same.

## Task 10 – Packages and Access Modifiers

Packages: `parking.model` (Vehicle, ticket, types), `parking.service` (facility, service, factory), `parking.app` (Main). Fields are `private` with getters only (no setters, so objects are immutable once created); constructors validate. `protected` is used for `ratePerHour()` and the `Vehicle` constructor. Wrapper classes: `Integer` is used only through autoboxing in collections (Benchmark); risk: `Integer a = 1000, b = 1000; a == b` is `false`, so use `equals()`.

**Alternative (public fields, validation by callers):** every caller must repeat the same check (n places), a missed check lets an invalid reg. no. or negative duration in. Cost O(1) per check either way.

## Task 11 – Implement, Test and Defend

Code is in `Task11/src`; run output in `Task11/output.txt`. **18 of 18 tests pass.**

| Test | Expected | Actual |
|---|---|---|
| Two-wheeler 130 min | 30.0 | 30.0 |
| Car 90 min | 60.0 | 60.0 |
| EV 130 min + 10 kWh | 210.0 | 210.0 |
| Monthly pass holder | 0.0 | 0.0 |
| Zero-minute stay | 0.0 | 0.0 |
| Exactly 60 min | 30.0 | 30.0 |
| 61 min | 60.0 | 60.0 |
| 20 h (daily max 8 h) | 240.0 | 240.0 |
| Last slot used, next vehicle | null | null |
| Slot reused after exit | true | true |
| Unknown vehicle type | exception | exception |
| Duplicate reg. number | exception | exception |
| Invalid slot (9,9), (-1,0), already free | false | false |
| Negative minutes | exception | exception |

**Alternative (ArrayList / HashMap for active tickets), measured with `Task11/Benchmark.java` (worst-case find on exit):**

| n | array (ns) | ArrayList (ns) | HashMap (ns) |
|---|---|---|---|
| 1,000 | 66,146 | 25,056 | 433 |
| 10,000 | 172,071 | 164,184 | 719 |
| 100,000 | 641,405 | 627,018 | 335 |

Array and ArrayList grow roughly linearly with n (O(n)); HashMap stays flat (O(1) average). Space is O(n) for all, HashMap highest per entry (node + key). For a larger campus the HashMap is better; for 100 slots the array is simple and fast enough. (Exact times vary with the machine.)

## Task 12 – Re-evaluate and Adapt (Day-4 Challenge)

**A. Impact analysis.** A different number of slots per floor is already handled by the jagged array (a 1-D array formula would have broken). E-bike and van are new vehicle types; the time-based van rule needs the entry time, and the one-day pass is a new pass type. Classes **modified:** `PassType` (new constant), `VehicleFactory` (2 new cases), `ParkingService` (one-day pass branch, time-aware fee call), `Vehicle` (one new overloaded method with a default). Classes **extended:** `EBike`, `DeliveryVan` (new). `TwoWheeler`, `Car`, `ElectricCar`, `ParkingFacility`, `ParkingTicket` unchanged.

**B. Evaluation.** New vehicle types are added by writing a new subclass (plus one line in the factory). Pricing is spread: each vehicle's own rule is in its own class (good for per-type rules) but the pass rules are in `ParkingService`. The existing tested classes remain unchanged, and the Task 11 regression tests still give the same results.

**C. Decision: MODIFY (small).** The OO design is retained; no redesign needed. Added `EBike`, `DeliveryVan`, `PassType.ONE_DAY`, and overload `calculateFee(minutes, entryTime)` whose default calls the old method, so old subclasses need no change. Adding a further vehicle type costs one new class plus one factory line.

Test results (`Task12/output.txt`): **14 of 14 pass** – e-bike flat Rs 20 (30 min and 5 h); van 2 h at 10 AM = Rs 120; at 6 PM = Rs 60; entry exactly 9:00 is peak, exactly 17:00 is off-peak; one-day pass Rs 100; regression for car/EV/monthly pass unchanged; 5 floors {10,20,15,30,25} = 100 slots.

**Trade-offs:** the van rate depends on the *entry* time only (assumption); the one-day pass is a fixed Rs 100 (assumption); a `FeeRule` strategy object would centralise pricing further but is more than this assignment needs.
