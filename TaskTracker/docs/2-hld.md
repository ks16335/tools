# High-Level Design (HLD) — Task Tracker CLI

## 1. Purpose
- **Task Tracker CLI** is a standalone command-line tool to manage tasks — add, update descriptions, delete tasks, list/filter tasks, and update task statuses.

## 2. In Scope
- Add a task
- Update the description of a task
- Delete a task
- List all tasks
- Update task status (`todo`, `in-progress`, `done`)
- List tasks filtered by status
- CLI-based interaction
- Local JSON file persistence
- Graceful error handling

## 3. Out of Scope
- Authentication, multi-user access, or concurrent multi-process locking
- Distributed reliability, SLAs, or horizontal scalability
- Graphical user interface (GUI)

## 4. Constraints
- **Language & Runtime:** Java using standard JDK APIs only (no external libraries or frameworks)
- **Persistence Format:** JSON files on disk
- **Execution Model:** Short-lived per-command invocations — each command processes the request, reads/writes disk state as needed, reports the outcome, and exits

## 5. Flow
- **Write:** User issues a command (e.g., `task-cli add "task1"`), the app processes it using the provided arguments, stores/updates the task in storage, and confirms to the user.
- **Read:** User requests tasks (all or by status) -> the app reads from storage -> displays results to the user.
- **Invalid / Missing Input:** The app rejects the request without modifying storage.

## 6. System Architecture (Layered, Single-Process)
1. **UI Layer (Command-Line Interface):** Captures commands and arguments (or interactive prompts) and displays results or errors to the user.
2. **Application & Domain Layer (JVM Process):** Processes user intents, enforces task rules and state transitions, and coordinates persistence without leaking storage details to the UI.
3. **Storage Layer (File System):** Persists and retrieves tasks as JSON files on disk, keeping file mechanics isolated from user-facing flow.

## 7. Core Domain
- **Domain:** Task Management (including task tracking via lifecycle states: `todo`, `in-progress`, `done`).
- **Business Entity:** `Task` — uniquely identified record with a description, status, and creation/update timestamps.
- **Capabilities:** Create, update description, delete, transition status, and list/filter tasks.

## 8. Operational Guardrails (NFRs)
- **Data Integrity:** Avoid leaving half-written or corrupted JSON on failed writes; surface errors rather than reporting false success.
- **CLI Ergonomics & Exit Behavior:** Emit clear console messages and non-zero exit codes on invalid arguments, missing IDs, or I/O failures.
- **Footprint & Startup:** Fast cold start, low memory footprint, no background daemons, and no network calls.
- **Storage Location:** Default to a defined local directory (e.g., current working directory or user config path), with override support if needed for testing.

## 9. Key Decisions (Summary)
| Decision | Choice | Trade-off |
| :--- | :--- | :--- |
| Persistence | JSON files on disk | Human-readable and zero-dependency; no relational queries or multi-writer locking |
| Dependencies | Standard JDK only | No supply-chain/build overhead; custom JSON handling required |
| Lifecycle | Short-lived CLI invocations | Simple mental model and clean boundaries; re-reads disk state per run |