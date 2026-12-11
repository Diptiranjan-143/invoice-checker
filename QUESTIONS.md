# Questions & Assumptions

I could not ask the council before building, so these are the questions I would ask and what I assumed instead.

| # | Question I would ask | What I assumed |
|---|---|---|
| 1 | What exactly counts as a duplicate? (same number, same vendor, same amount, same date?) | Same file, or same vendor + invoice number |
| 2 | Which currencies and date formats appear on invoices? | One currency per invoice; dates read by the AI and stored as YYYY-MM-DD |
| 3 | Is there an approval limit or role (for example, over ₹50,000 needs a manager)? | One clerk role, no limits |
| 4 | How many invoices per week, and how fast must each be processed? | Hundreds a week; about 20 seconds per invoice is acceptable |
| 5 | Can one PDF contain several invoices, or an invoice span several pages? | One invoice per file |
| 6 | Is it allowed to send invoice data to an external AI service (privacy, data residency, contract)? | Yes for this demo only; a real system needs approval and a data processing agreement |
| 7 | Must it connect to the payment system, or is a CSV export enough? | Neither is needed for this prototype |
| 8 | Do invoices have to be matched to purchase orders? | Out of scope |
| 9 | Who can log in, and is an audit trail required? | No login for the demo; I would add one next |
| 10 | How accurate must the reading be, and what is the cost of a wrong approval vs a wrong flag? | When in doubt, flag for human review (a false alarm is cheaper than a double payment) |
| 11 | How long must invoices and their files be kept? | Only the extracted data is stored, not the original file |
