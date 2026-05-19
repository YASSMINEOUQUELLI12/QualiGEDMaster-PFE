package com.qualiged.document.repository;

import com.qualiged.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long>, DocumentRepositoryCustom {
    List<Document> findByUserId(Long userId);

    @Query("select d from Document d where d.id = :id and (d.userId = :userId or d.userId is null)")
    Optional<Document> findAccessibleById(Long id, Long userId);

    List<Document> findByUserIdAndTitleContainingIgnoreCase(Long userId, String title);

    List<Document> findByUserIdAndTypeIgnoreCase(Long userId, String type);
}
