package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Runs the Lite classify.sh on inline inert samples (never executed as code). */
class LiteScriptTest {
  @TempDir Path dir;

  private String out;

  private int run(String yaml) throws IOException, InterruptedException {
    Path file = dir.resolve("system.yaml");
    Files.writeString(file, yaml, StandardCharsets.UTF_8);
    Path script = Path.of("skill/eu-ai-act-classification-dossier/scripts/classify.sh");
    Process p;
    try {
      p =
          new ProcessBuilder("sh", script.toAbsolutePath().toString(), file.toString())
              .redirectErrorStream(true)
              .start();
    } catch (IOException e) {
      assumeTrue(false, "sh not available");
      return -1;
    }
    out = new String(p.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
    return p.waitFor();
  }

  private static String sample(String role, String purpose, String extra) {
    return (role.isEmpty() ? "" : "role: " + role + "\n") + "purpose: " + purpose + "\n" + extra;
  }

  @Test
  void r01() throws Exception {
    assertEquals(0, run(sample("deployer", "internal wiki search", "")));
    assertEquals(1, run(sample("", "internal wiki search", "")));
    assertTrue(out.contains("SK051-R01"));
  }

  @Test
  void r02() throws Exception {
    assertEquals(1, run(sample("provider", "CV screening of candidates", "")));
    assertTrue(out.contains("SK051-R02"));
    assertEquals(0, run(sample("provider", "recv svc selection migration tool", "")));
  }

  @Test
  void r03() throws Exception {
    assertEquals(1, run(sample("provider", "social scoring of citizens", "")));
    assertTrue(out.contains("SK051-R03"));
    assertEquals(0, run(sample("provider", "inventory tool", "# social scoring comment\n")));
  }

  @Test
  void r06() throws Exception {
    assertEquals(1, run(sample("provider", "support chatbot", "")));
    assertTrue(out.contains("SK051-R06"));
    assertEquals(0, run(sample("provider", "support chatbot", "transparency_notice: yes\n")));
  }
}
