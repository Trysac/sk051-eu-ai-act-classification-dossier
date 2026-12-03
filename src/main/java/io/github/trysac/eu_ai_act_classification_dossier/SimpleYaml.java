package io.github.trysac.eu_ai_act_classification_dossier;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * Strict reader for the small YAML subset used by system descriptions and the rules file: top-level
 * {@code key: value} pairs, block lists and inline lists. Anything else is rejected.
 */
final class SimpleYaml {
  static final int MAX_CHARS = 262_144;
  static final int MAX_LINES = 5_000;
  private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_.-]+");

  private SimpleYaml() {}

  /** Parsed document: values per key and the line each key was declared on. */
  record Doc(Map<String, List<String>> values, Map<String, Integer> lines) {
    String first(String key) {
      List<String> list = values.get(key);
      return list == null || list.isEmpty() ? "" : list.get(0);
    }

    String joined(String key) {
      return String.join(" ", values.getOrDefault(key, List.of()));
    }

    boolean truthy(String key) {
      String value = first(key).strip().toLowerCase(Locale.ROOT);
      return value.equals("true") || value.equals("yes");
    }

    int line(String key) {
      return lines.getOrDefault(key, 1);
    }
  }

  static Doc parse(String text) {
    if (text.length() > MAX_CHARS) {
      throw tooLarge();
    }
    Map<String, List<String>> values = new LinkedHashMap<>();
    Map<String, Integer> lines = new LinkedHashMap<>();
    String current = null;
    int number = 0;
    for (String raw : text.lines().toList()) {
      number++;
      if (number > MAX_LINES) {
        throw tooLarge();
      }
      String line = raw.stripTrailing();
      String body = line.stripLeading();
      if (body.isEmpty() || body.startsWith("#")) {
        continue;
      }
      int indent = line.length() - body.length();
      if (line.substring(0, indent).indexOf('\t') >= 0) {
        throw fail(number, "tab indentation is not supported");
      }
      if (body.startsWith("-")) {
        if (current == null || (body.length() > 1 && body.charAt(1) != ' ')) {
          throw fail(number, "unexpected list item");
        }
        String item = unquote(body.substring(1).strip(), number);
        if (!item.isEmpty()) {
          values.get(current).add(item);
        }
      } else if (indent != 0) {
        throw fail(number, "nested mappings are not supported");
      } else {
        int colon = body.indexOf(':');
        String key = colon > 0 ? body.substring(0, colon) : "";
        if (!KEY.matcher(key).matches()) {
          throw fail(number, "expected 'key: value'");
        }
        if (values.containsKey(key)) {
          throw fail(number, "duplicate key " + key);
        }
        String rest = body.substring(colon + 1).strip();
        List<String> items = new ArrayList<>();
        values.put(key, items);
        lines.put(key, number);
        if (rest.isEmpty()) {
          current = key;
        } else {
          current = null;
          items.addAll(parseValue(rest, number));
        }
      }
    }
    return new Doc(values, lines);
  }

  private static List<String> parseValue(String rest, int line) {
    List<String> items = new ArrayList<>();
    if (rest.startsWith("[")) {
      if (!rest.endsWith("]")) {
        throw fail(line, "unterminated inline list");
      }
      String inner = rest.substring(1, rest.length() - 1);
      int start = 0;
      while (start <= inner.length()) {
        int comma = inner.indexOf(',', start);
        int end = comma < 0 ? inner.length() : comma;
        String item = unquote(inner.substring(start, end).strip(), line);
        if (!item.isEmpty()) {
          items.add(item);
        }
        start = end + 1;
      }
      return items;
    }
    if (rest.startsWith("{")) {
      throw fail(line, "inline mappings are not supported");
    }
    items.add(unquote(rest, line));
    return items;
  }

  private static String unquote(String value, int line) {
    if (value.isEmpty()) {
      return value;
    }
    char first = value.charAt(0);
    if (first != '"' && first != '\'') {
      int hash = value.indexOf(" #");
      return hash >= 0 ? value.substring(0, hash).strip() : value;
    }
    int close = value.indexOf(first, 1);
    if (close < 0) {
      throw fail(line, "unterminated quoted string");
    }
    return value.substring(1, close);
  }

  private static DossierException fail(int line, String why) {
    return new DossierException("invalid_yaml", "line " + line + ": " + why);
  }

  private static DossierException tooLarge() {
    return new DossierException("input_too_large", "YAML input exceeds the size limit");
  }
}
