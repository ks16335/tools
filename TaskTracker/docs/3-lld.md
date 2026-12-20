# Low-Level Design (LLD) — Task Tracker CLI-1

- **Package Root:** `com.navat.apps.tools.tasktracker`
- **Runtime / Constraints:** Java 17+, standard JDK APIs only, short-lived per-command CLI invocations, JSON file persistence
- **Core Domain / Aggregate Root:** Task Management (`Task` as Entity & Aggregate Root)

---

## 1. Ubiquitous Language (Naming Guardrails)
- **Task:** Stateful aggregate root identified by `id` with lifecycle status and timestamps.
- **Lifecycle Statuses:** `todo` (`TODO`), `in-progress` (`IN_PROGRESS`), `done` (`DONE`).
- **Commands / Intents:** `add`, `update`, `delete`, `mark-in-progress`, `mark-done`, `list` (optional status filter).
- **Boundaries:** Syntax validation happens in CLI parsing; invariants live in `Task` / `TaskStatus`; use-case orchestration lives in `TaskService`; file/JSON mechanics live in `infrastructure`.

---

## 2. Package & Module Layout

```text
com.navat.apps.tools.tasktracker
├── Main.java                       # Composition root, dispatch, exception-to-exit-code mapping
├── cli/
│   ├── ParsedCommand.java          # Sealed interface + immutable command records
│   ├── CommandParser.java          # Syntactic/shape validation: String[] -> ParsedCommand
│   └── ConsolePresenter.java       # Renders TaskView projections, lists, and errors to stdout/stderr
├── application/
│   ├── TaskService.java            # Use-case coordinator (load -> mutate -> saveAll)
│   ├── TaskView.java               # Immutable record projected to CLI/UI layer
│   └── TaskNotFoundException.java  # Domain/application lookup failure with ID context
├── domain/
│   ├── Task.java                   # Aggregate root entity + static factories + lifecycle methods
│   ├── TaskStatus.java             # Enum + O(1) token lookup + transition rules
│   └── TaskRepository.java         # Domain-facing persistence port (collection semantics)
└── infrastructure/
    └── JsonFileTaskRepository.java # JDK file/JSON adapter + temp-file atomic replace
```

---

## 3. CLI Layer (`cli`)

### `ParsedCommand` (Sealed Interface + Records)
Immutable representation of a **syntactically valid** user intent. Keeps raw `String[]` and CLI flags out of `TaskService`.
- `AddCommand(String description)`
- `UpdateDescriptionCommand(long id, String description)`
- `DeleteCommand(long id)`
- `MarkStatusCommand(long id, TaskStatus targetStatus)`
- `ListCommand(Optional<TaskStatus> statusFilter)`

### `CommandParser`
Pure front-end syntax/arity/type validator. **Does not** invoke `ConsolePresenter` or touch `TaskRepository`.
- `ParsedCommand parse(String[] args)`
  - Empty `args` or unknown subcommand -> `CommandParseException` (exit code `2`).
  - Enforces argument count, positive `long` IDs, non-raw-blank strings, and valid status tokens via `TaskStatus.fromCliToken(...)`.

### `ConsolePresenter`
Pure output adapter.
- `printTask(TaskView task)` / `printTasks(List<TaskView> tasks)` -> `stdout`
- `printConfirmation(String message)` -> `stdout`
- `printError(String message)` -> `stderr`

---

## 4. Application Layer (`application`)

### `TaskView` (Record)
Immutable read projection crossing from application/domain to CLI:
```java
public record TaskView(
    long id,
    String description,
    String status,
    Instant createdAt,
    Instant updatedAt
) {
    public static TaskView from(Task task) { ... }
}
```

### `TaskService`
Use-case coordinator (not a controller, not a business-rule dump).
- Constructor: `TaskService(TaskRepository repository, Clock clock)`
- Capabilities:
  - `TaskView addTask(String description)` — loads tasks, computes next ID, creates `Task` via `Task.createNew(...)`, persists via `saveAll(...)`, returns `TaskView`.
  - `TaskView updateDescription(long id, String description)` — loads, finds task (or throws `TaskNotFoundException`), calls `task.updateDescription(...)`, persists, returns `TaskView`.
  - `void deleteTask(long id)` — loads, removes matching ID (or throws `TaskNotFoundException`), persists.
  - `TaskView updateStatus(long id, TaskStatus targetStatus)` — loads, finds task, calls `task.transitionTo(...)`, persists, returns `TaskView`.
  - `List<TaskView> listTasks(Optional<TaskStatus> filter)` — loads, filters if present, returns immutable `List<TaskView>` (no disk write).

