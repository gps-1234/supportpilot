package com.supportpilot.classifier;

import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Component
public class RuleClassifier {
    private static final Map<String, List<String>> INTENTS = new LinkedHashMap<>();
    static {
        INTENTS.put("refund", List.of("refund", "money back", "chargeback"));
        INTENTS.put("shipping", List.of("delivery", "shipping", "tracking", "arrived", "order"));
        INTENTS.put("billing", List.of("invoice", "charged", "payment", "billing"));
        INTENTS.put("technical", List.of("error", "bug", "crash", "not working", "login"));
        INTENTS.put("account", List.of("password", "account"));
    }
    private static final List<String> NEGATIVE =
            List.of("angry", "terrible", "worst", "unacceptable", "furious", "scam", "still waiting");
    private static final List<String> URGENT =
            List.of("urgent", "asap", "immediately", "fraud", "charged twice");

    public Events.Classification classify(String text) {
        String t = text.toLowerCase();
        String intent = INTENTS.entrySet().stream()
                .filter(e -> e.getValue().stream().anyMatch(t::contains))
                .map(Map.Entry::getKey).findFirst().orElse("other");
        String sentiment = NEGATIVE.stream().anyMatch(t::contains) ? "negative" : "neutral";
        String priority = sentiment.equals("negative") || URGENT.stream().anyMatch(t::contains)
                ? "high" : "normal";
        return new Events.Classification(intent, priority, sentiment);
    }
}