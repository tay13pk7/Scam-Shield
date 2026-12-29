package com.scamshield.ScamShieldAIapp.evaluation;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import com.openai.errors.OpenAIServiceException;
import com.scamshield.ScamShieldAIapp.dto.message.ScamCheckResponse;
import com.scamshield.ScamShieldAIapp.dto.message.ScamVerdict;
import com.scamshield.ScamShieldAIapp.service.message.ScamCheckService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.Resource;

@SpringBootTest
@EnabledIfSystemProperty(named = "runEvals", matches = "true")
class ScamCheckEvaluationTest {

	private static final Path CASES_FILE = Path.of("evals", "cases.csv");
	private static final Path REPORT_DIRECTORY = Path.of("evals", "reports");
	private static final DateTimeFormatter REPORT_TIMESTAMP =
			DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS");
	private static final long REQUEST_DELAY_MS = 500;
	private static final int MAX_ATTEMPTS = 3;

	private final ScamCheckService scamCheckService;
	private final String model;
	private final String prompt;

	@Autowired
	ScamCheckEvaluationTest(ScamCheckService scamCheckService,
			@Value("${spring.ai.openai.chat.model}") String model,
			@Value("classpath:prompts/scam-check-prompt.txt") Resource promptResource) throws IOException {
		this.scamCheckService = scamCheckService;
		this.model = model;
		this.prompt = promptResource.getContentAsString(StandardCharsets.UTF_8);
	}

	@Test
	void evaluateCases() throws IOException, InterruptedException {
		List<EvalCase> cases = readCases();
		Map<CacheKey, ScamCheckResponse> cache = new HashMap<>();
		List<String> failedCases = new ArrayList<>();
		List<EvalResult> results = new ArrayList<>();
		int correct = 0;
		int scamsCaught = 0;
		int genuineMarkedScam = 0;
		int notSureCount = 0;
		int errors = 0;
		long totalTimeNanos = 0;

		for (int index = 0; index < cases.size(); index++) {
			EvalCase evalCase = cases.get(index);
			CacheKey key = new CacheKey(model, prompt, evalCase.message());
			ScamCheckResponse result = cache.get(key);
			String error = "";
			long startTime = System.nanoTime();
			long elapsedNanos = 0;
			if (result == null) {
				try {
					result = checkWithRetry(evalCase.message());
					cache.put(key, result);
				}
				catch (RuntimeException exception) {
					error = exception.getMessage() == null
							? exception.getClass().getSimpleName() : exception.getMessage();
					errors++;
				}
				elapsedNanos = System.nanoTime() - startTime;
				totalTimeNanos += elapsedNanos;
			}

			ScamVerdict actual = result == null ? null : result.verdict();
			boolean passed = actual != null && evalCase.expectedVerdict() == actual;
			if (!error.isEmpty()) {
				failedCases.add(failure(index + 1, evalCase, "ERROR: " + error));
			}
			else if (actual != null && !passed) {
				failedCases.add(failure(index + 1, evalCase, actual.name()));
			}
			if (passed) {
				correct++;
			}
			if (actual == ScamVerdict.NOT_SURE) {
				notSureCount++;
			}
			if (evalCase.expectedVerdict() == ScamVerdict.SCAM && actual == ScamVerdict.SCAM) {
				scamsCaught++;
			}
			if (evalCase.expectedVerdict() == ScamVerdict.SAFE && actual == ScamVerdict.SCAM) {
				genuineMarkedScam++;
			}
			results.add(new EvalResult(evalCase, actual, passed,
					(double) elapsedNanos / 1_000_000_000, error));

			if (index < cases.size() - 1 && !cache.containsKey(
					new CacheKey(model, prompt, cases.get(index + 1).message()))) {
				Thread.sleep(REQUEST_DELAY_MS);
			}
		}

		double averageTimeMs = cases.isEmpty() ? 0
				: (double) totalTimeNanos / cases.size() / 1_000_000;
		Files.createDirectories(REPORT_DIRECTORY);
		Path reportPath = uniqueReportPath().toAbsolutePath().normalize();
		Files.write(reportPath, formatCsv(results).getBytes(StandardCharsets.UTF_8));
		String report = formatReport(cases.size(), correct, scamsCaught, genuineMarkedScam,
				notSureCount, errors, averageTimeMs, failedCases, reportPath);
		System.out.print(report);
	}

	private Path uniqueReportPath() {
		String timestamp = LocalDateTime.now().format(REPORT_TIMESTAMP);
		Path reportPath = REPORT_DIRECTORY.resolve("report-" + timestamp + ".csv");
		int suffix = 2;
		while (Files.exists(reportPath)) {
			reportPath = REPORT_DIRECTORY.resolve("report-" + timestamp + "-" + suffix++ + ".csv");
		}
		return reportPath;
	}

