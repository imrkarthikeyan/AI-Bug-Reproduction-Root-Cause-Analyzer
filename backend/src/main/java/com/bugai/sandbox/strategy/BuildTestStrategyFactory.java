package com.bugai.sandbox.strategy;

import com.bugai.codeanalysis.model.ProjectProfile;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class BuildTestStrategyFactory {

    private final List<BuildTestStrategy> strategies;
    private final JavaMavenStrategy defaultJavaStrategy;

    public BuildTestStrategyFactory(List<BuildTestStrategy> strategies, JavaMavenStrategy defaultJavaStrategy) {
        this.strategies = strategies;
        this.defaultJavaStrategy = defaultJavaStrategy;
    }

    public BuildTestStrategy getStrategy(ProjectProfile profile) {
        if (profile == null) return defaultJavaStrategy;

        if (profile.getPrimaryLanguage() != null) {
            for (BuildTestStrategy strategy : strategies) {
                if (strategy.getLanguage() == profile.getPrimaryLanguage()) {
                    return strategy;
                }
            }
        }

        for (BuildTestStrategy strategy : strategies) {
            if (strategy.supports(profile)) {
                return strategy;
            }
        }
        return defaultJavaStrategy;
    }
}
