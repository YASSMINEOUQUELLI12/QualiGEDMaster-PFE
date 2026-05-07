package com.qualiged.document.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class DocumentCreateRequest {
    @NotBlank
    private String title;
    @NotBlank
    private String type;
    @NotBlank
    private String author;
}
