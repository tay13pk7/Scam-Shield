package com.scamshield.ScamShieldAIapp.controller;

import com.scamshield.ScamShieldAIapp.dto.ScamCheckRequest;
import com.scamshield.ScamShieldAIapp.dto.ScamCheckResponse;
import com.scamshield.ScamShieldAIapp.service.ScamCheckService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/check")
public class ScamCheckController {

	private final ScamCheckService scamCheckService;

	public ScamCheckController(ScamCheckService scamCheckService) {
		this.scamCheckService = scamCheckService;
	}

	@PostMapping
	public ScamCheckResponse check(@Valid @RequestBody ScamCheckRequest request) {
		return scamCheckService.check(request.message());
	}
}
