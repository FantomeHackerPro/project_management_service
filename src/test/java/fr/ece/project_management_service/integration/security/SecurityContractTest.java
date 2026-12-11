package fr.ece.project_management_service.integration.security;

import static org.assertj.core.api.Assertions.assertThat;

import fr.ece.project_management_service.enums.Decision;
import fr.ece.project_management_service.enums.ScopeType;
import fr.ece.project_management_service.integration.security.dto.request.AuthorizationDecisionRequest;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Test de contrat : vérifie que le client Security du PMS reste aligné sur le contrat OpenAPI
 * <strong>versionné</strong> du Security Service (SEC-INT-F-012 / SEC-INT-NF-007 / OPEN-10 / DoD «
 * Le contrat OpenAPI est versionné et vérifié par tests »).
 *
 * <p>Le contrat de référence est embarqué et versionné dans le dépôt sous {@code
 * src/test/resources/contracts/security-service.docs.json} (OpenAPI 3.1.0, « ASPEN Security Service
 * API », v1). Les assertions ne couvrent que les points dont dépend réellement le client : la route
 * de décision effectivement configurée, les champs du corps monté, les champs déclarés requis et
 * les énumérations partagées ({@code scopeType}, {@code decision}). Aucun accès réseau ni base de
 * données n'est nécessaire.
 *
 * <p>Alternative écartée : embarquer un validateur OpenAPI complet (swagger-parser / networknt) —
 * dépendance lourde pour un unique point d'appel ; des assertions structurelles ciblées suffisent
 * et restent lisibles.
 */
class SecurityContractTest {

  private static final String CONTRACT = "contracts/security-service.docs.json";
  private static final String REQUEST_SCHEMA = "AuthorizationDecisionRequest";
  private static final String RESPONSE_SCHEMA = "AuthorizationDecisionResponse";
  private static final String DECISION_PATH_PROPERTY = "app.integration.security.decision-path";

  private static final ObjectMapper MAPPER = new ObjectMapper();

  private static Map<String, Object> contract;
  private static String configuredDecisionPath;

  @BeforeAll
  static void loadReferences() {
    contract = readMap(readString(CONTRACT));
    Properties config = yaml("application.yaml");
    configuredDecisionPath = config.getProperty(DECISION_PATH_PROPERTY);
  }

  @Test
  void theConfiguredDecisionRouteExistsInTheContract() {
    assertThat(configuredDecisionPath).isNotBlank();
    // Échoue si la route configurée (application.yaml) est absente du contrat, ou sans POST.
    assertThat(operation(configuredDecisionPath)).containsKey("requestBody");
  }

  @Test
  void everyFieldSentByTheClientIsDeclaredInTheContract() {
    Set<String> sent = payloadFields(sampleRequest());
    assertThat(properties(REQUEST_SCHEMA).keySet())
        .as("champs émis par le client absents du schéma %s", REQUEST_SCHEMA)
        .containsAll(sent);
  }

  @Test
  void everyRequiredContractFieldIsAlwaysSentByTheClient() {
    assertThat(payloadFields(sampleRequest()))
        .containsAll(stringList(schema(REQUEST_SCHEMA).get("required")));
  }

  @Test
  void theClientNeverSendsAServiceIdentifyingField() {
    // PRD §6.2 / §10 : le service appelant est déduit du JWT côté Security, jamais du corps.
    assertThat(payloadFields(sampleRequest()))
        .doesNotContain("clientService", "service", "serviceId", "clientId");
  }

  @Test
  void theScopeTypeEnumMatchesTheClientEnum() {
    assertThat(enumValues(REQUEST_SCHEMA, "scopeType"))
        .containsExactlyInAnyOrderElementsOf(enumNames(ScopeType.values()));
  }

  @Test
  void theDecisionEnumMatchesTheClientEnum() {
    assertThat(enumValues(RESPONSE_SCHEMA, "decision"))
        .containsExactlyInAnyOrderElementsOf(enumNames(Decision.values()));
  }

  private static AuthorizationDecisionRequest sampleRequest() {
    return new AuthorizationDecisionRequest(
        "user-42",
        "project.read",
        "project",
        "project-456",
        ScopeType.PROJECT,
        "project-456",
        Map.of("source", "pms"));
  }

  private static Set<String> payloadFields(AuthorizationDecisionRequest request) {
    return readMap(MAPPER.writeValueAsString(request)).keySet();
  }

  private static Map<String, Object> readMap(String json) {
    return MAPPER.readValue(json, new TypeReference<Map<String, Object>>() {});
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> operation(String path) {
    Map<String, Object> paths = (Map<String, Object>) contract.get("paths");
    Map<String, Object> pathItem = (Map<String, Object>) paths.get(path);
    assertThat(pathItem).as("route %s absente du contrat", path).isNotNull();
    Map<String, Object> post = (Map<String, Object>) pathItem.get("post");
    assertThat(post).as("méthode POST absente sur la route %s", path).isNotNull();
    return post;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> schema(String name) {
    Map<String, Object> components = (Map<String, Object>) contract.get("components");
    Map<String, Object> schemas = (Map<String, Object>) components.get("schemas");
    return (Map<String, Object>) schemas.get(name);
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> properties(String schemaName) {
    return (Map<String, Object>) schema(schemaName).get("properties");
  }

  @SuppressWarnings("unchecked")
  private static List<String> enumValues(String schemaName, String field) {
    Map<String, Object> property = (Map<String, Object>) properties(schemaName).get(field);
    assertThat(property).as("champ %s.%s absent du contrat", schemaName, field).isNotNull();
    return stringList(property.get("enum"));
  }

  @SuppressWarnings("unchecked")
  private static List<String> stringList(Object value) {
    return (List<String>) value;
  }

  private static List<String> enumNames(Enum<?>[] values) {
    return Arrays.stream(values).map(Enum::name).toList();
  }

  private static String readString(String resource) {
    try {
      return new ClassPathResource(resource).getContentAsString(StandardCharsets.UTF_8);
    } catch (IOException e) {
      throw new UncheckedIOException("Ressource de contrat illisible : " + resource, e);
    }
  }

  private static Properties yaml(String resource) {
    YamlPropertiesFactoryBean factory = new YamlPropertiesFactoryBean();
    factory.setResources(new ClassPathResource(resource));
    Properties properties = factory.getObject();
    assertThat(properties).as("configuration %s illisible", resource).isNotNull();
    return properties;
  }
}
