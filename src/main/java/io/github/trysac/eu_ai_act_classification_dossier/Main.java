package io.github.trysac.eu_ai_act_classification_dossier;

import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.util.List;

/** Process entry point of the command line. */
public final class Main {
  private Main() {}

  /**
   * Runs the CLI and exits with its status code.
   *
   * @param args the command line arguments
   */
  public static void main(String[] args) {
    PrintStream out = new PrintStream(System.out, false, StandardCharsets.UTF_8);
    PrintStream err = new PrintStream(System.err, false, StandardCharsets.UTF_8);
    int code = Cli.run(List.of(args), out, err, Clock.systemUTC());
    out.flush();
    err.flush();
    System.exit(code);
  }
}
