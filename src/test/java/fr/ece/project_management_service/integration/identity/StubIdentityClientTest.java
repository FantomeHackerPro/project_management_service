package fr.ece.project_management_service.integration.identity;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** Stub documenté du client Identity : statut fixe, UNKNOWN par défaut (CON-008 / OQ-002). */
class StubIdentityClientTest {

  @Test
  void returnsConfiguredStatusAndEchoesUserId() {
    IdentityProfile profile = new StubIdentityClient(AspenAccountStatus.ACTIVE).resolve("u-1");

    assertThat(profile.userId()).isEqualTo("u-1");
    assertThat(profile.userIdentityId()).isEqualTo("u-1");
    assertThat(profile.status()).isEqualTo(AspenAccountStatus.ACTIVE);
    assertThat(new StubIdentityClient(AspenAccountStatus.ACTIVE).isActive("u-1")).isTrue();
  }

  @Test
  void fallsBackToUnknownWhenConfiguredStatusIsNull() {
    IdentityProfile profile = new StubIdentityClient(null).resolve("u-1");

    assertThat(profile.status()).isEqualTo(AspenAccountStatus.UNKNOWN);
    assertThat(new StubIdentityClient(null).isActive("u-1")).isFalse();
  }
}
