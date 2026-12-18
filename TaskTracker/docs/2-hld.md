# High-Level Design (HLD): 

## 1. Purpose
- **Task Tracker CLI** is a handy tool to manage tasks - add.update, delete, list tasks and update status of a task.

## 2. In Scope
- add a task
- delete a task
- list tasks
- update task to in-progress or done
- list by status
- task management using CLI
- tasks persistence in JSON Files
- graceful error handling

## 3. Out of Scope
- Authentication, Reliability, Scalability ( not required for a tool )
- Multi User Access
- GUI

## 4. Contraints
- Java as Programmins Languauge
- Java Framework , and no external Libraries
- File Storage and JSON Format
- Each CLI Command is short lived. Each command is processed by the app, reads/saves data to the file, inform and exits.

## 5. System Architecture - Layered, Single Process Design
1. **UI Layer (CLI):** Existing Java console layer that captures commands and writes output to the console.
2. **Middle / Application & Domain Layer (JVM):** Orchestrates commands, enforces task lifecycle rules, coordinates storage, and shapes display data.
3. **Storage Layer (Folder + Java API):** This layer reads and/or writes tasks in file in JSON format.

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


## 5. Error & Edge-Case Handling
- **Missing storage folder / empty state on startup:** Treat as zero existing tasks; create directory/files on first write.
- **Invalid CLI arguments / menu choices / missing task ID:** Reject cleanly with a clear message without mutating state or corrupting existing task files.
- **Storage / JNI failures:** Surface a clear error through `UIManager` rather than failing silently.