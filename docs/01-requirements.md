# Requirements: ACME Salary Management

**Status:** draft for discussion

## Goal

ACME's HR Manager tracks pay for 10,000 employees across several countries in Excel. Replace those spreadsheets with one web application where they can keep salaries correct and answer questions about how the organization pays people.

**User:** the HR Manager, plus any HR colleagues they let in. Not employees, line managers or payroll staff.

## Questions the product must answer

1. What does this person earn, and how did they get there?
2. What do we spend on salaries, by country and by department?
3. What is typical pay for a role and level in a country?
4. Who is paid far from their peers?
5. Who has not had a salary change in a long time?

## In scope

| Feature | Done when |
|---|---|
| **Accounts** | Anyone can register, but salary data is unreachable until the HR Manager approves them. The HR Manager can remove access at any time. |
| **Employee directory** | The user can search by name, email or employee code; filter by country, department, level and status; sort; and page through all 10,000. |
| **Employee record** | The user can add and edit an employee, or mark them as having left. Nobody is hard-deleted. |
| **Salary history** | A change adds a dated entry with a reason. Past entries are never overwritten, and future-dated changes take effect on their date. |
| **Pay insights** | The user sees total payroll, headcount, and median, minimum and maximum pay by country, department or level, plus typical pay for each role and level within a country. |
| **Attention lists** | The user sees people more than 20% from their peer median, and people with no change in 18 months. Both link to the employee. |
| **CSV export** | The filtered directory downloads as a file that opens in Excel. |

## Rules

- Salary means **annual gross base pay** for a full-time employee, stored in the currency it is paid in.
- Cross-country totals convert to USD at fixed, dated rates, and the screen shows the rate date.
- Peers share a **country, job title and level**. Groups under 5 people are not judged.
- Insights count active employees only.

## Deliberately left out

| Left out | Why |
|---|---|
| Payroll runs, tax, payslips | Country-specific and regulated; a different product. |
| Bonus, equity, benefits | Base pay answers the five questions; the rest needs its own valuation rules. |
| Excel/CSV import | Real migration needs it, but mapping and error correction is a feature in itself. The seed script stands in. **First item after v1.** |
| Gender and other pay-equity analysis | Valuable, but holding protected data needs a legal basis per country and tighter access. |
| Finer roles, approval of salary changes | Everyone with access does the same HR work. Each salary change records who made it. |
| Live exchange rates | Totals would move daily with no pay change, and an outside service could break the page. |

## Success

The HR Manager can answer each of the five questions in under a minute without opening a spreadsheet.
