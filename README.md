![Interview Scheduling](docs/assets/banner.svg)

# Interview Scheduling

A Java/Quarkus and OptaPlanner scheduling prototype with availability constraints,
a browser interface, and optional Google Sheets integration.

## Source release preparation

This is a credential-free publication candidate. The original repository remains
private because its older history contains a Google service-account key. No old
Git objects, credential JSON, employee spreadsheets, database dumps, or deployment
artifacts are included here. Revoke/rotate the old Google key before using the
integration again.

## Local setup

The project targets Java 11 and uses Maven (Quarkus 3.0 / OptaPlanner 9.38). Install
those tools, then run `mvn test` and `mvn quarkus:dev` from this folder. This snapshot
has not yet been compiled in the current session because Maven is unavailable.

Google Sheets features require the operator's own external service-account file:
set `GOOGLE_APPLICATION_CREDENTIALS` to its absolute path. Keep the file outside
source control and grant only the permissions required by your own deployment.
Data-loading flows also expect operator-supplied spreadsheet templates. The
personal employee/interview workbooks from development are deliberately omitted.

The scheduling logic and tests are under `src/main/java` and `src/test/java`.
The browser UI is under `src/main/resources/META-INF/resources`. This is a
prototype, not a claim of a production scheduling service.

## Architecture

```mermaid
flowchart LR
  Availability["Employee availability"] --> Solver["OptaPlanner constraints"]
  Interviews["Interview requirements"] --> Solver
  Solver --> Schedule["Schedule + browser UI"]
  Sheets["Optional operator-owned Sheets"] --> Availability
```

This public repository starts with a clean source history. The previous private
repository remains separate. Supply `GOOGLE_SPREADSHEET_ID` for Sheets-dependent
flows; original document identifiers have been removed.
