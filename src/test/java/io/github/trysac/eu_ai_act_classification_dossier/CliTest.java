package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** End-to-end tests of the command line against fixtures. */
class CliTest {
  private static final Clock CLOCK =
      Clock.fixed(Instant.parse("2026-12-10T00:00:00Z"), ZoneOffset.UTC);
  private static final String FIX = "src/test/resources/fixtures/";

  private record Result(int code, String out, String err) {}

  private static Result run(String... args) {
    ByteArrayOutputStream out = new ByteArrayOutputStream();
    ByteArrayOutputStream err = new ByteArrayOutputStream();
    int code;
    try (PrintStream o = new PrintStream(out, true, StandardCharsets.UTF_8);
        PrintStream e = new PrintStream(err, true, StandardCharsets.UTF_8)) {
      code = Cli.run(List.of(args), o, e, CLOCK);
    }
    return new Result(
        code, out.toString(StandardCharsets.UTF_8), err.toString(StandardCharsets.UTF_8));
  }

  private static boolean hasField(String json, String key, String value) {
    char q = 34;
    return json.contains(q + key + q + ":" + q + value + q);
  }

  private static Path write(Path dir, String name, String... lines) throws IOException {
    return Files.writeString(dir.resolve(name), String.join(Renderer.LF, lines));
  }

