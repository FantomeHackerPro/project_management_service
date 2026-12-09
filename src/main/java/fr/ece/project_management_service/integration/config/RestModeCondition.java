package fr.ece.project_management_service.integration.config;

import org.springframework.context.annotation.Condition;
import org.springframework.context.annotation.ConditionContext;
import org.springframework.core.env.Environment;
import org.springframework.core.type.AnnotatedTypeMetadata;

/**
 * Condition activée lorsqu'au moins un client d'intégration est configuré en mode réel ({@code
 * app.integration.security.mode=rest} ou {@code app.integration.identity.mode=rest}).
 *
 * <p>Elle ne sert qu'à instancier l'identité de service (Client Credentials) lorsque des appels
 * sortants réels sont requis ; en mode stub, rien n'est instancié et aucun appel réseau n'est
 * possible.
 */
public class RestModeCondition implements Condition {

  @Override
  public boolean matches(ConditionContext context, AnnotatedTypeMetadata metadata) {
    Environment environment = context.getEnvironment();
    return isRest(environment, "app.integration.security.mode")
        || isRest(environment, "app.integration.identity.mode");
  }

  private static boolean isRest(Environment environment, String key) {
    return IntegrationProperties.MODE_REST.equalsIgnoreCase(environment.getProperty(key));
  }
}
