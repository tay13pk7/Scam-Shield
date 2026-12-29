# Scam Shield

**Pause before you trust.** Scam Shield checks messages for common scam signals and gives people
a reason to verify before they act. Its result is guidance, not proof that a message or payment is
genuine.

## What it does

- Check a message at `POST /api/check` or paste it into the home page.
- Optionally check a payment screenshot at `POST /api/check-screenshot`.
- Ask the AI for a risk verdict, reason, and next step. Screenshot checks return flags and always
  recommend checking the transaction in your bank app.

## How a message is checked

Scam Shield checks phone numbers against a configured list of official numbers, masks detected
phone numbers and other sensitive patterns, then asks the AI to assess the message.

```mermaid
flowchart LR
    A[Message] --> B[Official number check]
    B --> C[Mask sensitive details]
    C --> D[AI model]
    D --> E[Verdict and guidance]
```

The official-number check adds whether each detected phone number is on the configured list. It
does not prove that the message itself is from that organization.

## Tech stack

- Java 25
- Spring Boot 4.2.1 and Spring AI 2.1.1
- Maven wrapper
- NVIDIA's OpenAI-compatible API for chat checks
- H2 database for hashes of previously seen screenshot UTRs

The chat model currently set in `application.properties` is
`thinkingmachines/inkling-2-mini`.

## Setup and run

You need Java 25 and an `NVIDIA_API_KEY` to use the AI message checker. Set it as an environment
variable or in the project-root `.env` file. The `.env` file is ignored by Git; do not commit
secrets.

`NVIDIA_VISION_MODEL` is optional. The app starts without it, but screenshot checks return a
“not configured” response until it is set.

Run the app from the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/`.

## Run evaluations

The evaluation runner reads `evals/cases.csv`, sends the messages to the configured chat model,
and creates a new timestamped CSV in `evals/reports` for each run.

```powershell
.\mvnw.cmd -Dtest=ScamCheckEvaluationTest -DrunEvals=true test
```

## Evaluation history

| Set | Correct |
|---|---:|
| v1 | 8/11 |
| v2 | 9/11 |
| New set | 13/15 |
| All 26 cases | 22/26 |

The sets differ, so their scores are not directly comparable.

### Two models on the same 26 cases

One result is shown per model. Repeat runs can vary; the NVIDIA figures below are from its latest
run.

| Model | Correct | Scams caught | Scams marked SAFE | Genuine messages marked SCAM | Errors | Average time |
|---|---:|---:|---:|---:|---:|---:|
| `nvidia/nemotron-3.5-lightning-30b-a3b` | 22/26 | 11/12 | 0 | 0 | 0 | 25 s |
| `thinkingmachines/inkling-2-mini` | 18/26 | 10/12 | 0 | 0 | 1 (503) | 14 s |

## What we learned

- Setting temperature to 0 did not make repeated results identical.
- Free models can be retired, so a model that works today may not be available later.
- Adding a Java check for configured official phone numbers helped with a bank-alert case.

## Limitations

- The evaluation set is small, and the prompt was tuned after reviewing earlier failures. The
  results do not prove how well the app will work on new messages.
- Screenshot checking is experimental and has not worked reliably. It needs the optional
  `NVIDIA_VISION_MODEL`; the code checks extracted fields for issues such as an unexpected amount,
  a future date, or a repeated UTR. Only a UTR hash is stored in H2.
- Free NVIDIA model endpoints are for testing, not production use.
- AI can be wrong or uncertain. Never treat a message verdict or a screenshot with no flags as
  proof of safety or payment. Verify through official channels, and do not paste OTPs, passwords,
  or sensitive personal information.
