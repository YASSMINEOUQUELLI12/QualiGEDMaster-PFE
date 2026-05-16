package com.qualiged.metadata.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Join table for Content Type and Aspect many-to-many relationship
 */
@Entity
@Table(name = "content_type_aspects", indexes = {
    @Index(name = "idx_ct_aspect_content_type", columnList = "contentType_id"),
    @Index(name = "idx_ct_aspect_aspect", columnList = "aspect_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ContentTypeAspect {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contentType_id", nullable = false)
    private ContentType contentType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "aspect_id", nullable = false)
    private Aspect aspect;

    @Column
    private Integer displayOrder;

    @Column(nullable = false)
    @Builder.Default
    private Boolean required = false;
}
