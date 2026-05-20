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
 * Aspect entity - represents a reusable set of metadata fields
 * Similar to Alfresco Aspect
 */
@Entity
@Table(name = "aspects", indexes = {
    @Index(name = "idx_aspect_name", columnList = "technicalName"),
    @Index(name = "idx_aspect_status", columnList = "status")
})
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Aspect {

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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "model_id", nullable = false)
    private MetadataModel model;

    @OneToMany(mappedBy = "aspect", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<AspectField> aspectFields = new ArrayList<>();

    @OneToMany(mappedBy = "aspect", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ContentTypeAspect> contentTypeAspects = new ArrayList<>();

    @CreatedDate
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @LastModifiedDate
    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @Column(nullable = false)
    private String createdBy;
}
