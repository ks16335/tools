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


# Domain-Driven Design (DDD) & System Design Specification
**Scope:** Strategic & Tactical Domain Model (Subdomains → Bounded Contexts → Entities & Value Objects → Aggregates → Invariants)

---

## 1. Strategic Architecture Overview

| Dimension | Context 1: Task Configuration | Context 2: Task Management |
| :--- | :--- | :--- |
| **Subdomain** | Task Configuration | Task Execution / Work Tracking |
| **Subdomain Classification** | **Supporting Subdomain** (essential master data; low-frequency changes) | **Core Subdomain** (primary operational workflow; high-frequency changes) |
| **Bounded Context** | `TaskConfiguration` | `TaskManagement` |
| **Aggregate** | `TaskType` Aggregate | `Task` Aggregate |
| **Aggregate Root (Entity)** | `TaskType` | `Task` |
| **Child Entities** | None (Single-Entity Aggregate) | None (Single-Entity Aggregate) |

---

## 2. Bounded Context 1: `TaskConfiguration`

### 2.1 Ubiquitous Language
* **Task Type (`TaskType`):** A configurable category used to classify tasks (e.g., operational `BAU` work vs. deliverable `PROJECT` work).
* **Short Name (`TaskTypeShortName`):** A human-readable, uppercase code uniquely identifying a task type for CLI/user selection.
* **Active (`ACTIVE`):** The task type is available to be assigned to newly created tasks.
* **Inactive (`INACTIVE`):** The task type is retired; existing tasks keep their reference, but new tasks cannot use it.

