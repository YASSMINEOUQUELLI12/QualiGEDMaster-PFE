package com.qualiged.metadata.entity.enums;

/**
 * Field data types supported by the metadata system
 */
public enum FieldDataType {
    TEXT("Text"),
    TEXTAREA("Multi-line Text"),
    NUMBER("Number"),
    BOOLEAN("Boolean"),
    DATE("Date"),
    DATETIME("Date & Time"),
    EMAIL("Email"),
    PHONE("Phone"),
    URL("URL"),
    SELECT("Single Select"),
    MULTISELECT("Multiple Select"),
    USER("User Reference"),
    GROUP("Group Reference"),
    FILE("File Attachment"),
    JSON("JSON Object"),
    TAG("Tags");

    private final String label;

    FieldDataType(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
