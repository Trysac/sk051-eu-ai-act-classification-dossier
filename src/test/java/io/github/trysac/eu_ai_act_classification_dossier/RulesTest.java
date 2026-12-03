package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Tests of the bundled rules data and the term matcher. */
class RulesTest {
  @Test
  void loadsBundledRules() {
    Rules rules = Rules.load();
    assertEquals(LocalDate.of(2026, 12, 3), rules.verified());
    assertEquals(180, rules.maxAgeDays());
    assertTrue(rules.list("prohibited").contains("social scoring"));
    assertTrue(rules.list("unknown_key").isEmpty());
    assertEquals(7, Rules.INFO.size());
  }

  @Test
  void rejectsInvalidRulesFiles() {
    String lf = Renderer.LF;
    DossierException date =
        assertThrows(
            DossierException.class,
            () -> Rules.fromText("rules_verified: yesterday" + lf + "max_age_days: 1"));
    assertEquals("invalid_rules", date.code());
    DossierException limit =
        assertThrows(
            DossierException.class,
            () -> Rules.fromText("rules_verified: 2026-12-03" + lf + "max_age_days: many"));
    assertEquals("invalid_rules", limit.code());
  }

  @Test
  void matchesAtWordBoundaries() {
    assertTrue(Rules.contains("cvs and more", "cv*"));
    assertFalse(Rules.contains("cvs", "cv"));
    assertFalse(Rules.contains("encv", "cv*"));
    assertTrue(Rules.contains("a cv.", "cv"));
    assertTrue(Rules.contains("xcv cv", "cv"));
    assertFalse(Rules.contains("x", "*"));
    assertEquals(List.of("cv"), Rules.matches("a cv b", List.of("cv*", "zzz")));
    assertEquals(List.of("asylum"), Rules.matches("asylum", List.of("asylum")));
  }
}
