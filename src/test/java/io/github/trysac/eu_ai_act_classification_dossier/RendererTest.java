package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Tests of the JSON string escaping. */
class RendererTest {
  @Test
  void escapesSpecialCharacters() {
    char q = 34;
    char bs = 92;
    String input = "a" + q + "b" + bs + "c" + (char) 10 + (char) 13 + (char) 9 + (char) 1 + "d";
    String expected =
        "" + q + "a" + bs + q + "b" + bs + bs + "c" + bs + "n" + bs + "r" + bs + "t" + bs + "u0001d"
            + q;
    assertEquals(expected, Renderer.str(input));
  }

  @Test
  void noticeStartsWithTheRequiredSentence() {
    assertTrue(Renderer.NOTICE.startsWith("Not legal advice."));
  }
}
