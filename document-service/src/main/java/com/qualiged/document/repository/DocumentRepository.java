package com.qualiged.document.repository;

import com.qualiged.document.entity.Document;
import com.qualiged.document.entity.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUserId(Long userId);

    @Query("select d from Document d where d.id = :id and (d.userId = :userId or d.userId is null)")
    Optional<Document> findAccessibleById(Long id, Long userId);

    List<Document> findByUserIdAndTitleContainingIgnoreCase(Long userId, String title);

    List<Document> findByUserIdAndTypeIgnoreCase(Long userId, String type);

    @Query("select d from Document d where (d.userId = :userId or d.userId is null) and " +
            "d.deleted = :deleted and " +
            "(:title is null or lower(d.title) like lower(concat('%', :title, '%'))) and " +
            "(:type is null or lower(d.type) = lower(:type)) and " +
            "(:author is null or lower(d.author) like lower(concat('%', :author, '%'))) and " +
            "(:status is null or d.statut = :status) and " +
            "(:fromDate is null or d.dateCreation >= :fromDate) and " +
            "(:toDate is null or d.dateCreation <= :toDate)")
    Page<Document> searchAccessible(
            Long userId,
            String title,
            String type,
            String author,
            DocumentStatus status,
            java.time.LocalDateTime fromDate,
            java.time.LocalDateTime toDate,
            boolean deleted,
            Pageable pageable
    );
}
