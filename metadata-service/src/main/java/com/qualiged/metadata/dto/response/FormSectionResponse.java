package com.qualiged.metadata.dto.response;

import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class FormSectionResponse {

    private Long id;
    private String sectionName;
    private String label;
    private String description;
    private String icon;
    private Integer displayOrder;
    private Boolean collapsible;
    private Boolean collapsed;
}
