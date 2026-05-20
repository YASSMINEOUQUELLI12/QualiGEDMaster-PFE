package com.qualiged.metadata.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Form Section entity - represents a section/tab in a dynamic form
 */
@Entity
@Table(name = "form_sections", indexes = {
    @Index(name = "idx_form_section_content_type", columnList = "contentType_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FormSection {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String sectionName;

    @Column(nullable = false, length = 200)
    private String label;

    @Column
    private String description;

    @Column
    private String icon;

    @Column
    private Integer displayOrder;

    @Column(nullable = false)
    @Builder.Default
    private Boolean collapsible = true;

    @Column(nullable = false)
    @Builder.Default
    private Boolean collapsed = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contentType_id", nullable = false)
    private ContentType contentType;
}
