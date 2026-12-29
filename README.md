# Scam Shield

Scam Shield helps identify common scam indicators in messages and payment screenshots. Its AI
results are guidance only, not proof that a message or payment is genuine.

## How it works

`POST /api/check` masks detected phone numbers, account numbers, UPI IDs, and email addresses
before asking the configured chat model to assess the message. The home page provides a simple
interface for this check.

`POST /api/check-screenshot` sends a PNG/JPG image to the configured vision model to extract
transaction details, then checks them for configured red flags. It stores only a hash of each UTR
in H2; screenshot checking is experimental.

## Setup and run

Java 25 is required. Set `NVIDIA_API_KEY` in the project-root `.env` file or as an environment
variable. `.env` is ignored by Git. The message-check model is configured in
`src/main/resources/application.properties`.

Screenshot checking is experimental and requires the optional `NVIDIA_VISION_MODEL` environment
variable. If it is unset, the app still starts and the screenshot endpoint reports that it is not
configured.

Run the app from the project root:

```powershell
.\mvnw.cmd spring-boot:run
```

Open `http://localhost:8080/`.

## Evaluation

Put evaluation inputs in `evals/cases.csv`, then run:

```powershell
.\mvnw.cmd -Dtest=ScamCheckEvaluationTest -DrunEvals=true test
```

Each run writes a timestamped CSV report under `evals/reports`.

| Evaluation set | Correct |
|---|---:|
| v1 | 8/11 |
| v2 | 9/11 |
| New set of 15 | 13/15 |

Average time on the last run was about 37 seconds. The evaluation sets differ, so these scores
are not directly comparable.

## Limitations

AI verdicts can be incorrect or vary between runs. A `NO_RED_FLAGS` screenshot result does not
confirm that a payment is genuine; always verify transactions in your bank app. Do not paste OTPs,
passwords, or sensitive personal information into the checker.