### 2.2 Tactical Building Blocks (`TaskType` Aggregate)
* **Entity & Aggregate Root:** `TaskType`
  * **Identity:** `TaskTypeId` (immutable across the entity's lifecycle; entity equality is determined strictly by `TaskTypeId`).
  * **Mutable State:** `TaskTypeShortName`, `TaskTypeDesc`, `TaskTypeStatus`.
* **Value Objects (Immutable, Value-Based Equality):**
  * `TaskTypeId` — Unique identifier wrapper (`UUID`).
  * `TaskTypeShortName` — Normalized uppercase code (`String`).
  * `TaskTypeDesc` — Detailed explanation of the category (`String`).
  * `TaskTypeStatus` — Closed lifecycle state (`ACTIVE`, `INACTIVE`).

### 2.3 Value Object Invariants (`TaskType`)

| Value Object | Business Invariants (Domain Rules) | System Invariants (Technical / Storage Rules) |
| :--- | :--- | :--- |
| **`TaskTypeId`** | Must uniquely identify a single task type. | Non-null `UUID`. |
| **`TaskTypeShortName`** | Must be meaningful (non-blank); normalized to uppercase so `"bau"` and `"BAU"` represent the same code. | Non-null `String`; trimmed; length between `1` and `20` characters. |
| **`TaskTypeDesc`** | Must contain meaningful descriptive text (non-blank). | Non-null `String`; trimmed; max length `500` characters. |
| **`TaskTypeStatus`** | Can only be `ACTIVE` or `INACTIVE`. | Non-null closed enum constant. |

### 2.4 Aggregate Root Invariants (`TaskType`)

| Behavior / State Transition | Business Invariants (Domain Rules) | System Invariants (Technical / Concurrency Rules) |
| :--- | :--- | :--- |
| **Define (`define`)** | • Every newly defined `TaskType` must start in `ACTIVE` status.<br>• Requires valid `TaskTypeShortName` and `TaskTypeDesc`. | • Generates a new, non-null `TaskTypeId` (`UUID v4`). |
| **Update Details (`updateDetails`)** | • Allowed **only** while status is `ACTIVE`.<br>• Forbidden when `INACTIVE`. | • `TaskTypeId` remains immutable.<br>• Optimistic locking version check prevents lost updates. |
| **Deactivate (`deactivate`)** | • Allowed **only** when current status is `ACTIVE` (`ACTIVE → INACTIVE`).<br>• Cannot deactivate an already `INACTIVE` task type. | • Optimistic locking version check prevents concurrent state conflicts. |

---

## 3. Bounded Context 2: `TaskManagement`

### 3.1 Ubiquitous Language
* **Task (`Task`):** A discrete, trackable unit of work progressing through a strict operational lifecycle.
* **Task Type Reference (`TaskTypeId`):** An immutable foreign identity pointer linking a `Task` to its classification in `TaskConfiguration` without embedding the `TaskType` entity.
* **To Do (`TODO`):** Initial state of a newly created task before work begins.
* **In Progress (`IN_PROGRESS`):** Active execution state indicating work is currently underway.
* **Completed (`COMPLETED`):** Terminal state indicating work is finished and the task is permanently read-only.

### 3.2 Tactical Building Blocks (`Task` Aggregate)
* **Entity & Aggregate Root:** `Task`
  * **Identity:** `TaskId` (immutable across the entity's lifecycle; entity equality is determined strictly by `TaskId`).
  * **Immutable References & Audit Fields:** `TaskTypeId`, `createdAt`.
  * **Mutable State:** `TaskDesc`, `TaskStatus`, `modifiedAt`.
* **Value Objects (Immutable, Value-Based Equality):**
  * `TaskId` — Unique identifier wrapper (`UUID`).
  * `TaskTypeId` — Local foreign identity reference wrapper (`UUID`), decoupled from `TaskConfiguration`'s domain package.
  * `TaskDesc` — Text detailing the work to be performed (`String`).
  * `TaskStatus` — Closed lifecycle state machine (`TODO`, `IN_PROGRESS`, `COMPLETED`).
  * `createdAt` — Creation audit timestamp (`Instant`).
  * `modifiedAt` — Last-updated audit timestamp (`Instant`).

### 3.3 Value Object Invariants (`Task`)

| Value Object | Business Invariants (Domain Rules) | System Invariants (Technical / Storage Rules) |
| :--- | :--- | :--- |
| **`TaskId`** | Must uniquely identify a single task. | Non-null `UUID`. |
| **`TaskTypeId`** | Every task must be classified under a task type. | Non-null `UUID` (defined locally in `TaskManagement` with no generation capability). |
| **`TaskDesc`** | Must contain meaningful text detailing the work (non-blank). | Non-null `String`; trimmed; max length `2000` characters. |
| **`TaskStatus`** | Can only be `TODO`, `IN_PROGRESS`, or `COMPLETED`. | Non-null closed enum constant. |
| **`createdAt`** | Represents the exact point in time the task came into existence; never changes. | Non-null UTC `Instant`. |
| **`modifiedAt`** | Represents the latest state or description mutation on the task. | Non-null UTC `Instant`; must always satisfy `modifiedAt >= createdAt`. |

### 3.4 Aggregate Root Invariants (`Task`)

| Behavior / State Transition | Business Invariants (Domain Rules) | System Invariants (Technical / Concurrency Rules) |
| :--- | :--- | :--- |
| **Create (`create`)** | • Every newly created `Task` must start in `TODO` status.<br>• Must have a valid `TaskTypeId` and `TaskDesc`. | • Generates a new, non-null `TaskId` (`UUID v4`).<br>• Sets `createdAt = now` and `modifiedAt = createdAt`. |
| **Update Description (`updateDescription`)** | • Allowed when status is `TODO` or `IN_PROGRESS`.<br>• **Forbidden** once status is `COMPLETED`. | • Updates `modifiedAt` (`>= createdAt`).<br>• `TaskId`, `TaskTypeId`, and `createdAt` remain immutable. |
| **Start (`start`)** | • Allowed **only** when current status is `TODO` (`TODO → IN_PROGRESS`).<br>• Cannot start a task that is already `IN_PROGRESS` or `COMPLETED`. | • Updates `modifiedAt` (`>= createdAt`).<br>• Optimistic locking version check prevents concurrent transitions. |
| **Complete (`complete`)** | • Allowed **only** when current status is `IN_PROGRESS` (`IN_PROGRESS → COMPLETED`).<br>• Cannot jump directly from `TODO → COMPLETED`.<br>• Terminal state: cannot reopen or transition further. | • Updates `modifiedAt` (`>= createdAt`).<br>• Optimistic locking version check prevents concurrent transitions. |

---

## 4. State Transition Diagrams

### `TaskType` Lifecycle (`TaskConfiguration`)
```text
  [define()] ──► ( ACTIVE ) ──[deactivate()]──► ( INACTIVE ) [Terminal]
                    │ ▲
                    └─┘
             [updateDetails()]
```

### `Task` Lifecycle (`TaskManagement`)
```text
  [create()] ──► ( TODO ) ──[start()]──► ( IN_PROGRESS ) ──[complete()]──► ( COMPLETED ) [Terminal]
                   │ ▲                         │ ▲
                   └─┘                         └─┘
          [updateDescription()]       [updateDescription()]
```
