# Use of AI

The project is built with Claude Code. This log records the prompts that shaped it and the points where a person decided or a suggestion changed.

| Step | Prompt (shortened) | Outcome |
|---|---|---|
| Plan | "Create 2 folders, frontend and backend, nothing in common, so we can deploy them independently. React + Tailwind, Spring Boot + Maven. Let's discuss the plan and make a PRD." | AI drafted the requirements and design documents and pointed out that the brief mentions Angular for Java. |
| Framework | "Keep React" | Human decision, recorded in the trade-offs. |
| Backend steps 2 and 3 | "Yes, start" | AI wrote the scaffold, schema, salary rules and tests. |
| Deployment | "How are we going to deploy this project? Let's do that first so we can keep pushing features later." | AI compared free hosting limits, proposed Render and Neon, and tested both production images locally. |
| Accounts and screens | "Build a proper login and register flow, then a landing page, a dashboard and basic employee salary CRUD." | Asked who may register, the human decision was: anyone can, but the HR Manager grants access. AI built the API, screens and tests. |
| Reactive backend | "Make the service reactive on Netty, with a layered folder structure, SOLID, optimised queries, JWT validation and Spring Security." | Human decision. AI rewrote the backend without changing the API, and recorded in the trade-offs that this size of system does not need it. |
| Website upgrade | "Make the UI responsive for mobile, upgrade the tables and pagination, add salary update, hike and hire, a footer and a README." | AI redesigned the screens on the existing API and checked them in a browser at phone, tablet and desktop sizes. |
| Dashboard and export | "Add a keep-alive ping, a dark mode toggle and CSV export, and make the dashboard and landing page nicer with extra details." | AI added a 12-month trend, pay by level, and the export, and checked both colour modes in a browser. |
| Insights | "Start insights" | AI built the three lists promised in the requirements, and compared the figures with a separate calculation over all 10,000 people. |
| Clearer dashboard | "Export Excel, not CSV. Add a profile page and a date range. The country and department cards are hard to understand: simplify them and explain each figure on hover." | The cards now show one number, each group's share of payroll. AI moved the rest into a details table and added explanations that also open by tap and keyboard. |

## Changed along the way

- **Slow start on free hosting.** The first image took 124 seconds to start at 0.1 CPU. Adding a class-data archive brought it to 87.
- **Same-date raises.** The first design let any later entry on a date replace the earlier one. While writing the rules this looked like a way to lose a raise unnoticed, so only a correction may now do it.
- **Order of work.** AI started on the seed script; the person stopped it and asked for accounts and basic screens first.
- **Found by using the app.** Tests passed, but a browser check showed link buttons without borders and a table that stretched the page on phones. Both were fixed.
- **Found by testing the reactive version.** BlockHound caught a library reading a file on a serving thread while adding an employee. Dropping the database's connections on purpose made the next two requests fail. Both were fixed, and tests now cover them.
- **A slow query found by measuring.** The first version of the payroll trend compared every salary with every date and took 200 ms. Adding up the changes in one pass gave the same figures in 82 ms.
- **An index that was not used.** The search index only worked after database maintenance had run, because new entries were queued. The query plan showed it, and the queue was turned off.
- **A query that never finished.** The list of people far from their peers passed its tests and was fast at first, then hung for minutes under repeated use and blocked every other request. PostgreSQL had switched to a general plan that worked out the medians again for every person. The query now fixes that order, a test forces the general plan, and no query may run longer than 30 seconds.
