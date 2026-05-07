package com.qualiged.document.repository;

import com.qualiged.document.entity.Document;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByUserId(Long userId);

    Optional<Document> findByIdAndUserId(Long id, Long userId);

    List<Document> findByUserIdAndTitleContainingIgnoreCase(Long userId, String title);

    List<Document> findByUserIdAndTypeIgnoreCase(Long userId, String type);

    @Query("select d from Document d where d.userId = :userId and " +
            "(:title is null or lower(d.title) like lower(concat('%', :title, '%'))) and " +
            "(:type is null or lower(d.type) = lower(:type))")
    List<Document> search(Long userId, String title, String type);
}
