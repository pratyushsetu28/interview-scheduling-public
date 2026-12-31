![Interview Scheduling architecture](docs/assets/banner.svg)

# Interview Scheduling

**Java · Quarkus · OptaPlanner · Constraint Streams · Google Sheets**

A scheduling prototype that assigns interviewers to interviews while checking panel eligibility, skill level, availability, breaks and location. A browser UI starts/stops the solver and shows the current schedule. Google Sheets can supply the scheduling data and receive published output.

[Portfolio](https://pratyushsetu28.github.io/pratyushsetu28/) · [Constraint implementation](src/main/java/org/acme/employeescheduling/solver/EmployeeSchedulingConstraintProvider.java)

## Architecture

```mermaid
flowchart TD
  Sheets["Operator-owned Google Sheets"] --> Bootstrap["DemoDataGenerator / import"]
  Bootstrap --> Domain["Employee / Interview / Availability / Break"]
  Domain --> DB["Panache repositories / H2"]
  DB --> Solution["EmployeeSchedule planning solution"]
  Constraints["Constraint Streams / HardSoftScore"] --> Solver["OptaPlanner SolverManager"]
  Solution --> Solver
  Solver --> REST["/schedule resource"]
  REST --> UI["Browser schedule UI"]
  REST --> Publish["Explicit publish action / Google integration"]
```

| Path | Responsibility |
| --- | --- |
| `src/main/java/org/acme/employeescheduling/domain/` | Employees, interviews, availability, breaks and planning solution |
| `.../solver/EmployeeSchedulingConstraintProvider.java` | Score rules used to evaluate candidate assignments |
| `.../bootstrap/DemoDataGenerator.java` | Startup schedule state and Google Sheets/local workbook import paths |
| `.../rest/EmployeeScheduleResource.java` | Read schedule, solve, stop and publish operations |
| `.../persistence/` | Panache persistence repositories |
| `src/main/resources/META-INF/resources/` | Browser HTML/JavaScript interface |
| `src/main/resources/application.properties` | Solver time budget, database and environment profiles |
| `src/test/java/` | Existing solver/application tests |

## What the solver scores

The provider registers seven constraints. All reviewed penalties use `HardSoftScore.ONE_HARD`; the score type supports soft scores, but these rules do not define a balanced preference/fairness objective.

| Constraint | Intended condition |
| --- | --- |
| Required panel skill | Technical interviews need a technical panel member; other rounds need manager-panel eligibility |
| Required skill level | Interviewer's technical/manager skill must meet the round's requested level |
| No overlapping interviews | One interviewer must not conduct overlapping interviews; overlap minutes are penalized |
| Interview spacing | At least 30 minutes between sequential interviews for the same interviewer |
| Availability | Interview must fit within an employee's date-specific availability |
| Break exclusion | Interview must not overlap a date-specific break |
| Location/online match | Assignment must match online capability or physical location |

The solver has a default **30-second** spent-time limit. A time-limited heuristic search does not prove optimality or guarantee feasibility when inputs conflict. Inspect the returned hard score before accepting a schedule.

## Local setup

The Maven build targets Java 11 and declares Quarkus 3.0.0.Final / OptaPlanner 9.38.0.Final. Use a JDK and Maven compatible with those historical versions. This snapshot has not been compiled in the portfolio update because Maven was unavailable.

```sh
git clone https://github.com/pratyushsetu28/interview-scheduling-public.git
cd interview-scheduling-public
mvn test
```

The default startup mode is `SMALL`, which currently calls the Google Sheets import methods. To explore startup without credentials or employee data, select the existing `NONE` mode:

```sh
mvn quarkus:dev -Dschedule.demoData=NONE
```

Open `http://localhost:8080` after a successful start. `NONE` initializes schedule state and skips imported employees/interviews; an empty UI is expected and is not a populated scheduling demo. This command is a source-derived setup path, not a verified build result.

Development uses an in-memory H2 database with **drop-and-create** schema generation. Restarting loses development records. Do not point these defaults at a database containing valuable data. Test/native profiles use H2 TCP configuration; review their test resources/profile setup when diagnosing those modes.

## Populate your own data

For the Google path, create your own project, enable the APIs used by the import/publish code, and grant a service account access to a test spreadsheet. Keep its credential file outside the repository. Export:

```sh
export GOOGLE_APPLICATION_CREDENTIALS=/absolute/path/outside/repo/service-account.json
export GOOGLE_SPREADSHEET_ID=your_test_spreadsheet_id
mvn quarkus:dev
```

Use synthetic interview/employee information. The importer expects tabs named `Employee`, `Availability`, `Break` and `Interview`, with positional columns and specific date/boolean/numeric parsing. Read the corresponding `generate*GDrive` methods in `DemoDataGenerator.java` before designing the workbook; this release does not include a validated blank template. Employee names are used to associate availability/breaks, so names must match the imported employee records.

Alternative local `.xlsx` methods reference `employee_data.xlsx`, `employee_availability_data.xlsx`, `employee_break.xlsx` and `interview.xlsx` beneath the bootstrap source directory. They are not the active default import path. Personal development workbooks are intentionally omitted; switching to those methods requires your own files and a deliberate code/configuration change.

## HTTP operations

| Method/path | Behavior |
| --- | --- |
| `GET /schedule` | Return the current planning schedule |
| `POST /schedule/solve` | Start asynchronous solving |
| `POST /schedule/stopSolving` | Stop the solver |
| `POST /schedule/publish` | Publish schedule data; inspect the Google write path before using it |

A useful manual test uses a tiny synthetic dataset with one feasible assignment, then introduces one conflict at a time. Verify each hard constraint with focused tests before relying on generated schedules. No real employee scheduling or external publishing operation was performed in this update.

## Known correctness issues from source review

- The break-overlap predicate uses `interviewEnd >= breakStart || interviewStart <= breakEnd`. That OR condition can penalize non-overlapping intervals; an interval-overlap check normally needs both bounds to overlap. Boundary semantics must be specified and tested.
- Location matching joins an interview to all of an employee's availability rows without the same date join used by the availability rule. Unrelated availability rows can therefore affect the penalty.
- Several round-selection branches assume a single technical/manager round type. Validate ambiguous flags and threshold inputs.
- Spreadsheet imports rely on fixed positions and existing employee matches. Add schema validation and actionable missing-data errors.

These are findings, not silently repaired solver behavior. The public snapshot is a prototype requiring solver and integration validation before use.

## Publication and credential history

This public repository has a **fresh, sanitized source history**. It excludes the original credential JSON, employee spreadsheets, database dumps and old Git objects. The original `interview-scheduling` repository remains private because its historical commits contain a Google service-account private key. **Revoke/rotate that old key in Google Cloud before reusing the integration.** The public copy uses environment variables and contains no replacement private key.

Source/secret scans passed for this fresh publication. No Maven build, full solver test run or Google API round trip was verified here.

## References

- [OptaPlanner source and documentation](https://github.com/kiegroup/optaplanner) — solver and Constraint Streams implementation background; use documentation matching the declared version.
- [Quarkus guides](https://quarkus.io/guides/) — REST, configuration and persistence framework; current guides can differ from this older version.
- [Google Sheets API](https://developers.google.com/workspace/sheets/api/guides/concepts) — spreadsheet integration concepts.
- [Google service accounts](https://cloud.google.com/iam/docs/service-account-overview) — external credential ownership and access management.
