package sheep.api.core;

import org.junit.jupiter.api.Test;
import sheep.api.event.AiDecisionEvent;
import sheep.api.event.WarDeclareEvent;
import sheep.api.rules.RuleEngine;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class RuleEngineTest {
    @Test
    void conditionsUseEventGettersAndOperators() {
        AiDecisionEvent e = new AiDecisionEvent(5, "recruit_army", null);
        Map<String, Object> when = new LinkedHashMap<String, Object>();
        when.put("decision", "recruit_army");
        when.put("civId", 5);
        assertTrue(RuleEngine.matches(when, e));
        when.put("decision", Arrays.asList("build_invest", "move_units"));
        assertFalse(RuleEngine.matches(when, e));
        Map<String, Object> range = new LinkedHashMap<String, Object>();
        Map<String, Object> ops = new LinkedHashMap<String, Object>();
        ops.put("gte", 5);
        ops.put("lt", 10);
        range.put("civId", ops);
        assertTrue(RuleEngine.matches(range, e));
        Map<String, Object> contains = new LinkedHashMap<String, Object>();
        Map<String, Object> c = new LinkedHashMap<String, Object>();
        c.put("contains", "recruit");
        contains.put("decision", c);
        assertTrue(RuleEngine.matches(contains, e));
        // cancellable events expose getters too
        WarDeclareEvent war = new WarDeclareEvent(2, 3);
        Map<String, Object> w = new LinkedHashMap<String, Object>();
        w.put("attackerCivId", 2);
        assertTrue(RuleEngine.matches(w, war));
        w.put("defenderCivId", 4);
        assertFalse(RuleEngine.matches(w, war));
    }
}
