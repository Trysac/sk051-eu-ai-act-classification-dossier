package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests of the repository keyword scan. */
class RepoScannerTest {
  private static void put(Path dir, String name, String content) throws IOException {
    Path target = dir.resolve(name);
    Files.createDirectories(target.getParent());
    Files.writeString(target, content);
  }

  @Test
  void scansSortedAndSkipsExcludedFiles(@TempDir Path dir) throws IOException {
    String lf = Renderer.LF;
    put(dir, "a.md", "nothing" + lf + "Human Review required");
    put(dir, "many.txt", ("risk register" + lf).repeat(5));
    put(dir, "sub/b.txt", "audit_log entry");
    put(dir, ".git/c.txt", "human review");
    put(dir, "target/d.txt", "human review");
    put(dir, "bin.dat", "human review" + (char) 0);
    put(dir, "big.txt", ("risk register" + lf).repeat(30_000));
    put(dir, "system.yaml", "risk register");
    List<RepoScanner.Hit> hits = RepoScanner.scan(dir, dir.resolve("system.yaml"), Rules.load());
    List<String> shown =
        hits.stream().map(h -> h.category() + ":" + h.file() + ":" + h.line()).toList();
    assertEquals(
        List.of(
            "oversight:a.md:2",
            "risk_management:many.txt:1",
            "risk_management:many.txt:2",
            "risk_management:many.txt:3",
            "logging:sub/b.txt:1"),
        shown);
    assertEquals("human review", hits.get(0).term());
    assertEquals("audit_log", hits.get(4).term());
  }

  @Test
  void rejectsNonDirectories(@TempDir Path dir) throws IOException {
    put(dir, "file.txt", "x");
    DossierException e =
        assertThrows(
            DossierException.class,
            () -> RepoScanner.scan(dir.resolve("file.txt"), dir.resolve("s.yaml"), Rules.load()));
    assertEquals("usage", e.code());
  }
}
