# The Invoice That Almost Got Paid: Diptiranjan Guin

## The problem, in my words
A city council accounts team gets hundreds of supplier invoices a week as PDFs and scans. Clerks retype them into the payment system, and mistakes slip through. Last month one invoice was paid twice.
I built a small web tool where a clerk uploads an invoice, an AI reads it, and my own code checks the result. The clerk sees a green **"Safe to approve"** badge or an amber **"Needs human review"** badge with the exact reasons, so they know what can be approved and what needs a human look.

## Questions I asked (and the answers), and questions I'd still ask
I could not get answers from the council before building, so the questions I would ask and what I assumed instead are in [QUESTIONS.md](QUESTIONS.md).

## Assumptions I made
- One clerk role, no login, no approval limits.
- One invoice per file, one currency per invoice.
- Dates are stored as YYYY-MM-DD, whatever format is printed on the invoice.
- A duplicate means the same file, or the same vendor and invoice number. An invoice with the same vendor, date and total but a different number is flagged as "similar".
- When in doubt, flag for a human: a false alarm costs a few seconds, a missed error can mean a double payment.
- Sending invoice data to an external AI service is acceptable for this prototype only.

(Full list in [QUESTIONS.md](QUESTIONS.md).)

## What I built and how to run it

**Stack:** Java 17, Spring Boot 4.2, Spring Data JPA, MySQL 8, HTML/CSS/JavaScript, Google Gemini API.

**How it works**
1. The clerk uploads a PDF or image.
2. Spring Boot sends the file to Gemini, which returns the fields as JSON.
3. My Java code (`InvoiceService.validate`) re-checks the AI's answer. It does not trust the AI.
4. The invoice and its line items are saved in MySQL.
5. The page shows the extracted fields, a status badge and the reasons.

**Checks done in Java**
- Duplicates: same file (SHA-256 hash) or same vendor + invoice number
- Similar invoice: same vendor, invoice date and total as an existing invoice, but a different invoice number
- Missing vendor, invoice number, date, total or line items
- Invoice date in the future, due date before invoice date
- Total zero or negative
- Quantity × unit price = line amount
- Line items add up to the subtotal
- Subtotal + tax = total
- The AI's own confidence and notes (any note sends the invoice to review)

**Design choices**
- The AI only reads the document. My code does the maths and the duplicate checks, so they do not depend on what the AI says about itself.
- The AI is told to copy values exactly and never guess (use null), so mistakes in the invoice are caught and not "fixed" silently.
- After testing, I tightened the prompt: the supplier name must be printed on the document, and "high" confidence is only for sharp, clearly readable files. A prompt reduces these problems but cannot guarantee anything, so the Java checks still decide.
- Money is stored as `BigDecimal` / `DECIMAL`, not `double`, to avoid rounding errors.
- A clerk can still approve a flagged invoice, but only after a confirmation that shows the warnings.
- Speed: the Gemini thinking level is set to minimal, and large photos are shrunk before sending.
- All text from invoices is escaped before it is shown in the browser.

**Run it**
1. Install JDK 17+, MySQL 8 and IntelliJ IDEA (or any IDE).
2. Get a Gemini API key from https://aistudio.google.com/apikey
3. In `src/main/resources/`, create `application-local.properties` and put your own values in it. This file is not uploaded to GitHub:
   ```
   spring.datasource.password=your_mysql_password
   gemini.api-key=your_gemini_key
   ```
4. Make sure MySQL is running. The database and tables are created automatically when the app starts (`schema.sql` is for reference).
5. Run `InvoiceApplication` and open http://localhost:8080

**Project structure**
```
src/main/java/com/example/invoice/
  InvoiceApplication.java      starts the app
  Invoice.java, LineItem.java  database tables
  InvoiceRepository.java       database queries
  AiExtractionService.java     talks to Gemini
  InvoiceService.java          validation and business rules
  InvoiceController.java       REST API
src/main/resources/static/     index.html, style.css, app.js
```

**Known limits**
- No login, no roles, no audit trail.
- One invoice per file; multi-page or multi-invoice PDFs are not handled.
- Duplicate detection does not catch an invoice that differs in vendor spelling, date or total.
- The AI can still misread a blurry scan, and its notes and confidence can change between runs of the same file. The checks catch many errors, not all.
- Not deployed: it needs MySQL and a Gemini key, so I recorded a demo video instead.

## How I checked it works
See [VERIFICATION.md](VERIFICATION.md): 11 test invoices (clean, duplicate, similar, blurry, wrong total, not an invoice, different date format and currency), what I expected, what the tool did, what it got wrong, and how I checked. It also lists the bugs I found and fixed.

## How I used AI tools
- **Inside the app:** Gemini reads each invoice and returns the fields as JSON. I wrote the prompt and tightened it after my tests showed problems.
- **To build it:** I used Claude as a coding assistant. It helped me plan the design and wrote the first version of the code. I am a beginner in Spring Boot, so I also used it to explain and fix setup errors (Spring Boot 4 / Jackson 3 imports, the MySQL connection, Git and keeping secrets out of GitHub).
- **For testing:** Claude generated some of my sample invoices (the clean one, the resaved copy, the blurry photo, the wrong-total one, the menu and the rupee invoice). >>> The other test files (Test_2 to Test_5) came from: WRITE WHERE THEY CAME FROM. All data is fictional.
- **What I did myself:** I ran and debugged the app, did the test uploads, compared every result with the original files, wrote the verification log, and studied the code so I can explain every file, especially `InvoiceService.validate()`.

## What I'd do next with more time
- Login and roles, and an audit trail of who approved what
- Let the clerk correct a field before approving
- Match invoices to purchase orders
- Better duplicate detection (vendor spelling, amount and date together)
- Show harmless AI notes as hints, and only serious ones as warnings
- CSV export / link to the payment system
- Process uploads in the background with a queue
- Database migrations with Flyway and a unique constraint on vendor + invoice number
- Unit tests for the validation rules
- Proper secrets handling and SSL for MySQL in production
- Check data protection terms before sending council data to any AI service




## Demo: >>> THE VIDEO LINK IS HERE
https://drive.google.com/file/d/1dNxzUjvFGKWE7Z688V45PXCXyKfKv4yb/view?usp=drive_link