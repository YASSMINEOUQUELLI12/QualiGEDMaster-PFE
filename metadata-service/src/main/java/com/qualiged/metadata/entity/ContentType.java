package com.qualiged.metadata.entity;

import com.qualiged.metadata.entity.enums.Status;
import jakarta.persistence.*;
import lombok.*;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Content Type entity - represents a document type with its metadata structure
 */
@Entity
@Table(name = "content_types", indexes = {
    @Index(name = "idx_content_type_name", columnList = "technicalName"),
    @Index(name = "idx_content_type_status", columnList = "status")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContentType {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String technicalName;

    @Column(nullable = false, length = 200)
    private String displayName;

    @Column(length = 500)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    @Builder.Default
    private Status status = Status.DRAFT;

    @Column(nullable = false)
    @Builder.Default
    private Boolean isActive = true;

    @Column
    private String icon;

    @Column
    private String color;

    @Column
    private Integer displayOrder;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parent_type_id")
    private ContentType parentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private MetadataModel model;

    @OneToMany(mappedBy = "contentType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<MetadataField> fields = new ArrayList<>();

    @OneToMany(mappedBy = "contentType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ContentTypeAspect> contentTypeAspects = new ArrayList<>();

    @OneToMany(mappedBy = "contentType", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<FormSection> formSections = new ArrayList<>();

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private String createdBy;
}
