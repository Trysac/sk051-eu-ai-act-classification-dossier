package io.github.trysac.eu_ai_act_classification_dossier;

import java.io.File;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;

/** Read-only keyword scan of a repository for existing evidence artifacts. */
final class RepoScanner {
  /** One keyword match: category, repository-relative file, 1-based line and matched term. */
  record Hit(String category, String file, int line, String term) {}

  static final List<String> CATEGORIES =
      List.of("risk_management", "logging", "oversight", "transparency");
  static final int MAX_FILES = 2_000;
  static final int MAX_FILE_BYTES = 262_144;
  static final int MAX_DEPTH = 8;
  static final int MAX_HITS_PER_CATEGORY = 3;
  private static final Set<String> SKIPPED = Set.of(".git", "target", "node_modules");

  private RepoScanner() {}

  static List<Hit> scan(Path repo, Path exclude, Rules rules) {
    if (!Files.isDirectory(repo)) {
      throw new DossierException("usage", "repository path is not a directory");
    }
    Path skip = exclude.toAbsolutePath().normalize();
    List<Hit> hits = new ArrayList<>();
    Map<String, Integer> counts = new HashMap<>();
    for (Path path : listFiles(repo)) {
      if (path.toAbsolutePath().normalize().equals(skip)) {
        continue;
      }
      Optional<String> text = read(path);
      if (text.isEmpty()) {
        continue;
      }
      String rel = relative(repo, path);
      List<String> lines = text.get().lines().toList();
      for (int i = 0; i < lines.size(); i++) {
        String lower = lines.get(i).toLowerCase(Locale.ROOT);
        for (String category : CATEGORIES) {
          if (counts.getOrDefault(category, 0) >= MAX_HITS_PER_CATEGORY) {
            continue;
          }
          for (String term : rules.list("evidence_" + category)) {
            if (Rules.contains(lower, term)) {
              String clean = term.endsWith("*") ? term.substring(0, term.length() - 1) : term;
              hits.add(new Hit(category, rel, i + 1, clean));
              counts.merge(category, 1, Integer::sum);
              break;
            }
          }
        }
      }
    }
    return hits;
  }

  private static List<Path> listFiles(Path repo) {
    try (Stream<Path> walk = Files.walk(repo, MAX_DEPTH)) {
      return walk.filter(p -> Files.isRegularFile(p, LinkOption.NOFOLLOW_LINKS))
          .filter(p -> !isSkipped(repo.relativize(p)))
          .sorted(Comparator.comparing((Path p) -> relative(repo, p)))
          .limit(MAX_FILES)
          .toList();
    } catch (IOException | UncheckedIOException e) {
      throw new DossierException("io_error", "cannot list repository files", e);
    }
  }

  private static boolean isSkipped(Path relative) {
    for (Path segment : relative) {
      if (SKIPPED.contains(segment.toString())) {
        return true;
      }
    }
    return false;
  }

  private static String relative(Path repo, Path path) {
    return repo.relativize(path).toString().replace(File.separatorChar, '/');
  }

  private static Optional<String> read(Path path) {
    try {
      if (Files.size(path) > MAX_FILE_BYTES) {
        return Optional.empty();
      }
      byte[] bytes = Files.readAllBytes(path);
      for (byte b : bytes) {
        if (b == 0) {
          return Optional.empty();
        }
      }
      return Optional.of(new String(bytes, StandardCharsets.UTF_8));
    } catch (IOException e) {
      return Optional.empty();
    }
  }
}
