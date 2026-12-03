package io.github.trysac.eu_ai_act_classification_dossier;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Renders reports as JSON or Markdown with a stable field and line order. */
final class Renderer {
  private static final char BS = 92;
  private static final char LF_CHAR = 10;
  private static final char CR = 13;
  static final String LF = String.valueOf(LF_CHAR);
  static final String NOTICE =
      "Not legal advice. Keyword checks only; not a conformity assessment; human review needed.";

  private Renderer() {}

  static String json(Report r) {
    List<String> areas = new ArrayList<>();
    for (String area : r.annexAreas()) {
      areas.add(str(area));
    }
    String obligations = arr(r.obligations().stream().map(Renderer::obligation).toList());
    String evidence = arr(r.evidence().stream().map(Renderer::evidence).toList());
    String gaps = arr(r.gaps().stream().map(Renderer::gap).toList());
    return obj(
            "notice",
            str(NOTICE),
            "rules_verified",
            str(r.rulesVerified()),
            "classification",
            str(r.classification()),
            "role",
            str(r.role()),
            "annex3_areas",
            arr(areas),
            "transparency",
            String.valueOf(r.transparency()),
            "open_questions",
            strs(r.openQuestions()),
            "obligations",
            obligations,
            "evidence",
            evidence,
            "gaps",
            gaps)
        + LF;
  }

  static String md(Report r) {
    StringBuilder sb = new StringBuilder();
    String banner = "> " + NOTICE;
    String areas = r.annexAreas().isEmpty() ? "none" : String.join(", ", r.annexAreas());
    line(sb, "# EU AI Act classification dossier");
    line(sb, "");
    line(sb, banner + " Regulation last verified (rules_verified): " + r.rulesVerified() + ".");
    line(sb, "");
    line(sb, "- Classification: " + r.classification());
    line(sb, "- Role: " + r.role());
    line(sb, "- Annex III areas: " + areas);
    line(sb, "- Transparency duties: " + (r.transparency() ? "yes" : "no"));
    section(sb, "Obligations", r.obligations().stream().map(Renderer::obligationLine).toList());
    section(sb, "Evidence", r.evidence().stream().map(Renderer::evidenceLine).toList());
    section(sb, "Gaps", r.gaps().stream().map(Renderer::gapLine).toList());
    section(sb, "Open questions", r.openQuestions().stream().map(q -> "- " + q).toList());
    return sb.toString();
  }

  static String rulesJson(Rules rules) {
    List<String> items = new ArrayList<>();
    for (Rules.Info info : Rules.INFO) {
      items.add(obj("id", str(info.id()), "title", str(info.title())));
    }
    return obj(
            "notice",
            str(NOTICE),
            "rules_verified",
            str(rules.verified().toString()),
            "max_age_days",
            String.valueOf(rules.maxAgeDays()),
            "rules",
            arr(items))
        + LF;
  }

  static String rulesMd(Rules rules) {
    StringBuilder sb = new StringBuilder();
    line(sb, "# Rules");
    line(sb, "");
    line(sb, "> " + NOTICE + " Rules verified (rules_verified): " + rules.verified() + ".");
    line(sb, "");
    for (Rules.Info info : Rules.INFO) {
      line(sb, "- " + info.id() + ": " + info.title());
    }
    return sb.toString();
  }

  static String str(String value) {
    StringBuilder sb = new StringBuilder();
    sb.append('"');
    for (int i = 0; i < value.length(); i++) {
      char c = value.charAt(i);
      if (c == '"' || c == BS) {
        sb.append(BS).append(c);
      } else if (c == LF_CHAR) {
        sb.append(BS).append('n');
      } else if (c == CR) {
        sb.append(BS).append('r');
      } else if (c == 9) {
        sb.append(BS).append('t');
      } else if (c < 32) {
        sb.append(BS).append('u').append(String.format(Locale.ROOT, "%04x", (int) c));
      } else {
        sb.append(c);
      }
    }
    sb.append('"');
    return sb.toString();
  }

  private static String obj(String... pairs) {
    List<String> parts = new ArrayList<>();
    for (int i = 0; i + 1 < pairs.length; i += 2) {
      parts.add(str(pairs[i]) + ":" + pairs[i + 1]);
    }
    return "{" + String.join(",", parts) + "}";
  }

  private static String arr(List<String> raws) {
    return "[" + String.join(",", raws) + "]";
  }

  private static String strs(List<String> values) {
    return arr(values.stream().map(Renderer::str).toList());
  }

  private static String nullable(String value) {
    return value.isEmpty() ? "null" : str(value);
  }

  private static String obligation(Report.Obligation o) {
    return obj(
        "id",
        str(o.id()),
        "article",
        str(o.article()),
        "title",
        str(o.title()),
        "status",
        str(o.status()),
        "evidence",
        strs(o.evidence()),
        "gap",
        nullable(o.gap()));
  }

  private static String evidence(Report.Evidence e) {
    return obj(
        "id",
        str(e.id()),
        "obligation",
        str(e.obligation()),
        "source",
        str(e.source()),
        "file",
        str(e.file()),
        "line",
        String.valueOf(e.line()),
        "term",
        str(e.term()));
  }

  private static String gap(Report.Gap g) {
    return obj(
        "id",
        str(g.id()),
        "rule",
        str(g.rule()),
        "obligation",
        nullable(g.obligation()),
        "message",
        str(g.message()));
  }

  private static String obligationLine(Report.Obligation o) {
    String head = "- " + o.id() + " (" + o.article() + ", " + o.title() + "): ";
    if (o.evidence().isEmpty()) {
      return head + "gap " + o.gap();
    }
    return head + "evidenced by " + String.join(", ", o.evidence());
  }

  private static String evidenceLine(Report.Evidence e) {
    String where = e.file() + ":" + e.line();
    return "- "
        + e.id()
        + " ("
        + e.obligation()
        + ", "
        + e.source()
        + ") "
        + where
        + " "
        + e.term();
  }

  private static String gapLine(Report.Gap g) {
    return "- " + g.id() + " [" + g.rule() + "] " + g.message();
  }

  private static void section(StringBuilder sb, String title, List<String> lines) {
    line(sb, "");
    line(sb, "## " + title);
    if (lines.isEmpty()) {
      line(sb, "None.");
    }
    for (String text : lines) {
      line(sb, text);
    }
  }

  private static void line(StringBuilder sb, String text) {
    sb.append(text).append(LF);
  }
}
