# High-Level Design (HLD): Task Tracker CLI

## 1. Overview & Constraints
- **Application:** Command-line Task Tracker built in Java.
- **Interfaces:** CLI-only (direct CLI arguments and interactive console menu). No browser UI, HTTP/REST API, or external web/application frameworks.
- **Persistence:** One JSON file per task inside a single storage folder (e.g., `1.json`, `2.json`).

## 2. System Architecture & Layers
1. **UI Layer (CLI):** Existing Java console layer that captures input (arguments or interactive prompts) and writes output to the console.
2. **Middle / Application & Domain Layer (JVM):** Orchestrates commands, enforces task lifecycle rules, coordinates storage, and shapes display data.
3. **Storage Layer (Folder + JNI File Access):** Existing Java JNI-backed file layer reading and writing per-task JSON files in a single directory.

## 3. Domain Boundaries & Components

### Core Domain
- **`Task` (Core Entity):** Holds task attributes and lifecycle states (`todo`, `in-progress`, `done`). Accessed and mutated exclusively by `TaskManager`.
- **`TaskManager`:** Holds the in-memory task collection, executes business/state operations (`add`, `update`, `delete`, `mark-in-progress`, `mark-done`, `list`/filtering), coordinates persistence through `StorageManager`, and prepares display data objects for `UIManager`. Never exposes `Task` instances to `UIManager` or `StorageManager`.

### Supporting Domain
- **`UIManager`:** Bridges console input and console output. Routes commands to `TaskManager` and renders display data objects received back. Never accesses `Task` directly and never calls `StorageManager`.
- **`StorageManager` (`FileReader`, `FileWriter`):** Wraps per-task JSON file operations over the JNI layer (read, write/save, delete). Works with raw JSON/field payloads rather than `Task` entities directly.

### Cross-Cutting Domain
- Shared validation rules, ID assignment and timestamp handling, typed domain/storage errors, and common utilities shared across boundaries without leaking JNI internals into the CLI.

## 4. Execution Modes & Flows

### Prep / Startup Phase
1. Java entry invokes `UIManager`.
2. `UIManager` requests task initialization from `TaskManager`.
3. `TaskManager` loads existing task records via `StorageManager` and populates its in-memory state.

### Direct CLI Mode (Argument-Driven)
Supports single-shot execution via command-line arguments:
- `task-cli add "<description>"`
- `task-cli update <id> "<description>"`
- `task-cli delete <id>`
- `task-cli mark-in-progress <id>`
- `task-cli mark-done <id>`
- `task-cli list [done|todo|in-progress]`

### Interactive Menu Mode
1. **Main Menu:** `1. Add Task`, `2. List Tasks`, `3. Exit App`.
2. **Add Task Flow:** Collect input in `UIManager` -> delegate to `TaskManager` -> update memory & persist via `StorageManager` -> display result -> return to Main Menu.
3. **List Task Menu:** Filter by `All`, `Done`, `Not Done` / `Todo`, or `In Progress` via `TaskManager` display data, and allow selecting a task to enter the **Task Menu**.
4. **Task Menu:** `Update`, `Delete`, or `Go Back to Main Menu` (with status transitions `in-progress` / `done` handled cleanly and persisted via `StorageManager`).

## 5. Error & Edge-Case Handling
- **Missing storage folder / empty state on startup:** Treat as zero existing tasks; create directory/files on first write.
- **Invalid CLI arguments / menu choices / missing task ID:** Reject cleanly with a clear message without mutating state or corrupting existing task files.
- **Storage / JNI failures:** Surface a clear error through `UIManager` rather than failing silently.