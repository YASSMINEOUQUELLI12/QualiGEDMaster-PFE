package com.qualiged.document.repository;

import com.qualiged.document.entity.Document;
import com.qualiged.document.entity.DocumentStatus;
import com.qualiged.document.search.FullTextQueryBuilder;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.RowCallbackHandler;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

@Repository
public class DocumentRepositoryCustomImpl implements DocumentRepositoryCustom {

    private static final String MATCH_COLUMNS = "d.title, d.description, d.contenu";

    private final NamedParameterJdbcTemplate jdbc;

    @PersistenceContext
    private EntityManager entityManager;

    public DocumentRepositoryCustomImpl(NamedParameterJdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    private enum FullTextMode {
        NONE,
        BOOLEAN,
        NATURAL
    }

    @Override
    public DocumentSearchPage searchAll(
            String searchText,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    ) {
        FullTextMode ftMode = resolveFullTextMode(searchText);
        boolean useFullText = ftMode != FullTextMode.NONE;
        String ftParam = useFullText ? fullTextParameter(ftMode, searchText) : null;
        String againstClause = useFullText ? againstClause(ftMode) : null;

        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("deleted", deleted);

        StringBuilder where = new StringBuilder(
                " WHERE d.deleted = :deleted AND d.source_document_id IS NULL "
        );
        appendCommonFilters(where, params, type, author, status, fromDate, toDate);

        if (useFullText) {
            where.append(" AND MATCH(").append(MATCH_COLUMNS).append(") AGAINST(:ft ").append(againstClause).append(") ");
            params.addValue("ft", ftParam);
        }

        String fromClause = " FROM documents d " + where;

        try {
            return executeSearch(fromClause, params, pageable, useFullText, againstClause);
        } catch (DataAccessException ex) {
            if (useFullText && isMissingFullTextIndex(ex)) {
                return searchAllWithMultiColumnLike(
                        searchText, type, author, status, fromDate, toDate, deleted, pageable);
            }
            throw ex;
        }
    }

    @Override
    public DocumentSearchPage searchAccessible(
            Long userId,
            String searchText,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    ) {
        FullTextMode ftMode = resolveFullTextMode(searchText);
        boolean useFullText = ftMode != FullTextMode.NONE;
        String ftParam = useFullText ? fullTextParameter(ftMode, searchText) : null;
        String againstClause = useFullText ? againstClause(ftMode) : null;

        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("userId", userId);
        params.addValue("deleted", deleted);

        StringBuilder where = new StringBuilder(
                " WHERE ((COALESCE(NULLIF(d.owner_id, 0), d.user_id) = :userId "
                        + " OR COALESCE(NULLIF(d.owner_id, 0), d.user_id) IS NULL) "
                        + " AND d.deleted = :deleted "
                        + " AND d.source_document_id IS NULL) "
        );

        appendCommonFilters(where, params, type, author, status, fromDate, toDate);

        if (useFullText) {
            where.append(" AND MATCH(").append(MATCH_COLUMNS).append(") AGAINST(:ft ").append(againstClause).append(") ");
            params.addValue("ft", ftParam);
        }

        String fromClause = " FROM documents d " + where;

        try {
            return executeSearch(fromClause, params, pageable, useFullText, againstClause);
        } catch (DataAccessException ex) {
            if (useFullText && isMissingFullTextIndex(ex)) {
                return searchWithMultiColumnLike(
                        userId, searchText, type, author, status, fromDate, toDate, deleted, pageable);
            }
            throw ex;
        }
    }

    private DocumentSearchPage searchAllWithMultiColumnLike(
            String searchText,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("deleted", deleted);
        params.addValue("textQ", "%" + searchText.trim().toLowerCase() + "%");

        StringBuilder where = new StringBuilder(
                " WHERE d.deleted = :deleted AND d.source_document_id IS NULL "
                        + " AND (LOWER(IFNULL(d.title,'')) LIKE :textQ "
                        + " OR LOWER(IFNULL(d.description,'')) LIKE :textQ "
                        + " OR LOWER(IFNULL(d.contenu,'')) LIKE :textQ) "
        );
        appendCommonFilters(where, params, type, author, status, fromDate, toDate);

        String fromClause = " FROM documents d " + where;
        return executeSearch(fromClause, params, pageable, false, null);
    }

    private DocumentSearchPage executeSearch(
            String fromClause,
            MapSqlParameterSource params,
            Pageable pageable,
            boolean useFullText,
            String againstClause
    ) {
        String countSql = "SELECT COUNT(d.id) " + fromClause;
        Long total = jdbc.queryForObject(countSql, params, Long.class);
        long totalLong = total == null ? 0L : total;
        if (totalLong == 0) {
            return new DocumentSearchPage(new PageImpl<>(List.of(), pageable, 0), Map.of());
        }

        int offset = (int) pageable.getOffset();
        int pageSize = pageable.getPageSize();
        String orderBy = buildOrderClause(pageable, useFullText);

        String selectSql;
        if (useFullText) {
            selectSql = "SELECT d.id, MATCH(" + MATCH_COLUMNS + ") AGAINST(:ft " + againstClause + ") AS rel "
                    + fromClause + orderBy + " LIMIT :pageSize OFFSET :pageOffset ";
        } else {
            selectSql = "SELECT d.id " + fromClause + orderBy + " LIMIT :pageSize OFFSET :pageOffset ";
        }
        params.addValue("pageSize", pageSize);
        params.addValue("pageOffset", offset);

        List<Long> orderedIds = new ArrayList<>();
        Map<Long, Double> scores = new LinkedHashMap<>();

        if (useFullText) {
            RowCallbackHandler fullTextHandler = rs -> {
                long id = rs.getLong("id");
                orderedIds.add(id);
                scores.put(id, rs.getDouble("rel"));
            };
            jdbc.query(selectSql, params, fullTextHandler);
        } else {
            RowCallbackHandler idOnlyHandler = rs -> orderedIds.add(rs.getLong("id"));
            jdbc.query(selectSql, params, idOnlyHandler);
        }

        List<Document> content = loadDocumentsPreservingOrder(orderedIds);
        Page<Document> page = new PageImpl<>(content, pageable, totalLong);
        return new DocumentSearchPage(page, scores);
    }

    private DocumentSearchPage searchWithMultiColumnLike(
            Long userId,
            String searchText,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    ) {
        MapSqlParameterSource params = new MapSqlParameterSource();
        params.addValue("userId", userId);
        params.addValue("deleted", deleted);
        params.addValue("textQ", "%" + searchText.trim().toLowerCase() + "%");

        StringBuilder where = new StringBuilder(
                " WHERE ((COALESCE(NULLIF(d.owner_id, 0), d.user_id) = :userId "
                        + " OR COALESCE(NULLIF(d.owner_id, 0), d.user_id) IS NULL) "
                        + " AND d.deleted = :deleted "
                        + " AND d.source_document_id IS NULL) "
                        + " AND (LOWER(IFNULL(d.title,'')) LIKE :textQ "
                        + " OR LOWER(IFNULL(d.description,'')) LIKE :textQ "
                        + " OR LOWER(IFNULL(d.contenu,'')) LIKE :textQ) "
        );
        appendCommonFilters(where, params, type, author, status, fromDate, toDate);

        String fromClause = " FROM documents d " + where;
        return executeSearch(fromClause, params, pageable, false, null);
    }

    private static void appendCommonFilters(
            StringBuilder where,
            MapSqlParameterSource params,
            String type,
            String author,
            DocumentStatus status,
            LocalDateTime fromDate,
            LocalDateTime toDate
    ) {
        if (StringUtils.hasText(type)) {
            where.append(" AND LOWER(d.type) = LOWER(:type) ");
            params.addValue("type", type.trim());
        }
        if (StringUtils.hasText(author)) {
            where.append(" AND LOWER(d.author) LIKE LOWER(:authorLike) ");
            params.addValue("authorLike", "%" + author.trim() + "%");
        }
        if (status != null) {
            where.append(" AND d.statut = :statut ");
            params.addValue("statut", status.name());
        }
        if (fromDate != null) {
            where.append(" AND d.date_creation >= :fromDate ");
            params.addValue("fromDate", fromDate);
        }
        if (toDate != null) {
            where.append(" AND d.date_creation <= :toDate ");
            params.addValue("toDate", toDate);
        }
    }

    private static boolean isMissingFullTextIndex(DataAccessException ex) {
        String message = ex.getMostSpecificCause() != null ? ex.getMostSpecificCause().getMessage() : ex.getMessage();
        return message != null && message.contains("FULLTEXT");
    }

    private static FullTextMode resolveFullTextMode(String searchText) {
        if (!FullTextQueryBuilder.hasSearchableText(searchText)) {
            return FullTextMode.NONE;
        }
        if (FullTextQueryBuilder.toBooleanModeQuery(searchText) != null) {
            return FullTextMode.BOOLEAN;
        }
        return FullTextMode.NATURAL;
    }

    private static String fullTextParameter(FullTextMode mode, String searchText) {
        return switch (mode) {
            case BOOLEAN -> FullTextQueryBuilder.toBooleanModeQuery(searchText);
            case NATURAL -> FullTextQueryBuilder.toNaturalLanguageQuery(searchText);
            case NONE -> null;
        };
    }

    private static String againstClause(FullTextMode mode) {
        return switch (mode) {
            case BOOLEAN -> "IN BOOLEAN MODE";
            case NATURAL -> "IN NATURAL LANGUAGE MODE";
            case NONE -> "";
        };
    }

    private List<Document> loadDocumentsPreservingOrder(List<Long> ids) {
        if (ids.isEmpty()) {
            return List.of();
        }
        List<Document> found = entityManager.createQuery("select d from Document d where d.id in :ids", Document.class)
                .setParameter("ids", ids)
                .getResultList();
        Map<Long, Document> byId = found.stream().collect(Collectors.toMap(Document::getId, Function.identity()));
        return ids.stream().map(byId::get).filter(Objects::nonNull).toList();
    }

    private static String buildOrderClause(Pageable pageable, boolean useFullText) {
        if (pageable.getSort().isEmpty()) {
            if (useFullText) {
                return " ORDER BY rel DESC, d.date_creation DESC ";
            }
            return " ORDER BY d.date_creation DESC ";
        }
        List<String> fragments = new ArrayList<>();
        for (Sort.Order o : pageable.getSort()) {
            String fragment = toSqlOrderFragment(o, useFullText);
            if (fragment != null) {
                fragments.add(fragment);
            }
        }
        if (fragments.isEmpty()) {
            if (useFullText) {
                return " ORDER BY rel DESC, d.date_creation DESC ";
            }
            return " ORDER BY d.date_creation DESC ";
        }
        return " ORDER BY " + String.join(", ", fragments);
    }

    private static String toSqlOrderFragment(Sort.Order o, boolean useFullText) {
        String dir = o.getDirection() == Sort.Direction.DESC ? "DESC" : "ASC";
        return switch (o.getProperty()) {
            case "dateCreation" -> "d.date_creation " + dir;
            case "title" -> "d.title " + dir;
            case "author" -> "d.author " + dir;
            case "type" -> "d.type " + dir;
            case "statut" -> "d.statut " + dir;
            case "relevance", "score", "relevanceScore" -> useFullText ? ("rel " + dir) : null;
            default -> null;
        };
    }
}
