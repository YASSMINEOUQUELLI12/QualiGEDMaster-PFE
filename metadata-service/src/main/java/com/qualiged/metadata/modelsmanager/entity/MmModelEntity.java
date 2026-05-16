package com.qualiged.metadata.modelsmanager.entity;

import com.qualiged.metadata.modelsmanager.domain.MmModelStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "mm_models")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmModelEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true, length = 128)
    private String code;

    @Column(nullable = false, length = 128)
    private String namespace;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, length = 64)
    @Builder.Default
    private String version = "1.0";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    @Builder.Default
    private MmModelStatus status = MmModelStatus.DRAFT;

    @Column(nullable = false)
    @Builder.Default
    private Boolean active = true;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
