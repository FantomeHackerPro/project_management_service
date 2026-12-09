package fr.ece.project_management_service.configs.web;

import java.util.Set;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/**
 * Helpers de pagination et de tri (BP-013).
 *
 * <p>La taille de page est bornée ({@value #DEFAULT_PAGE_SIZE} par défaut, {@value #MAX_PAGE_SIZE}
 * au maximum) et le tri est restreint à une liste blanche de champs autorisés, afin d'éviter toute
 * injection ou tri sur colonne non indexée.
 */
public final class PagingSupport {

  public static final int DEFAULT_PAGE_SIZE = 20;
  public static final int MAX_PAGE_SIZE = 100;

  private PagingSupport() {}

  /**
   * Construit un {@link Pageable} à partir de paramètres bruts, en appliquant les bornes et la
   * liste blanche de champs de tri.
   *
   * @param page index de page (0-based, négatif ramené à 0)
   * @param size taille demandée (bornée entre 1 et {@value #MAX_PAGE_SIZE})
   * @param sort tri demandé au format {@code champ,direction} (peut être {@code null})
   * @param allowedSortFields champs de tri autorisés (liste blanche)
   */
  public static Pageable toPageable(
      Integer page, Integer size, String sort, Set<String> allowedSortFields) {
    int safePage = page == null || page < 0 ? 0 : page;
    int safeSize = size == null || size < 1 ? DEFAULT_PAGE_SIZE : Math.min(size, MAX_PAGE_SIZE);
    return PageRequest.of(safePage, safeSize, resolveSort(sort, allowedSortFields));
  }

  /** Page vide conforme au contrat (page 0, taille par défaut). */
  public static Pageable empty() {
    return PageRequest.of(0, DEFAULT_PAGE_SIZE);
  }

  private static Sort resolveSort(String sort, Set<String> allowedSortFields) {
    if (sort == null
        || sort.isBlank()
        || allowedSortFields == null
        || allowedSortFields.isEmpty()) {
      return Sort.unsorted();
    }
    String[] parts = sort.split(",", 2);
    String field = parts[0].trim();
    if (field.isEmpty() || !allowedSortFields.contains(field)) {
      return Sort.unsorted();
    }
    Sort.Direction direction =
        parts.length > 1 && "desc".equalsIgnoreCase(parts[1].trim())
            ? Sort.Direction.DESC
            : Sort.Direction.ASC;
    return Sort.by(direction, field);
  }
}
