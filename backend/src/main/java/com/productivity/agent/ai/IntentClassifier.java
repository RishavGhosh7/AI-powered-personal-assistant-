package com.productivity.agent.ai;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

@Component
public class IntentClassifier {

    private static final Logger log = LoggerFactory.getLogger(IntentClassifier.class);

    private static final String FALLBACK_INTENT = "query";
    private static final Pattern INTENT_PATTERN = Pattern.compile("intent\\s*:\\s*(\\w+)", Pattern.CASE_INSENSITIVE);

    private final OllamaClient ollamaClient;
    private final PromptTemplates promptTemplates;

    public IntentClassifier(OllamaClient ollamaClient, PromptTemplates promptTemplates) {
        this.ollamaClient = ollamaClient;
        this.promptTemplates = promptTemplates;
    }

    public String classify(String userMessage) {
        String prompt = promptTemplates.intentClassificationPrompt(userMessage);
        String response = ollamaClient.generate(prompt, false, 0);
        return parseIntent(response);
    }

    private String parseIntent(String response) {
        if (response == null || response.isBlank()) {
            return FALLBACK_INTENT;
        }
        java.util.regex.Matcher m = INTENT_PATTERN.matcher(response);
        if (m.find()) {
            String intent = m.group(1).toLowerCase(Locale.ROOT).replace("-", "_");
            if (List.of("create", "update", "delete", "query", "plan", "log_study").contains(intent)) {
                return intent;
            }
        }
        return FALLBACK_INTENT;
    }
}
