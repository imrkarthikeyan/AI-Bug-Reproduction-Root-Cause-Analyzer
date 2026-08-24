package com.bugai.sandbox.strategy;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import org.springframework.stereotype.Component;

@Component
public class JavaScriptNpmStrategy implements BuildTestStrategy {

    @Override
    public LanguageType getLanguage() {
        return LanguageType.JAVASCRIPT;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && (profile.hasLanguage(LanguageType.JAVASCRIPT) || profile.hasLanguage(LanguageType.TYPESCRIPT));
    }

    @Override
    public String getDockerImage(ProjectProfile profile) {
        return "node:22";
    }

    @Override
    public String[] getTestCommand(ProjectProfile profile, String targetTest) {
        if (targetTest != null && !targetTest.isBlank()) {
            return new String[]{"npm", "test", "--", targetTest};
        }
        return new String[]{"npm", "test"};
    }

    @Override
    public String getTestFileExtension() {
        return ".js";
    }
}