	private ScamCheckResponse checkWithRetry(String message) throws InterruptedException {
		for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
			if (attempt > 1) {
				Thread.sleep(REQUEST_DELAY_MS);
			}
			try {
				return scamCheckService.check(message);
			}
			catch (RuntimeException exception) {
				if (attempt == MAX_ATTEMPTS || !isRetryable(exception)) {
					throw exception;
				}
			}
		}
		throw new IllegalStateException("Evaluation request did not complete");
	}

	private boolean isRetryable(Throwable exception) {
		for (Throwable cause = exception; cause != null; cause = cause.getCause()) {
			if (cause instanceof OpenAIServiceException serviceException
					&& serviceException.statusCode() == 429) {
				return true;
			}
			if (cause instanceof SocketTimeoutException || cause instanceof HttpTimeoutException) {
				return true;
			}
		}
		return false;
	}

	private List<EvalCase> readCases() throws IOException {
		if (!Files.isRegularFile(CASES_FILE)) {
			throw new IOException("Evaluation cases file not found: " + CASES_FILE.toAbsolutePath());
		}
		try (BufferedReader reader = Files.newBufferedReader(CASES_FILE, StandardCharsets.UTF_8)) {
			String header = reader.readLine();
			if (header == null) {
				throw new IOException("Evaluation cases file is empty");
			}
			List<String> columns = parseCsvRow(header.replace("\uFEFF", ""));
			int messageColumn = columns.indexOf("message");
			int verdictColumn = columns.indexOf("expected_verdict");
			if (messageColumn < 0 || verdictColumn < 0) {
				throw new IOException("CSV header must contain message,expected_verdict");
			}

			List<EvalCase> cases = new ArrayList<>();
			String row;
			while ((row = reader.readLine()) != null) {
				if (row.isBlank()) {
					continue;
				}
				List<String> fields = parseCsvRow(row);
				if (fields.size() <= Math.max(messageColumn, verdictColumn)) {
					throw new IOException("Invalid CSV row: " + row);
				}
				String message = fields.get(messageColumn).trim();
				if (message.isEmpty()) {
					throw new IOException("CSV message must not be blank");
				}
				try {
					ScamVerdict verdict = ScamVerdict.valueOf(fields.get(verdictColumn).trim().toUpperCase());
					cases.add(new EvalCase(message, verdict));
				}
				catch (IllegalArgumentException exception) {
					throw new IOException("Invalid expected_verdict in CSV row: " + row, exception);
				}
			}
			return cases;
		}
	}

	private List<String> parseCsvRow(String row) throws IOException {
		List<String> fields = new ArrayList<>();
		StringBuilder field = new StringBuilder();
		boolean quoted = false;
		for (int index = 0; index < row.length(); index++) {
			char character = row.charAt(index);
			if (character == '"') {
				if (quoted && index + 1 < row.length() && row.charAt(index + 1) == '"') {
					field.append('"');
					index++;
				}
				else {
					quoted = !quoted;
				}
			}
			else if (character == ',' && !quoted) {
				fields.add(field.toString().trim());
				field.setLength(0);
			}
			else {
				field.append(character);
			}
		}
		if (quoted) {
			throw new IOException("Unclosed quoted field in CSV row: " + row);
		}
		fields.add(field.toString().trim());
		return fields;
	}

	private String failure(int caseNumber, EvalCase evalCase, String actual) {
		return "Case " + caseNumber + ": expected=" + evalCase.expectedVerdict()
				+ ", actual=" + actual + ", message=" + evalCase.message();
	}

	private String formatReport(int total, int correct, int scamsCaught, int genuineMarkedScam,
			int notSureCount, int errors, double averageTimeMs, List<String> failedCases, Path reportPath) {
		StringBuilder report = new StringBuilder();
		report.append("Total cases: ").append(total).append('\n')
				.append("Total correct: ").append(correct).append('\n')
				.append("Scams caught: ").append(scamsCaught).append('\n')
				.append("Genuine messages wrongly marked SCAM: ").append(genuineMarkedScam).append('\n')
				.append("NOT_SURE count: ").append(notSureCount).append('\n')
				.append("Errors: ").append(errors).append('\n')
				.append("Average time: ").append(String.format("%.2f", averageTimeMs)).append(" ms\n")
				.append("Failed cases:\n");
		if (failedCases.isEmpty()) {
			report.append("None\n");
		}
		else {
			failedCases.forEach(failure -> report.append("- ").append(failure).append('\n'));
		}
		report.append("Report saved to ").append(reportPath).append('\n');
		return report.toString();
	}

	private String formatCsv(List<EvalResult> results) {
		StringBuilder csv = new StringBuilder("\uFEFFmessage,expected,actual,pass,time_seconds,error\n");
		for (EvalResult result : results) {
			csv.append(csvField(result.evalCase().message())).append(',')
					.append(csvField(result.evalCase().expectedVerdict().name())).append(',')
					.append(csvField(result.actual() == null ? "" : result.actual().name())).append(',')
					.append(result.passed()).append(',')
					.append(String.format(Locale.ROOT, "%.3f", result.timeSeconds())).append(',')
					.append(csvField(result.error())).append('\n');
		}
		return csv.toString();
	}

	private String csvField(String value) {
		return "\"" + value.replace("\"", "\"\"") + "\"";
	}

	private record EvalCase(String message, ScamVerdict expectedVerdict) {
	}

	private record CacheKey(String model, String prompt, String message) {
	}

	private record EvalResult(EvalCase evalCase, ScamVerdict actual, boolean passed,
			double timeSeconds, String error) {
	}
}
