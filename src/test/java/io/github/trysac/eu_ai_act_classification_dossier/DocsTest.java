package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Checks the published documents against the acceptance literals. */
class DocsTest {
  private static String read(String name) throws IOException {
    return Files.readString(Path.of(name), StandardCharsets.UTF_8);
  }

  @Test
  void readmeHasRequiredSections() throws IOException {
    String readme = read("README.md");
    for (String heading : List.of("## Install", "## Usage", "## Exit codes")) {
      assertTrue(readme.contains(heading), heading);
    }
    assertTrue(readme.lines().count() <= 70);
    assertTrue(readme.contains("Not legal advice."));
  }

  @Test
  void privatePackIsNotReferencedByPublicDocs() throws IOException {
    String readme = read("README.md");
    for (String literal :
        List.of("pro/eu-ai-act-classification-dossier/", "templates/report.md", "pro/listing.md")) {
      assertTrue(!readme.contains(literal), literal);
    }
  }

  @Test
  void cliFormatsAreDocumented() throws IOException {
    String usage = read("docs/usage.md");
    assertTrue(usage.contains("--format json"));
    assertTrue(usage.contains("--format md"));
    assertTrue(Files.exists(Path.of("docs/rules.md")));
    assertTrue(Files.exists(Path.of("docs/usage.md")));
  }

  @Test
  void liteSkillCarriesDescriptionAndNotice() throws IOException {
    String skill = read("skill/eu-ai-act-classification-dossier/SKILL.md");
    assertTrue(skill.contains("name: eu-ai-act-classification-dossier"));
    assertTrue(skill.contains("Use when"));
    assertTrue(skill.contains("Not legal advice."));
    assertTrue(skill.contains("2026-12-03"));
    assertTrue(read("README.md").contains("2026-12-03"));
    String expected =
        "description: \"Classify an AI system under the EU AI Act (role, Annex III area,"
            + " transparency duties) and build an evidence dossier of obligations and gaps."
            + " Not legal advice; rules file carries its verification date. Use when asking"
            + " whether an AI system is high-risk under the EU AI Act or preparing its evidence"
            + " dossier.\"";
    assertTrue(skill.lines().anyMatch(expected::equals));
  }
}
