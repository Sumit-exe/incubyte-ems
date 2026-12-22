# Use of AI

The project is built with Claude Code. This log records the prompts that shaped it and the points where a person decided or a suggestion changed.

| Step | Prompt (shortened) | Outcome |
|---|---|---|
| Plan | "Create 2 folders, frontend and backend, nothing in common, so we can deploy them independently. React + Tailwind, Spring Boot + Maven. Let's discuss the plan and make a PRD." | AI drafted the requirements and design documents and pointed out that the brief mentions Angular for Java. |
| Framework | "Keep React" | Human decision, recorded in the trade-offs. |
| Backend steps 2 and 3 | "Yes, start" | AI wrote the scaffold, schema, salary rules and tests. |

## Changed along the way

- **Same-date raises.** The first design let any later entry on a date replace the earlier one. While writing the rules this looked like a way to lose a raise unnoticed, so only a correction may now do it.
