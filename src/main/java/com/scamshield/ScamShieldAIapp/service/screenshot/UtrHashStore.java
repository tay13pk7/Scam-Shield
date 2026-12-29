package com.scamshield.ScamShieldAIapp.service.screenshot;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class UtrHashStore {

	private final JdbcTemplate jdbcTemplate;

	public UtrHashStore(JdbcTemplate jdbcTemplate) {
		this.jdbcTemplate = jdbcTemplate;
	}

	public boolean alreadySeen(String utr) {
		String hash = sha256(utr.toUpperCase(Locale.ROOT));
		try {
			jdbcTemplate.update("INSERT INTO seen_utr_hash (utr_hash) VALUES (?)", hash);
			return false;
		}
		catch (DuplicateKeyException exception) {
			return true;
		}
	}

	private String sha256(String value) {
		try {
			byte[] digest = MessageDigest.getInstance("SHA-256")
					.digest(value.getBytes(StandardCharsets.UTF_8));
			return HexFormat.of().formatHex(digest);
		}
		catch (NoSuchAlgorithmException exception) {
			throw new IllegalStateException("SHA-256 is unavailable", exception);
		}
	}
}
