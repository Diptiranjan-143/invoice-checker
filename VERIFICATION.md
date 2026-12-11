# Verification Log

Fill this in with what you actually saw. Do not write results you did not observe.
Wrong results are useful here: write them down.

**How I checked:** for each file I compared every extracted field with the original document by eye, and looked at the saved row in MySQL (`SELECT * FROM invoice;`). Screenshots are in `screenshots/`.

| # | File | What I expected | What the tool did | What it got wrong | How I checked |
|---|------|-----------------|-------------------|-------------------|---------------|
| 1 | wordpress-pdf-invoice-plugin-sample.pdf (clean PDF) | Safe to approve | Safe to approve; vendor DEMO - Sliced Invoices, #INV-3337, total USD 93.50 | (fill in, or write "nothing found") | Compared fields with the PDF |
| 2 | Same file uploaded again | Needs review: exact duplicate | | | |
| 3 | Same invoice as a screenshot (PNG/JPG) | Needs review: possible duplicate | | | |
| 4 | Blurry photo or bad scan | Needs review or wrong fields | | | |
| 5 | Invoice with the total edited to be wrong | Needs review: maths error | | | |
| 6 | Not an invoice (resume, menu) | Needs review: missing fields, low confidence | | | |
| 7 | Date as DD/MM/YYYY or a different currency | Correct date and currency | | | |

## Bugs found and fixed while testing
- (Example: "Public Key Retrieval is not allowed" from MySQL: fixed by adding allowPublicKeyRetrieval=true to the connection URL.)
- (Add your own.)

## What the checks cannot catch
- A blurry scan where the AI misreads a digit but the numbers still add up.
- The same invoice re-sent with a different invoice number.
- Wrong vendor name spelling (for example "Acme Ltd" vs "ACME Limited") defeating the duplicate check.
