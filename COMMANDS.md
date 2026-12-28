# Important Commands

Run the official bank number checker tests:

```powershell
.\mvnw.cmd -Dtest=OfficialBankNumberCheckerTests test
```

Run the scam-check evaluation:

```powershell
.\mvnw.cmd -Dtest=ScamCheckEvaluationTest -DrunEvals=true test
```
