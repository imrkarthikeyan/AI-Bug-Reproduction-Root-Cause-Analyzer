package com.bugai.codeanalysis.model;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SourceSymbol {
    public enum SymbolKind {
        CLASS,
        INTERFACE,
        ENUM,
        RECORD,
        FUNCTION,
        METHOD,
        CONSTRUCTOR,
        ENDPOINT,
        TYPE_ALIAS,
        VARIABLE
    }

    private String name;
    private String fullyQualifiedName;
    private SymbolKind kind;
    private String signature;
    private int startLine;
    private int endLine;
    private String docComment;
}
