package io.github.trysac.eu_ai_act_classification_dossier;

import java.util.List;

/** Immutable result of one classification run. */
record Report(
    String classification,
    String role,
    List<String> annexAreas,
    boolean transparency,
    List<String> openQuestions,
    List<Obligation> obligations,
    List<Evidence> evidence,
    List<Gap> gaps,
    String rulesVerified) {

  /** One obligation linked to evidence ids or to a gap id. */
  record Obligation(
      String id, String article, String title, String status, List<String> evidence, String gap) {}

  /** One piece of evidence, declared in the description or found in the repository. */
  record Evidence(
      String id, String obligation, String source, String file, int line, String term) {}

  /** One finding of a rule; the obligation field is empty when no obligation is involved. */
  record Gap(String id, String rule, String obligation, String message) {}
}
