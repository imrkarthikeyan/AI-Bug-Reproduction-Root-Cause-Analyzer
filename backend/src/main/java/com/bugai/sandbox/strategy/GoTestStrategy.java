package com.bugai.sandbox.strategy;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import org.springframework.stereotype.Component;

@Component
public class GoTestStrategy implements BuildTestStrategy {

    @Override
    public LanguageType getLanguage() {
        return LanguageType.GO;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.GO);
    }

    @Override
    public String getDockerImage(ProjectProfile profile) {
        return "golang:1.24";
    }

    @Override
    public String[] getTestCommand(ProjectProfile profile, String targetTest) {
        if (targetTest != null && !targetTest.isBlank()) {
            return new String[]{"go", "test", "-v", "-run", targetTest, "./..."};
        }
        return new String[]{"go", "test", "./..."};
    }

    @Override
    public String getTestFileExtension() {
        return ".go";
    }
}
