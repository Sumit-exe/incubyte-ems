# Use of AI

The project is built with Claude Code. This log records the prompts that shaped it and the points where a person decided or a suggestion changed.

| Step | Prompt (shortened) | Outcome |
|---|---|---|
| Plan | "Create 2 folders, frontend and backend, nothing in common, so we can deploy them independently. React + Tailwind, Spring Boot + Maven. Let's discuss the plan and make a PRD." | AI drafted the requirements and design documents and pointed out that the brief mentions Angular for Java. |
| Framework | "Keep React" | Human decision, recorded in the trade-offs. |
| Backend steps 2 and 3 | "Yes, start" | AI wrote the scaffold, schema, salary rules and tests. |
| Deployment | "How are we going to deploy this project? Let's do that first so we can keep pushing features later." | AI compared free hosting limits, proposed Render and Neon, and tested both production images locally. |
| Accounts and screens | "Build a proper login and register flow, then a landing page, a dashboard and basic employee salary CRUD." | Asked who may register, the human decision was: anyone can, but the HR Manager grants access. AI built the API, screens and tests. |

## Changed along the way

- **Slow start on free hosting.** The first image took 124 seconds to start at 0.1 CPU. Adding a class-data archive brought it to 87.
- **Same-date raises.** The first design let any later entry on a date replace the earlier one. While writing the rules this looked like a way to lose a raise unnoticed, so only a correction may now do it.
- **Order of work.** AI started on the seed script; the person stopped it and asked for accounts and basic screens first.
- **Found by using the app.** Tests passed, but a browser check showed link buttons without borders and a table that stretched the page on phones. Both were fixed.
