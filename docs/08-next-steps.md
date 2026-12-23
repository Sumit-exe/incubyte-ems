# Next steps

What the product does not do yet. Items 1 to 5 are promised in the [requirements](01-requirements.md) or needed to hand the project over.

## Finish first

| # | Missing | Why it matters | Size |
|---|---|---|---|
| 1 | Typical pay by role, level and country, with minimum and maximum | Question 3 in the requirements has no answer yet | Medium |
| 2 | Attention lists: people more than 20% from their peers, and people with no change in 18 months | Questions 4 and 5 have no answer yet. The sample data already contains cases to find | Medium |
| 3 | CSV export of the filtered directory | Promised, and how HR shares figures today | Small |
| 4 | Limit on sign-in attempts | Passwords can be guessed without limit on a public site | Small |
| 5 | Video demo | Part of the assignment | Small |

## Everyday HR work

| Missing | Why it matters | Size |
|---|---|---|
| Change or reset a password | A forgotten password currently has no way back | Medium |
| Promote in one step: new title, level and salary together | It takes two forms today | Small |
| Cancel a scheduled raise | It can be corrected to another amount, but not withdrawn | Small |
| Raise a whole team at once, with a preview | Yearly reviews are done in groups | Large |
| History of title, level and department | Only salary keeps its history, so past promotions lose their context | Medium |
| Hire someone back after a gap | Undoing a leave erases the gap | Medium |
| Import from Excel or CSV | Needed to move real data in | Large |

## Trust and control

| Missing | Why it matters | Size |
|---|---|---|
| Record of edits and access changes | Salary entries name their author; other changes do not | Medium |
| Warning when two people edit the same person | The last save wins silently | Small |
| Read-only role, and approval for large raises | Everyone with access can change everything | Medium |
| Email when access is requested or approved | The HR Manager has to look for a number in the menu | Small |

## Engineering

| Missing | Why it matters | Size |
|---|---|---|
| Browser tests of the main flows in GitHub Actions | These were checked by hand | Medium |
| API reference generated from the code | Easier for a reviewer to explore | Small |
| One command that starts everything for a reviewer | Setup takes three terminals | Small |
| Error and uptime alerts | Nobody is told when the live site fails | Small |
| Dark mode | The colours are prepared, but there is no switch | Small |
