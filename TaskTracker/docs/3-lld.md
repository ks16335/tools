# Low-Level Design (Low) — Task Tracker CLI

## 1. Package and Module Layout

com.navat.apps.tools.tasktracker
├── Main.java                      # Composition root, exception mapping, exit codes
├── cli/
│   ├── CommandParser.java         # Validates raw args[] -> ParsedCommand
│   ├── ParsedCommand.java         # Sealed/record representation of validated CLI intent
│   └── ConsolePresenter.java      # Formats TaskView / lists / errors for stdout/stderr
├── application/
│   ├── TaskService.java           # Use-case orchestration & transaction-like save flow
│   └── TaskView.java              # Immutable record projected to CLI/UI layer
├── domain/
│   ├── Task.java                  # Stateful entity + static factory + lifecycle methods
│   ├── TaskStatus.java            # Enum: TODO, IN_PROGRESS, DONE + CLI/JSON token mapping
│   └── TaskRepository.java        # Persistence port/interface (domain/app boundary)
└── infrastructure/
    └── JsonFileTaskRepository.java# JDK file/JSON implementation + atomic write