---

## 5. Domain Layer (`domain`)

### `TaskStatus` (Enum)
- Values: `TODO("todo")`, `IN_PROGRESS("in-progress")`, `DONE("done")`.
- Static unmodifiable token map built once from `values()` for `fromCliToken(String)` (avoids linear scans and `ordinal()` persistence).
- Transition policy: defines allowed lifecycle moves (e.g., idempotent same-state check; terminal `DONE` guard if enforced as a business invariant).

### `Task` (Entity & Aggregate Root)
Mutable class chosen deliberately over `record` for **identity equality (`id`)**, **distinct construction paths**, and **encapsulated lifecycle transitions** (while keeping `TaskView` and `ParsedCommand` immutable records).
- Fields: `id`, `description`, `status`, `createdAt`, `updatedAt`.
- **Static Factories:**
  - `Task.createNew(long id, String description, Instant now)` — enforces non-null/non-blank description, sets `status = TODO`, sets `createdAt = updatedAt = now`.
  - `Task.rehydrate(long id, String description, TaskStatus status, Instant createdAt, Instant updatedAt)` — reconstructs persisted state **without** running creation/transition guards.
- **Behavior Methods (no public setters):**
  - `updateDescription(String description, Instant now)`
  - `markInProgress(Instant now)`
  - `markDone(Instant now)`
  - `transitionTo(TaskStatus target, Instant now)`
- **Equality:** Identity-based (`id`) with explicit documentation not to rely on mutable `Task` instances as `Set`/`Map` keys after mutation.

### `TaskRepository` (Interface / Port)
Collection-oriented persistence contract scoped to the `Task` aggregate root:
- `List<Task> findAll()` (returns unmodifiable/defensively copied list)
- `Optional<Task> findById(long id)`
- `void saveAll(List<Task> tasks)` (defensively copies input before writing)

---

## 6. Infrastructure Layer (`infrastructure`)

### `JsonFileTaskRepository`
- Implements `TaskRepository` using standard JDK APIs (`java.nio.file`, hand-rolled JSON serializer/parser).
- **Atomic Write (Failure Atomicity):** Serializes to a sibling temporary file, flushes/closes, and moves atomically (`ATOMIC_MOVE` with `REPLACE_EXISTING` fallback where needed) so crashes never leave half-written JSON.
- **Read Safety:** Surfaces malformed JSON or I/O errors with file-path context rather than silently masking corruption.

---

## 7. Execution Flow & Composition Root (`Main`)

```text
args[]
  └─▶ Main
        ├─▶ CommandParser.parse(args) ──(syntax error)──▶ ConsolePresenter (stderr, exit 2)
        │         │
        │    ParsedCommand
        │         ▼
        ├─▶ Dispatch to TaskService ──(domain/not-found)─▶ ConsolePresenter (stderr, exit 1)
        │         │
        │    TaskView / List<TaskView>
        ▼
  ConsolePresenter (stdout, exit 0)
```

- **Wiring:** `Main` constructs `Path`, `JsonFileTaskRepository`, `Clock.systemUTC()`, `TaskService`, `CommandParser`, and `ConsolePresenter`.
- **Exit Codes:** `0` success, `1` domain/not-found/I/O error, `2` CLI usage/parse error.

---

## 8. Effective Java Alignment Checklist
- **Static factories:** `Task.createNew(...)`, `Task.rehydrate(...)`, `TaskView.from(...)`.
- **Defensive checks & copies:** `Objects.requireNonNull(...)` on boundaries; `List.copyOf(...)` across repository reads/writes.
- **Enums over constants/ordinals:** `TaskStatus` with explicit string tokens and map lookup.
- **Interfaces over concrete types:** `TaskService` depends on `TaskRepository`.
- **Failure-capture diagnostics:** Exceptions include offending ID, token, or file path.
- **No Java serialization:** JSON persistence avoids `Serializable` hazards.