package com.scamshield.ScamShieldAIapp.service.screenshot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabase;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseBuilder;
import org.springframework.jdbc.datasource.embedded.EmbeddedDatabaseType;

class UtrHashStoreTests {

	private final EmbeddedDatabase database = new EmbeddedDatabaseBuilder()
			.setType(EmbeddedDatabaseType.H2)
			.addScript("schema.sql")
			.build();
	private final JdbcTemplate jdbcTemplate = new JdbcTemplate(database);
	private final UtrHashStore store = new UtrHashStore(jdbcTemplate);

	@AfterEach
	void closeDatabase() {
		database.shutdown();
	}

	@Test
	void detectsRepeatedUtrAndStoresOnlyItsHash() {
		String utr = "123456789012";

		assertFalse(store.alreadySeen(utr));
		assertTrue(store.alreadySeen(utr));
		assertEquals(1, jdbcTemplate.queryForObject("SELECT COUNT(*) FROM seen_utr_hash", Integer.class));
		assertEquals(0, jdbcTemplate.queryForObject(
				"SELECT COUNT(*) FROM seen_utr_hash WHERE utr_hash = ?", Integer.class, utr));
	}
}
