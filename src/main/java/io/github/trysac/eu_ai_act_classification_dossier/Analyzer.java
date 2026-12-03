package io.github.trysac.eu_ai_act_classification_dossier;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Classifies a system description and links every obligation to evidence or a gap. */
final class Analyzer {
  static final List<String> ROLES =
      List.of("provider", "deployer", "importer", "distributor", "authorised-representative");
  static final List<String> AREAS =
      List.of(
          "biometrics",
          "critical_infrastructure",
          "education",
          "employment",
          "essential_services",
          "law_enforcement",
          "migration",
          "justice_democracy");

  private Analyzer() {}

  static Report analyze(
      SimpleYaml.Doc doc, Rules rules, LocalDate today, List<RepoScanner.Hit> hits, String file) {
    String text = describe(doc);
    String role = doc.first("role").strip().toLowerCase(Locale.ROOT);
    List<String> prohibited = Rules.matches(text, rules.list("prohibited"));
    List<String> areas = new ArrayList<>();
    for (String area : AREAS) {
      if (!Rules.matches(text, rules.list("annex3_" + area)).isEmpty()) {
        areas.add(area);
      }
    }
    boolean transparency = !Rules.matches(text, rules.list("transparency")).isEmpty();
    String classification = classification(!prohibited.isEmpty(), !areas.isEmpty(), transparency);
    boolean high = classification.equals("high-risk");
    boolean notice = transparency && !classification.equals("prohibited");

    List<Report.Evidence> evidence = new ArrayList<>();
    List<String> riskEv = List.of();
    List<String> logEv = List.of();
    List<String> overEv = List.of();
    List<String> noticeEv = List.of();
    if (high) {
      riskEv = collect(evidence, "OBL-RISK", doc, "risk_management", "risk_management", hits, file);
      logEv = collect(evidence, "OBL-LOGGING", doc, "logging", "logging", hits, file);
      overEv = collect(evidence, "OBL-OVERSIGHT", doc, "human_oversight", "oversight", hits, file);
    }
    if (notice) {
      String id = "OBL-TRANSPARENCY";
      noticeEv = collect(evidence, id, doc, "transparency_notice", "transparency", hits, file);
    }

    List<Report.Gap> gaps = new ArrayList<>();
    if (!ROLES.contains(role)) {
      String why =
          role.isEmpty()
              ? "Role is not declared; state provider, deployer, importer or distributor."
              : "Role value is not recognised: " + DossierException.clip(role) + ".";
      addGap(gaps, "SK051-R01", "", why);
    }
    if (!areas.isEmpty()) {
      String why = "Purpose matches Annex III area(s): " + String.join(", ", areas) + ".";
      addGap(
          gaps, "SK051-R02", "", why + " High-risk duties apply unless Art. 6(3) is documented.");
    }
    if (!prohibited.isEmpty()) {
      String why = "Potentially prohibited practice (Art. 5): " + String.join(", ", prohibited);
      addGap(gaps, "SK051-R03", "", why + ". Stop and review with counsel.");
    }
    if (high && riskEv.isEmpty()) {
      String why = "No documented risk management evidence (Art. 9) declared or found.";
      addGap(gaps, "SK051-R04", "OBL-RISK", why);
    }
    List<String> missing = new ArrayList<>();
    List<String> missingIds = new ArrayList<>();
    if (high && logEv.isEmpty()) {
      missing.add("event logging");
      missingIds.add("OBL-LOGGING");
    }
    if (high && overEv.isEmpty()) {
      missing.add("human oversight");
      missingIds.add("OBL-OVERSIGHT");
    }
    if (!missing.isEmpty()) {
      String why = "Missing evidence for: " + String.join(", ", missing) + " (Arts. 12 and 14).";
      addGap(gaps, "SK051-R05", String.join(",", missingIds), why);
    }
    if (notice && noticeEv.isEmpty()) {
      String why = "Transparency duty (Art. 50) applies but no notice was declared or found.";
      addGap(gaps, "SK051-R06", "OBL-TRANSPARENCY", why);
    }
    long days = ChronoUnit.DAYS.between(rules.verified(), today);
    if (days > rules.maxAgeDays()) {
      String why = "Regulation verification date " + rules.verified() + " is " + days;
      why += " days old (limit " + rules.maxAgeDays() + "); re-verify before relying on this.";
      addGap(gaps, "SK051-R07", "", why);
    }

    List<Report.Obligation> obligations = new ArrayList<>();
    if (high) {
      obligations.add(obligation("OBL-RISK", "Art. 9", "Risk management system", riskEv, gaps));
      obligations.add(obligation("OBL-LOGGING", "Art. 12", "Event logging", logEv, gaps));
      obligations.add(obligation("OBL-OVERSIGHT", "Art. 14", "Human oversight", overEv, gaps));
    }
    if (notice) {
      String title = "Transparency notice to users";
      obligations.add(obligation("OBL-TRANSPARENCY", "Art. 50", title, noticeEv, gaps));
    }
    String shownRole = role.isEmpty() ? "undeclared" : DossierException.clip(role);
    return new Report(
        classification,
        shownRole,
        List.copyOf(areas),
        transparency,
        List.copyOf(questions(doc, role, classification)),
        List.copyOf(obligations),
        List.copyOf(evidence),
        List.copyOf(gaps),
        rules.verified().toString());
  }