  @Test
  void chatbotIsLimitedRiskWithTransparencyGap() {
    Result r = run("classify", FIX + "chatbot.yaml", "--format", "json");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "classification", "limited-risk"));
    assertTrue(hasField(r.out(), "rule", "SK051-R06"));
    assertFalse(r.out().contains("SK051-R02"));
    assertFalse(r.out().contains("SK051-R01"));
    assertFalse(r.out().contains("SK051-R03"));
  }

  @Test
  void chatbotWithNoticeHasNoFindings() {
    Result r = run("classify", FIX + "chatbot-noticed.yaml");
    assertEquals(0, r.code());
    char q = 34;
    assertTrue(r.out().contains(q + "gaps" + q + ":[]"));
    assertFalse(r.out().contains("SK051-R06"));
    assertFalse(r.out().contains("SK051-R07"));
  }

  @Test
  void minimalSystemHasNoFindings() {
    Result r = run("classify", FIX + "minimal.yaml", "--format", "md");
    assertEquals(0, r.code());
    assertTrue(r.out().contains("- Classification: minimal-risk"));
  }

  @Test
  void cvScreeningIsHighRisk() {
    Result r = run("classify", FIX + "cv-screening.yaml", "--format", "json");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "classification", "high-risk"));
    assertTrue(r.out().contains("[\"employment\"]"));
    assertTrue(hasField(r.out(), "rule", "SK051-R02"));
    assertTrue(hasField(r.out(), "rule", "SK051-R04"));
    assertTrue(hasField(r.out(), "rule", "SK051-R05"));
  }

  @Test
  void missingRoleRaisesR01() {
    Result r = run("classify", FIX + "no-role.yaml");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "rule", "SK051-R01"));
    assertTrue(hasField(r.out(), "role", "undeclared"));
  }

  @Test
  void unrecognisedRoleRaisesR01(@TempDir Path dir) throws IOException {
    Path file = write(dir, "s.yaml", "purpose: Spell checker", "role: wizard");
    Result r = run("classify", file.toString());
    assertEquals(1, r.code());
    assertTrue(r.out().contains("Role value is not recognised: wizard"));
  }

  @Test
  void roleIsCaseInsensitive(@TempDir Path dir) throws IOException {
    Path file = write(dir, "s.yaml", "purpose: Spell checker", "role: Provider");
    Result r = run("classify", file.toString());
    assertEquals(0, r.code());
    assertTrue(hasField(r.out(), "role", "provider"));
  }

  @Test
  void prohibitedPracticeRaisesR03() {
    Result r = run("classify", FIX + "prohibited.yaml");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "classification", "prohibited"));
    assertTrue(hasField(r.out(), "rule", "SK051-R03"));
  }

  @Test
  void evidenceFindsRepoArtifacts() {
    Result r = run("evidence", FIX + "cv-screening.yaml", "--repo", FIX + "repo-evidenced");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "rule", "SK051-R02"));
    assertFalse(r.out().contains("SK051-R04"));
    assertFalse(r.out().contains("SK051-R05"));
    assertTrue(hasField(r.out(), "file", "NOTES.md"));
    assertTrue(hasField(r.out(), "status", "evidenced"));
  }

  @Test
  void evidenceMarkdownListsEvidence() {
    Result r =
        run(
            "evidence",
            FIX + "cv-screening.yaml",
            "--repo",
            FIX + "repo-evidenced",
            "--format",
            "md");
    assertTrue(r.out().contains("## Evidence"));
    assertTrue(r.out().contains("NOTES.md:4 audit_log"));
  }

  @Test
  void evidenceReportsGapsForEmptyRepo() {
    Result r = run("evidence", FIX + "cv-screening.yaml", "--repo", FIX + "repo-empty");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "rule", "SK051-R04"));
    assertTrue(hasField(r.out(), "rule", "SK051-R05"));
    assertTrue(r.out().contains("OBL-LOGGING"));
  }

  @Test
  void declaredFactsCountAsEvidence() {
    Result r = run("classify", FIX + "cv-declared.yaml");
    assertEquals(1, r.code());
    assertTrue(hasField(r.out(), "source", "declared"));
    assertFalse(r.out().contains("SK051-R04"));
    assertFalse(r.out().contains("SK051-R05"));
  }

  @Test
  void partialEvidenceReportsOnlyMissingPart(@TempDir Path dir) throws IOException {
    Path file =
        write(
            dir,
            "s.yaml",
            "purpose: Screen CVs",
            "role: provider",
            "logging: yes",
            "risk_management: yes");
    Result r = run("classify", file.toString());
    assertTrue(hasField(r.out(), "rule", "SK051-R05"));
    assertTrue(r.out().contains("human oversight"));
    assertFalse(r.out().contains("event logging"));
    assertFalse(r.out().contains("SK051-R04"));
  }

  @Test
  void staleRulesRaiseR07() {
    String file = FIX + "chatbot-noticed.yaml";
    Result stale = run("classify", file, "--today", "2027-06-02");
    assertEquals(1, stale.code());
    assertTrue(hasField(stale.out(), "rule", "SK051-R07"));
    Result fresh = run("classify", file, "--today", "2027-06-01");
    assertEquals(0, fresh.code());
  }

  @Test
  void invalidYamlIsAnInputError() {
    Result r = run("classify", FIX + "invalid.yaml");
    assertEquals(2, r.code());
    assertTrue(r.err().contains("invalid_yaml"));
    assertEquals("", r.out());
  }

  @Test
  void missingPurposeIsInvalid(@TempDir Path dir) throws IOException {
    Path file = write(dir, "s.yaml", "role: provider");
    Result r = run("classify", file.toString());
    assertEquals(2, r.code());
    assertTrue(r.err().contains("invalid_input"));
  }

  @Test
  void oversizedInputIsRejected(@TempDir Path dir) throws IOException {
    Path file = write(dir, "s.yaml", "purpose: " + "x".repeat(300_000));
    Result r = run("classify", file.toString());
    assertEquals(2, r.code());
    assertTrue(r.err().contains("input_too_large"));
  }

  @Test
  void missingFileAndDirectoryAreIoErrors(@TempDir Path dir) {
    assertTrue(run("classify", dir.resolve("none.yaml").toString()).err().contains("io_error"));
    Result r = run("classify", dir.toString());
    assertEquals(2, r.code());
    assertTrue(r.err().contains("io_error"));
  }

  @Test
  void markdownOutputCarriesNoticeAndDate() {
    Result r = run("classify", FIX + "chatbot.yaml", "--format", "md");
    assertTrue(r.out().contains("Not legal advice."));
    assertTrue(r.out().contains("rules_verified): 2026-12-03"));
    assertTrue(r.out().contains("- G1 [SK051-R06]"));
  }

  @Test
  void jsonOutputCarriesNoticeAndDate() {
    Result r = run("classify", FIX + "chatbot.yaml", "--format", "json");
    assertTrue(r.out().contains("Not legal advice."));
    assertTrue(hasField(r.out(), "rules_verified", "2026-12-03"));
  }

  @Test
  void outputIsByteIdenticalAcrossRuns() {
    for (String format : List.of("json", "md")) {
      Result first =
          run(
              "evidence",
              FIX + "cv-screening.yaml",
              "--repo",
              FIX + "repo-evidenced",
              "--format",
              format);
      Result second =
          run(
              "evidence",
              FIX + "cv-screening.yaml",
              "--repo",
              FIX + "repo-evidenced",
              "--format",
              format);
      assertEquals(first.out(), second.out());
      assertEquals(first.code(), second.code());
    }
  }

  @Test
  void rulesCommandListsEveryRule() {
    Result json = run("rules");
    Result md = run("rules", "--format", "md");
    assertEquals(0, json.code());
    assertEquals(0, md.code());
    for (int i = 1; i <= 7; i++) {
      assertTrue(json.out().contains("SK051-R0" + i));
      assertTrue(md.out().contains("SK051-R0" + i));
    }
    assertTrue(md.out().contains("Not legal advice."));
  }

  @Test
  void usageErrorsExitWithTwo() {
    String f = FIX + "chatbot.yaml";
    List<List<String>> cases =
        List.of(
            List.of(),
            List.of("bogus"),
            List.of("classify"),
            List.of("classify", f, "other"),
            List.of("classify", f, "--format", "xml"),
            List.of("classify", f, "--format"),
            List.of("classify", f, "--today", "tomorrow"),
            List.of("classify", f, "--repo", "."),
            List.of("classify", f, "--nope"),
            List.of("rules", "extra"));
    for (List<String> args : cases) {
      Result r = run(args.toArray(new String[0]));
      assertEquals(2, r.code(), args.toString());
      assertTrue(r.err().contains("usage:"), args.toString());
    }
  }

  @Test
  void evidenceRepoMustBeADirectory() {
    Result r = run("evidence", FIX + "chatbot.yaml", "--repo", FIX + "chatbot.yaml");
    assertEquals(2, r.code());
    assertTrue(r.err().contains("error [usage]"));
  }

  @Test
  void helpExitsWithZero() {
    Result r = run("--help");
    assertEquals(0, r.code());
    assertTrue(r.out().contains("Not legal advice."));
  }
}
