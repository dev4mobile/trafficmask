package ai.servicewall.trafficmask;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Ordered key rules. The first rule that matches wins; exclusions come before all other rules. */
final class RuleSet {

    static final class Rule {
        final KeyMatcher matcher;
        final FieldAction action;

        Rule(KeyMatcher matcher, FieldAction action) {
            this.matcher = matcher;
            this.action = action;
        }
    }

    private final Rule[] rules;

    RuleSet(List<Rule> rules) {
        this.rules = rules.toArray(new Rule[0]);
    }

    /** @param path raw keys from the root to the field; the last element is the field key */
    FieldAction resolve(List<String> path) {
        if (rules.length == 0 || path.isEmpty()) {
            return FieldAction.DETECT;
        }
        String key = KeyMatcher.normalize(path.get(path.size() - 1));
        for (Rule rule : rules) {
            if (rule.matcher.matches(path, key)) {
                return rule.action;
            }
        }
        return FieldAction.DETECT;
    }

    FieldAction resolve(String key) {
        return resolve(Collections.singletonList(key));
    }

    /** Resolves a key under a parent path without changing the parent list. */
    FieldAction resolveChild(List<String> parent, String key) {
        if (parent.isEmpty()) {
            return resolve(key);
        }
        List<String> path = new ArrayList<>(parent.size() + 1);
        path.addAll(parent);
        path.add(key);
        return resolve(path);
    }
}
