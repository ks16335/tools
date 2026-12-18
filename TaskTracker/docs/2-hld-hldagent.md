# Task Tracker CLI — High-Level Design (HLD)

| Field | Value |
|---|---|
| Version | 1.0 |
| Date | 2026-12-18 |
| Status | Draft |
| Reference language | Python 3.10+ (standard library only) |

---

## 1. Introduction

### 1.1 Purpose
This document describes the high-level design of **Task Tracker CLI**. It is a command-line application for tracking what a user needs to do, is doing, and has done. Tasks are stored in a local JSON file.

### 1.2 Scope
In scope:
- Add, update, and delete tasks.
- Mark a task as `in-progress` or `done`.
- List all tasks, or filter them by status.
- JSON persistence in the current working directory.
- Graceful error handling.

Out of scope:
- Multi-user access, sync, or cloud storage.
- Authentication.
- GUI or web interface.
- Due dates, priorities, tags, and sub-tasks.

### 1.3 Constraints
- Any programming language may be used.
- Inputs are positional CLI arguments.
- Storage is a JSON file in the current directory. It is created if missing.
- Only the language's native file-system module may be used.
- No external libraries or frameworks.
- Errors and edge cases must be handled gracefully.

---

## 2. Requirements Summary

### 2.1 Functional Requirements

| ID | Requirement |
|---|---|
| FR-1 | Add a task with a description. The system assigns a unique ID. |
| FR-2 | Update the description of an existing task. |
| FR-3 | Delete a task by ID. |
| FR-4 | Mark a task as `in-progress`. |
| FR-5 | Mark a task as `done`. |
| FR-6 | List all tasks. |
| FR-7 | List tasks by status: `todo`, `in-progress`, `done`. |
| FR-8 | Create the JSON store automatically if it does not exist. |

### 2.2 Non-Functional Requirements

| ID | Category | Requirement |
|---|---|---|
| NFR-1 | Usability | Clear success and error messages. A help/usage text is shown for invalid input. |
| NFR-2 | Reliability | The data file must never be left corrupted, so writes are atomic. |
| NFR-3 | Portability | Runs on Linux, macOS, and Windows with no dependencies. |
| NFR-4 | Performance | Commands complete in under 100 ms for up to about 10,000 tasks. |
| NFR-5 | Maintainability | Layered, modular code with separation of concerns. |
| NFR-6 | Testability | Business logic is independent of I/O, so it can be unit-tested. |
| NFR-7 | Exit codes | `0` on success, non-zero on failure (for scripting). |

---

## 3. System Context
