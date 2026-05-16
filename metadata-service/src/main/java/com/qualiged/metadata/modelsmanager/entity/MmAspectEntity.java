package com.qualiged.metadata.modelsmanager.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_aspects")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmAspectEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "model_id", nullable = false)
    private Long modelId;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, length = 128)
    private String code;

    @Column(length = 2000)
    private String description;
}