  private static String describe(SimpleYaml.Doc doc) {
    StringBuilder sb = new StringBuilder();
    for (String key : List.of("purpose", "users", "data", "automated_decisions")) {
      sb.append(doc.joined(key)).append(' ');
    }
    return sb.toString().toLowerCase(Locale.ROOT);
  }

  private static String classification(boolean prohibited, boolean high, boolean limited) {
    if (prohibited) {
      return "prohibited";
    }
    if (high) {
      return "high-risk";
    }
    if (limited) {
      return "limited-risk";
    }
    return "minimal-risk";
  }

  private static List<String> collect(
      List<Report.Evidence> evidence,
      String obligation,
      SimpleYaml.Doc doc,
      String key,
      String category,
      List<RepoScanner.Hit> hits,
      String file) {
    List<String> ids = new ArrayList<>();
    if (doc.truthy(key)) {
      String id = "E" + (evidence.size() + 1);
      evidence.add(new Report.Evidence(id, obligation, "declared", file, doc.line(key), key));
      ids.add(id);
    }
    for (RepoScanner.Hit hit : hits) {
      if (hit.category().equals(category)) {
        String id = "E" + (evidence.size() + 1);
        evidence.add(
            new Report.Evidence(id, obligation, "repo", hit.file(), hit.line(), hit.term()));
        ids.add(id);
      }
    }
    return ids;
  }

  private static void addGap(List<Report.Gap> gaps, String rule, String obligation, String why) {
    gaps.add(new Report.Gap("G" + (gaps.size() + 1), rule, obligation, why));
  }

  private static Report.Obligation obligation(
      String id, String article, String title, List<String> evidence, List<Report.Gap> gaps) {
    String gapId = "";
    for (Report.Gap gap : gaps) {
      if (evidence.isEmpty() && List.of(gap.obligation().split(",", -1)).contains(id)) {
        gapId = gap.id();
      }
    }
    String status = evidence.isEmpty() ? "gap" : "evidenced";
    return new Report.Obligation(id, article, title, status, List.copyOf(evidence), gapId);
  }

  private static List<String> questions(SimpleYaml.Doc doc, String role, String classification) {
    List<String> questions = new ArrayList<>();
    if (!ROLES.contains(role)) {
      questions.add("Is the organisation the provider, the deployer or another operator?");
    }
    for (String key : List.of("users", "data", "automated_decisions")) {
      if (doc.joined(key).isBlank()) {
        questions.add("Which value applies to '" + key + "'? It is not declared.");
      }
    }
    if (classification.equals("high-risk")) {
      questions.add("Does a documented Art. 6(3) exemption apply to this system?");
    }
    if (classification.equals("prohibited")) {
      questions.add("Is the flagged practice really performed? Review with counsel at once.");
    }
    return questions;
  }
}
