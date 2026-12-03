package io.github.trysac.eu_ai_act_classification_dossier;

/** Base error of this library; every failure carries a stable machine-readable code. */
public class DossierException extends RuntimeException {
  private static final long serialVersionUID = 1L;
  private static final int CLIP = 80;

  private final String code;

  /**
   * Creates an error.
   *
   * @param code stable machine-readable code such as {@code invalid_yaml}
   * @param message human-readable message with at most 200 characters of input
   */
  public DossierException(String code, String message) {
    super(message);
    this.code = code;
  }

  /**
   * Creates an error with a cause.
   *
   * @param code stable machine-readable code such as {@code io_error}
   * @param message human-readable message with at most 200 characters of input
   * @param cause the underlying failure
   */
  public DossierException(String code, String message, Throwable cause) {
    super(message, cause);
    this.code = code;
  }

  /**
   * Returns the machine-readable code.
   *
   * @return the stable code
   */
  public String code() {
    return code;
  }

  static String clip(String value) {
    return value.length() <= CLIP ? value : value.substring(0, CLIP) + "...";
  }
}
