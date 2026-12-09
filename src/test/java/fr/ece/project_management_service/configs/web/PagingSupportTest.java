package fr.ece.project_management_service.configs.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Bornes de pagination et liste blanche de tri (BP-013). */
class PagingSupportTest {

  private static final Set<String> ALLOWED = Set.of("name", "createdAt");

  @Test
  void appliesDefaultSizeWhenMissing() {
    Pageable pageable = PagingSupport.toPageable(null, null, null, ALLOWED);
    assertThat(pageable.getPageNumber()).isZero();
    assertThat(pageable.getPageSize()).isEqualTo(PagingSupport.DEFAULT_PAGE_SIZE);
    assertThat(pageable.getSort().isSorted()).isFalse();
  }

  @Test
  void capsSizeAtMaximum() {
    Pageable pageable = PagingSupport.toPageable(0, 1_000, null, ALLOWED);
    assertThat(pageable.getPageSize()).isEqualTo(PagingSupport.MAX_PAGE_SIZE);
  }

  @Test
  void appliesWhitelistedSortDescending() {
    Pageable pageable = PagingSupport.toPageable(1, 25, "createdAt,desc", ALLOWED);
    assertThat(pageable.getPageNumber()).isEqualTo(1);
    assertThat(pageable.getPageSize()).isEqualTo(25);
    assertThat(pageable.getSort().getOrderFor("createdAt")).isNotNull();
    assertThat(pageable.getSort().getOrderFor("createdAt").getDirection())
        .isEqualTo(Sort.Direction.DESC);
  }

  @Test
  void ignoresSortFieldOutsideWhitelist() {
    Pageable pageable = PagingSupport.toPageable(0, 20, "secretColumn,desc", ALLOWED);
    assertThat(pageable.getSort().isSorted()).isFalse();
  }

  @Test
  void negativePageAndSizeFallBackToDefaults() {
    Pageable pageable = PagingSupport.toPageable(-3, -5, null, ALLOWED);
    assertThat(pageable.getPageNumber()).isZero();
    assertThat(pageable.getPageSize()).isEqualTo(PagingSupport.DEFAULT_PAGE_SIZE);
  }
}
