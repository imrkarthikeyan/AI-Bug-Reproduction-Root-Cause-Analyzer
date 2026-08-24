package com.bugai.sandbox.strategy;

import com.bugai.codeanalysis.model.LanguageType;
import com.bugai.codeanalysis.model.ProjectProfile;

public interface BuildTestStrategy {
    LanguageType getLanguage();
    boolean supports(ProjectProfile profile);
    String getDockerImage(ProjectProfile profile);
    String[] getTestCommand(ProjectProfile profile, String targetTest);
    String getTestFileExtension();
}
