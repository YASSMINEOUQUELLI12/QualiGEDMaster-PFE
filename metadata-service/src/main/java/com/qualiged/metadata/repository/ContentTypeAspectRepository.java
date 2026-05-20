package com.qualiged.metadata.repository;

import com.qualiged.metadata.entity.ContentTypeAspect;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ContentTypeAspectRepository extends JpaRepository<ContentTypeAspect, Long> {

    @Query("SELECT cta FROM ContentTypeAspect cta JOIN FETCH cta.aspect WHERE cta.contentType.id = :contentTypeId")
    List<ContentTypeAspect> findByContentTypeId(@Param("contentTypeId") Long contentTypeId);

    List<ContentTypeAspect> findByAspectId(Long aspectId);

    @Query("SELECT cta FROM ContentTypeAspect cta WHERE cta.contentType.technicalName = :contentTypeName")
    List<ContentTypeAspect> findByContentTypeTechnicalName(@Param("contentTypeName") String contentTypeName);

    Optional<ContentTypeAspect> findByContentTypeIdAndAspectId(Long contentTypeId, Long aspectId);

    void deleteByContentTypeIdAndAspectId(Long contentTypeId, Long aspectId);
}
