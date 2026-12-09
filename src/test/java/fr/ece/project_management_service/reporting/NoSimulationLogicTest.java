package fr.ece.project_management_service.reporting;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;

/**
 * Preuve automatisée de l'absence de logique de simulation (CON-006, R-SCOPE-01).
 *
 * <p>Le PMS n'embarque <strong>aucun</strong> moteur de simulation (pas d'horloge simulée, pas de «
 * Runs » de scénarios) : cette contrainte de périmètre est vérifiée en parcourant les sources
 * principales et en échouant si un identifiant de moteur de simulation apparaît. La simple mention
 * documentaire du mot « simulation » (ex. dans un commentaire rappelant l'interdiction) n'est pas
 * visée.
 */
class NoSimulationLogicTest {

  /** Identifiants sans ambiguïté d'un moteur de simulation (jamais légitimes dans le PMS). */
  private static final List<String> FORBIDDEN_TOKENS =
      List.of(
          "simulationengine",
          "simulationrun",
          "runsimulation",
          "simulateproject",
          "simulatorservice");

  @Test
  void mainSourcesContainNoSimulationEngine() throws IOException {
    Path root = Path.of("src", "main", "java");
    assertThat(Files.isDirectory(root)).as("sources principales présentes").isTrue();

    List<String> offenders = new ArrayList<>();
    try (Stream<Path> files = Files.walk(root)) {
      files
          .filter(path -> path.toString().endsWith(".java"))
          .forEach(path -> collectOffenders(path, offenders));
    }

    assertThat(offenders)
        .as("CON-006/R-SCOPE-01 : aucune logique de simulation (horloge simulée, Runs)")
        .isEmpty();
  }

  private void collectOffenders(Path path, List<String> offenders) {
    String content;
    try {
      content = Files.readString(path, StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
    } catch (IOException exception) {
      throw new UncheckedIOException(exception);
    }
    for (String token : FORBIDDEN_TOKENS) {
      if (content.contains(token)) {
        offenders.add(path + " -> " + token);
      }
    }
  }
}
