package com.qualiged.metadata.entity;

import jakarta.persistence.*;
import lombok.*;

/**
 * Form Template entity - predefined form configurations
 */
@Entity
@Table(name = "form_templates", indexes = {
    @Index(name = "idx_form_template_name", columnList = "templateName"),
    @Index(name = "idx_form_template_content_type", columnList = "contentType_id")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FormTemplate {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String templateName;

    @Column(nullable = false, length = 200)
    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String configuration; // JSON configuration

    @Column(nullable = false)
    @Builder.Default
    private Boolean isDefault = false;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contentType_id")
    private ContentType contentType;

    @Column(nullable = false)
    private String createdBy;
}
