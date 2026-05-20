package com.qualiged.metadata.modelsmanager.dto;

import lombok.*;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MmDocumentTypeResponse {
    private Long id;
    private Long modelId;
    private String name;
    private String code;
    private Long parentTypeId;
    private String description;
    private Boolean creatable;
    private Boolean archiveable;
    private Boolean versionable;
}
