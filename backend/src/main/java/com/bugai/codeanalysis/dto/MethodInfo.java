package com.bugai.codeanalysis.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class MethodInfo {
    private String name;
    private String returnType;
    private List<String> parameters;
    private int startLine;
    private int endLine;
    private String body;

    public static MethodInfo of(String name, String returnType, List<String> parameters, int startLine, int endLine, String body) {
        MethodInfo m = new MethodInfo();
        m.setName(name);
        m.setReturnType(returnType);
        m.setParameters(parameters);
        m.setStartLine(startLine);
        m.setEndLine(endLine);
        m.setBody(body);
        return m;
    }
}
