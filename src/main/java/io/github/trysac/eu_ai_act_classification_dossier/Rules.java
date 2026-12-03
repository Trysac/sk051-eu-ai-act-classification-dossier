package io.github.trysac.eu_ai_act_classification_dossier;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Rule data loaded from the bundled rules.yaml (data only, never executed). */
record Rules(LocalDate verified, int maxAgeDays, Map<String, List<String>> lists) {

  /** Identifier and title of one rule. */
  record Info(String id, String title) {}

  static final List<Info> INFO =
      List.of(
          new Info("SK051-R01", "Role not declared"),
          new Info("SK051-R02", "Purpose matches an Annex III area"),
          new Info("SK051-R03", "Potentially prohibited practice"),
          new Info("SK051-R04", "No documented risk management"),
          new Info("SK051-R05", "No event logging or human oversight"),
          new Info("SK051-R06", "Transparency duty without notice"),
          new Info("SK051-R07", "Regulation verification date older than the limit"));

  private static final String RESOURCE = "/data/rules.yaml";

  static Rules load() {
    try (InputStream in = Rules.class.getResourceAsStream(RESOURCE)) {
      if (in == null) {
        throw new DossierException("io_error", "bundled rules file is missing");
      }
      return fromText(new String(in.readAllBytes(), StandardCharsets.UTF_8));
    } catch (IOException e) {
      throw new DossierException("io_error", "cannot read bundled rules file", e);
    }
  }

  static Rules fromText(String text) {
    SimpleYaml.Doc doc = SimpleYaml.parse(text);
    try {
      LocalDate verified = LocalDate.parse(doc.first("rules_verified"));
      int max = Integer.parseInt(doc.first("max_age_days"));
      return new Rules(verified, max, doc.values());
    } catch (DateTimeParseException | NumberFormatException e) {
      throw new DossierException("invalid_rules", "rules file has an invalid date or limit", e);
    }
  }

  List<String> list(String key) {
    return lists.getOrDefault(key, List.of());
  }

  /** Matches a lower-case term at word boundaries; a trailing star allows any word ending. */
  static boolean contains(String text, String rawTerm) {
    boolean prefix = rawTerm.endsWith("*");
    String term = prefix ? rawTerm.substring(0, rawTerm.length() - 1) : rawTerm;
    if (term.isEmpty()) {
      return false;
    }
    for (int at = text.indexOf(term); at >= 0; at = text.indexOf(term, at + 1)) {
      int end = at + term.length();
      boolean left = at == 0 || !Character.isLetterOrDigit(text.charAt(at - 1));
      boolean right =
          prefix || end == text.length() || !Character.isLetterOrDigit(text.charAt(end));
      if (left && right) {
        return true;
      }
    }
    return false;
  }

  static List<String> matches(String text, List<String> terms) {
    List<String> found = new ArrayList<>();
    for (String term : terms) {
      if (contains(text, term)) {
        found.add(term.endsWith("*") ? term.substring(0, term.length() - 1) : term);
      }
    }
    return found;
  }
}
