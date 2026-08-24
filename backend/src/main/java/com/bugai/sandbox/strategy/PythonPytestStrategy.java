package com.bugai.sandbox.strategy;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import org.springframework.stereotype.Component;

@Component
public class PythonPytestStrategy implements BuildTestStrategy {

    @Override
    public LanguageType getLanguage() {
        return LanguageType.PYTHON;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.hasLanguage(LanguageType.PYTHON);
    }

    @Override
    public String getDockerImage(ProjectProfile profile) {
        return "python:3.12";
    }

    @Override
    public String[] getTestCommand(ProjectProfile profile, String targetTest) {
        if (targetTest != null && !targetTest.isBlank()) {
            return new String[]{"pytest", targetTest};
        }
        return new String[]{"pytest"};
    }

    @Override
    public String getTestFileExtension() {
        return ".py";
    }
}
