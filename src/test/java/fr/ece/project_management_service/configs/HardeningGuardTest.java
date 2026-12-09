package fr.ece.project_management_service.configs;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Vérification finale de périmètre et de durcissement (CON-006 / CON-007 / BP-024 / BP-025 /
 * SEC-012 / SEC-014) : le PMS n'émet jamais de jeton ni ne hache de mot de passe, n'expose aucune
 * entité via les contrôleurs, ne porte aucune FK/jointure interservices, et n'embarque aucun secret
 * en dur.
 */
class HardeningGuardTest {

  private static final Path MAIN_JAVA = Path.of("src", "main", "java");
  private static final Path MIGRATIONS = Path.of("src", "main", "resources", "db", "migration");
  private static final Path MAIN_RESOURCES = Path.of("src", "main", "resources");

  /** Identifiants d'émission de jeton ou de hachage de mot de passe (jamais légitimes côté PMS). */
  private static final List<String> FORBIDDEN_SECURITY_TOKENS =
      List.of(
          "jwtencoder",
          "nimbusjwtencoder",
          "jwsheader",
          "jwtbuilder",
          "jwts.builder",
          "passwordencoder",
          "bcrypt");

  private static final Pattern CREATE_TABLE =
      Pattern.compile("(?i)create\\s+table\\s+(?:if\\s+not\\s+exists\\s+)?([a-z_][a-z0-9_]*)");
  private static final Pattern REFERENCES = Pattern.compile("(?i)references\\s+([a-z_][a-z0-9_]*)");
  private static final Pattern SECRET_ASSIGNMENT =
      Pattern.compile(
          "(?i)^\\s*([a-z0-9_.-]*(?:password|secret|token|api[_-]?key)[a-z0-9_.-]*)\\s*:\\s*(.*)$");

  @Test
  void mainSourcesNeverEmitTokensNorHashPasswords() throws IOException {
    List<String> offenders = new ArrayList<>();
    forEachJavaFile(
        MAIN_JAVA,
        path -> {
          String content = readLower(path);
          for (String token : FORBIDDEN_SECURITY_TOKENS) {
            if (content.contains(token)) {
              offenders.add(path + " -> " + token);
            }
          }
        });

    assertThat(offenders)
        .as(
            "CON-001 : le PMS est Resource Server et ne doit ni émettre de jeton ni hacher de secret")
        .isEmpty();
  }

  @Test
  void migrationsOnlyReferenceLocalTables() throws IOException {
    String allSql = readAllSql();
    Set<String> localTables = new HashSet<>();
    Matcher create = CREATE_TABLE.matcher(allSql);
    while (create.find()) {
      localTables.add(create.group(1).toLowerCase(Locale.ROOT));
    }

    List<String> foreignReferences = new ArrayList<>();
    Matcher references = REFERENCES.matcher(allSql);
    while (references.find()) {
      String target = references.group(1).toLowerCase(Locale.ROOT);
      if (!localTables.contains(target)) {
        foreignReferences.add(target);
      }
    }

    assertThat(localTables).as("tables locales détectées").isNotEmpty();
    assertThat(foreignReferences)
        .as("SEC-008 : aucune FK/jointure vers un service externe (tout est intra-schéma)")
        .isEmpty();
  }

  @Test
  void controllersNeverExposeEntities() throws IOException {
    List<String> offenders = new ArrayList<>();
    forEachJavaFile(
        MAIN_JAVA,
        path -> {
          if (!normalized(path).contains("/controllers/")) {
            return;
          }
          if (readLower(path).contains(".entities.")) {
            offenders.add(path.toString());
          }
        });

    assertThat(offenders)
        .as("BP-003 : les contrôleurs exposent des DTO, jamais des entités")
        .isEmpty();
  }

  @Test
  void productionProfileRequiresTlsAndForwardedHeaders() throws IOException {
    String prod = readLower(MAIN_RESOURCES.resolve("application-prod.yaml"));

    assertThat(prod)
        .as("SEC-012 : HTTPS exigé hors local")
        .containsPattern("(?s)require-https:\\s*true");
    assertThat(prod)
        .as("SEC-012 : protocole réel lu via en-têtes de proxy")
        .contains("forward-headers-strategy: framework");
  }

  @Test
  void configurationContainsNoHardcodedSecrets() throws IOException {
    List<String> offenders = new ArrayList<>();
    try (Stream<Path> files = Files.walk(MAIN_RESOURCES)) {
      files
          .filter(Files::isRegularFile)
          .filter(path -> normalized(path).matches(".*\\.(ya?ml|properties)$"))
          .forEach(path -> collectHardcodedSecrets(path, offenders));
    }

    assertThat(offenders)
        .as("SEC-014 : aucune valeur secrète en dur (valeurs reférencées par variable d'env)")
        .isEmpty();
  }

  private void collectHardcodedSecrets(Path path, List<String> offenders) {
    List<String> lines;
    try {
      lines = Files.readAllLines(path, StandardCharsets.UTF_8);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
    for (String rawLine : lines) {
      String line = rawLine.split("#", 2)[0];
      Matcher matcher = SECRET_ASSIGNMENT.matcher(line);
      if (matcher.matches() && isHardcoded(matcher.group(2))) {
        offenders.add(path + " -> " + matcher.group(1));
      }
    }
  }

  private boolean isHardcoded(String rawValue) {
    String value = rawValue.trim();
    if (value.isEmpty()
        || value.equals("\"\"")
        || value.equals("''")
        || value.equalsIgnoreCase("null")
        || value.equals("~")) {
      return false;
    }
    return !value.startsWith("${");
  }

  private String readAllSql() throws IOException {
    StringBuilder builder = new StringBuilder();
    try (Stream<Path> files = Files.walk(MIGRATIONS)) {
      List<Path> sqlFiles =
          files.filter(path -> path.toString().endsWith(".sql")).sorted().toList();
      for (Path path : sqlFiles) {
        builder.append(Files.readString(path, StandardCharsets.UTF_8)).append('\n');
      }
    }
    return builder.toString();
  }

  private void forEachJavaFile(Path root, java.util.function.Consumer<Path> action)
      throws IOException {
    assertThat(Files.isDirectory(root)).as("répertoire source présent : " + root).isTrue();
    try (Stream<Path> files = Files.walk(root)) {
      files.filter(path -> path.toString().endsWith(".java")).forEach(action);
    }
  }

  private String readLower(Path path) {
    try {
      return Files.readString(path, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
  }

  private String normalized(Path path) {
    return path.toString().replace('\\', '/');
  }
}
