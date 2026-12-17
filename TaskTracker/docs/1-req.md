## Requirements

Tool - The ask is to build a tool.
    Not an existing sw enh. 
    Not an enterprise software module

Requirments towards HLD

Tools: 

Keep Boundaries Tight
Overhead Minimal


Input Contract

Output Contract

Core State

What is in scope? 

What is out of scope?

Separate roles, state, invariants

----
Scope:
Tasks Management & Tracking

Tasks - Add, Update, Delete
Task Status - New, In Progress, Done
Task Status Update to IN Progress or Done


Constraints:
CLI based interface
Storage - JSON Format

State:
Core Entity
Task - id, description, status, createdAt, updatedAt
    id - running number, immutable
    status - todo, in-progress, done
    description - text of size 5000 characters
    createdAt, updatedAt - timestamp

    

TaskManager

    manages tasks
    save tasks in the storage - notifies a stand alone process ( thread ) to update.
    create tasks from storage
