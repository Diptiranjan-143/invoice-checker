# The Invoice That Almost Got Paid: Diptiranjan Guin

## The problem, in my words
A city council accounts team gets hundreds of supplier invoices a week as PDFs and scans. Clerks retype them into the payment system, and mistakes slip through. Last month one invoice was paid twice.
I built a small web tool where a clerk uploads an invoice, an AI reads it, and my own code checks the result. The clerk sees a green **"Safe to approve"** badge or an amber **"Needs human review"** badge with the exact reasons.

## Questions I asked (and the answers), and questions I'd still ask
I could not get answers from the council before building, so everything is in [QUESTIONS.md](QUESTIONS.md): the questions I would ask and what I assumed instead.

## Assumptions I made
- One clerk role, no login, no approval limits.
- One invoice per file, one currency per invoice.
- Dates are shown as YYYY-MM-DD.
- A duplicate means the same file, or the same vendor and invoice number.
- Sending invoice data to an external AI service is acceptable for this prototype only.

(Full list in [QUESTIONS.md](QUESTIONS.md).)

## What I built and how to run it

**Stack:** Java 17, Spring Boot 4.2, Spring Data JPA, MySQL, HTML/CSS/JavaScript, Google Gemini API.

**How it works**
1. The clerk uploads a PDF or image.
2. Spring Boot sends the file to Gemini, which returns the fields as JSON.
3. My Java code (`InvoiceService.validate`) re-checks the AI's answer. It does not trust the AI.
4. The invoice and its line items are saved in MySQL.
5. The page shows the extracted fields, a status badge and the reasons.

**Checks done in Java**
- Duplicates: same file (SHA-256 hash) or same vendor + invoice number
- Missing vendor, invoice number, date, total or line items
- Invoice date in the future, due date before invoice date
- Total zero or negative
- Quantity × unit price = line amount
- Line items add up to the subtotal
- Subtotal + tax = total
- The AI's own confidence and notes

**Design choices**
- The AI is told to copy values exactly and never guess (use null). My code does the maths, so mistakes in the invoice are caught and not "fixed" silently.
- Money is stored as `BigDecimal` / `DECIMAL`, not `double`, to avoid rounding errors.
- A clerk can still approve a flagged invoice, but only after a confirmation that shows the warnings.

**Run it**
1. Install JDK 17+, MySQL 8 and IntelliJ IDEA (or any IDE).
2. Get a Gemini API key from https://aistudio.google.com/apikey
3. In `src/main/resources/`, copy `application-local.properties.example` to `application-local.properties` and fill in your MySQL password and Gemini key. This file is not uploaded to GitHub.
4. Make sure MySQL is running. The database and tables are created automatically (`schema.sql` is for reference).
5. Run `InvoiceApplication` and open http://localhost:8080

**Project structure**
```
src/main/java/com/example/invoice/
  InvoiceApplication.java     starts the app
  Invoice.java, LineItem.java database tables
  InvoiceRepository.java      database queries
  AiExtractionService.java    talks to Gemini
  InvoiceService.java         validation and business rules
  InvoiceController.java      REST API
src/main/resources/static/    index.html, style.css, app.js
```

**Known limits**
- No login, no roles, no audit trail.
- One invoice per file; multi-page or multi-invoice PDFs are not handled.
- Duplicate detection does not compare amounts or dates.
- The AI can still misread a blurry scan; the checks catch many, not all, such errors.
- Not deployed: it needs MySQL and a Gemini key, so I recorded a demo video instead.

## How I checked it works
See [VERIFICATION.md](VERIFICATION.md): test invoices, what I expected, what the tool did, what it got wrong, and how I checked.

## How I used AI tools
<Edit this so it is true.> The app itself uses Gemini to read invoices. I used Claude as a coding assistant to plan the design and generate the first version of the code. I then ran it myself, fixed the setup errors (Spring Boot 4 / Jackson 3 imports, the MySQL connection), tested it with real invoices, and checked the results against the files. I made sure I understand every file.

## What I'd do next with more time
- Login and roles, and an audit trail of who approved what
- Let the clerk correct a field before approving
- Match invoices to purchase orders
- Better duplicate detection (vendor + amount + date)
- CSV export / link to the payment system
- Database migrations with Flyway and a unique constraint on vendor + invoice number
- Proper secrets handling and SSL for MySQL in production
- Check data protection terms before sending council data to any AI service

## Demo: <paste your 3–5 minute video link here>
