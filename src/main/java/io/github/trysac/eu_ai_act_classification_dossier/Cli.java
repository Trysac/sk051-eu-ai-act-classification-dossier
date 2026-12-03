package io.github.trysac.eu_ai_act_classification_dossier;

import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;

/** Command-line front end: classify, evidence and rules. */
public final class Cli {
  private static final List<String> COMMANDS = List.of("classify", "evidence", "rules");
  static final String USAGE =
      String.join(
          Renderer.LF,
          "usage: aidossier <command> [options]",
          "  classify <system.yaml> [--format json|md] [--today YYYY-MM-DD]",
          "  evidence <system.yaml> [--repo DIR] [--format json|md] [--today YYYY-MM-DD]",
          "  rules [--format json|md]",
          "exit codes: 0 no findings, 1 findings, 2 usage error",
          "Not legal advice.");

  private Cli() {}

  /**
   * Runs the command line.
   *
   * @param args the arguments, starting with the command
   * @param out receives the report
   * @param err receives error messages
   * @param clock supplies today's date unless {@code --today} is given
   * @return 0 without findings, 1 with findings, 2 on a usage or input error
   */
  public static int run(List<String> args, PrintStream out, PrintStream err, Clock clock) {
    try {
      return execute(args, out, clock);
    } catch (DossierException e) {
      err.println("error [" + e.code() + "]: " + e.getMessage());
      if (e.code().equals("usage")) {
        err.println(USAGE);
      }
      return 2;
    }
  }

  private static int execute(List<String> args, PrintStream out, Clock clock) {
    if (args.isEmpty()) {
      throw usage("missing command");
    }
    String command = args.get(0);
    if (command.equals("--help") || command.equals("-h")) {
      out.print(USAGE + Renderer.LF);
      return 0;
    }
    Options opt = Options.parse(args, command);
    boolean md = opt.format.equals("md");
    Rules rules = Rules.load();
    if (command.equals("rules")) {
      out.print(md ? Renderer.rulesMd(rules) : Renderer.rulesJson(rules));
      return 0;
    }
    Path file = path(opt.file);
    SimpleYaml.Doc doc = SimpleYaml.parse(read(file));
    if (doc.first("purpose").isBlank()) {
      throw new DossierException("invalid_input", "system description must declare a purpose");
    }
    List<RepoScanner.Hit> hits = List.of();
    if (command.equals("evidence")) {
      hits = RepoScanner.scan(opt.repo, file, rules);
    }
    LocalDate today = opt.today == null ? LocalDate.now(clock) : opt.today;
    Path name = file.getFileName();
    String label = name == null ? "system.yaml" : name.toString();
    Report report = Analyzer.analyze(doc, rules, today, hits, label);
    out.print(md ? Renderer.md(report) : Renderer.json(report));
    return report.gaps().isEmpty() ? 0 : 1;
  }

  private static String read(Path file) {
    try (InputStream in = Files.newInputStream(file)) {
      byte[] bytes = in.readNBytes(SimpleYaml.MAX_CHARS + 1);
      if (bytes.length > SimpleYaml.MAX_CHARS) {
        throw new DossierException("input_too_large", "system description exceeds the size limit");
      }
      return new String(bytes, StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new DossierException("io_error", "cannot read system description", e);
    }
  }

  private static Path path(String raw) {
    try {
      return Path.of(raw);
    } catch (InvalidPathException e) {
      throw new DossierException("usage", "invalid path", e);
    }
  }

  private static DossierException usage(String message) {
    return new DossierException("usage", message);
  }

  private static final class Options {
    private String format = "json";
    private Path repo = Path.of(".");
    private LocalDate today;
    private String file;

    static Options parse(List<String> args, String command) {
      if (!COMMANDS.contains(command)) {
        throw usage("unknown command: " + DossierException.clip(command));
      }
      Options opt = new Options();
      int i = 1;
      while (i < args.size()) {
        String arg = args.get(i);
        if (arg.equals("--format")) {
          opt.format = value(args, i);
          i += 2;
        } else if (arg.equals("--today")) {
          opt.today = date(value(args, i));
          i += 2;
        } else if (arg.equals("--repo") && command.equals("evidence")) {
          opt.repo = path(value(args, i));
          i += 2;
        } else if (arg.startsWith("--")) {
          throw usage("unknown option: " + DossierException.clip(arg));
        } else if (opt.file == null) {
          opt.file = arg;
          i++;
        } else {
          throw usage("unexpected argument: " + DossierException.clip(arg));
        }
      }
      if (!opt.format.equals("json") && !opt.format.equals("md")) {
        throw usage("--format must be json or md");
      }
      boolean needsFile = !command.equals("rules");
      if (needsFile && opt.file == null) {
        throw usage("missing system.yaml argument");
      }
      if (!needsFile && opt.file != null) {
        throw usage("rules takes no arguments");
      }
      return opt;
    }

    private static String value(List<String> args, int index) {
      if (index + 1 >= args.size()) {
        throw usage("missing value for " + args.get(index));
      }
      return args.get(index + 1);
    }

    private static LocalDate date(String raw) {
      try {
        return LocalDate.parse(raw);
      } catch (DateTimeParseException e) {
        throw new DossierException("usage", "--today must be YYYY-MM-DD", e);
      }
    }
  }
}
