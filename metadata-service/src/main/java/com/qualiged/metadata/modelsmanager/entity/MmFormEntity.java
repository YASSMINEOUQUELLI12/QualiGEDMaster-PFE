package com.qualiged.metadata.modelsmanager.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "mm_forms")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmFormEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "type_id", nullable = false)
    private Long typeId;

    /** JSON: tabs, sections, field bindings */
    @Column(name = "json_config", nullable = false, columnDefinition = "LONGTEXT")
    private String jsonConfig;
}
