package com.bugai.sandbox.strategy;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;
import org.springframework.stereotype.Component;

@Component
public class JavaMavenStrategy implements BuildTestStrategy {

    @Override
    public LanguageType getLanguage() {
        return LanguageType.JAVA;
    }

    @Override
    public boolean supports(ProjectProfile profile) {
        return profile != null && profile.getPrimaryLanguage() == LanguageType.JAVA;
    }

    @Override
    public String getDockerImage(ProjectProfile profile) {
        return "maven:3.9-eclipse-temurin-21";
    }

    @Override
    public String[] getTestCommand(ProjectProfile profile, String targetTest) {
        if (targetTest != null && !targetTest.isBlank()) {
            return new String[]{"mvn", "test", "-Dtest=" + targetTest};
        }
        return new String[]{"mvn", "test"};
    }

    @Override
    public String getTestFileExtension() {
        return ".java";
    }
}
