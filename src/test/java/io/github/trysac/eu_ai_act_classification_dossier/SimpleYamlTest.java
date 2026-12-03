package io.github.trysac.eu_ai_act_classification_dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.jqwik.api.ForAll;
import net.jqwik.api.Property;
import org.junit.jupiter.api.Test;

/** Tests of the YAML subset reader. */
class SimpleYamlTest {
  private static void assertInvalid(String... lines) {
    DossierException e =
        assertThrows(
            DossierException.class, () -> SimpleYaml.parse(String.join(Renderer.LF, lines)));
    assertEquals("invalid_yaml", e.code());
  }

  @Test
  void parsesScalarsListsAndComments() {
    SimpleYaml.Doc doc =
        SimpleYaml.parse(
            String.join(
                Renderer.LF,
                "# comment",
                "",
                "purpose: Hello",
                "users:",
                "  - a",
                "  - 'b'",
                "data: [x, 'y', ]",
                "role: provider",
                "empty:",
                "flag: Yes"));
    assertEquals("Hello", doc.first("purpose"));
    assertEquals(List.of("a", "b"), doc.values().get("users"));
    assertEquals(List.of("x", "y"), doc.values().get("data"));
    assertEquals("a b", doc.joined("users"));
    assertEquals(8, doc.line("role"));
    assertEquals(1, doc.line("missing"));
    assertEquals("", doc.first("empty"));
    assertEquals("", doc.first("absent"));
    assertTrue(doc.truthy("flag"));
    assertFalse(doc.truthy("role"));
  }

  @Test
  void stripsTrailingInlineComments() {
    SimpleYaml.Doc doc =
        SimpleYaml.parse(
            String.join(
                Renderer.LF,
                "role: deployer # note",
                "purpose: \"a # b\" # c",
                "users:",
                "  - staff # who"));
    assertEquals("deployer", doc.first("role"));
    assertEquals("a # b", doc.first("purpose"));
    assertEquals("staff", doc.first("users"));
  }

  @Test
  void rejectsMalformedInput() {
    String tab = String.valueOf((char) 9);
    assertInvalid("no colon here");
    assertInvalid("bad key: 1");
    assertInvalid("a: 1", "a: 2");
    assertInvalid("a:", tab + "- x");
    assertInvalid("- x");
    assertInvalid("a: 1", "- x");
    assertInvalid("a: 'open");
    assertInvalid("a: [x");
    assertInvalid("a: {b: 1}");
    assertInvalid("a:", "  b: 2");
    assertInvalid("a:", "  -x");
  }

  @Test
  void enforcesSizeLimits() {
    DossierException big =
        assertThrows(
            DossierException.class, () -> SimpleYaml.parse("a".repeat(SimpleYaml.MAX_CHARS + 1)));
    assertEquals("input_too_large", big.code());
    String many = ("#" + Renderer.LF).repeat(SimpleYaml.MAX_LINES + 1);
    DossierException lines = assertThrows(DossierException.class, () -> SimpleYaml.parse(many));
    assertEquals("input_too_large", lines.code());
  }

  @Property
  void parserOnlyThrowsTypedErrors(@ForAll String text) {
    try {
      SimpleYaml.parse(text);
    } catch (DossierException e) {
      assertTrue(e.code().equals("invalid_yaml") || e.code().equals("input_too_large"));
    }
  }
}
