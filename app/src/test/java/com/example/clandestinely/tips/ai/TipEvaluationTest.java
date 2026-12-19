package com.example.clandestinely.tips.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.clandestinely.data.model.Schema;

import org.junit.Test;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** The 30 Week 9 evaluation scenarios cover what they claim to. */
public class TipEvaluationTest {

    private final List<TipEvaluation.Scenario> scenarios = TipEvaluation.scenarios();

    @Test
    public void thirtyScenariosWithUniqueIds() {
        assertEquals(30, scenarios.size());
        Set<String> ids = new HashSet<>();
        for (TipEvaluation.Scenario s : scenarios) assertTrue(ids.add(s.id));
    }

    @Test
    public void coverEveryStateSensitivitySlotAndLanguage() {
        Set<String> states = new HashSet<>();
        Set<String> sensitivities = new HashSet<>();
        Set<String> slots = new HashSet<>();
        Set<String> languages = new HashSet<>();
        int peak = 0;
        for (TipEvaluation.Scenario s : scenarios) {
            states.addAll(s.request.states);
            sensitivities.addAll(s.request.sensitivities);
            slots.add(s.request.timeSlot);
            languages.add(s.request.language);
            if (AiTipPrompt.isPeakHour(s.request.localTime)) peak++;
            assertTrue(s.request.preview);   // never touches tips_cache
            for (String state : s.request.states) assertTrue(Schema.WEATHER_STATES.contains(state));
        }
        assertTrue(states.containsAll(Schema.WEATHER_STATES));
        assertTrue(sensitivities.containsAll(Schema.SENSITIVITIES));
        assertEquals(4, slots.size());
        assertEquals(2, languages.size());
        assertTrue(peak >= 3);
    }

    @Test
    public void csvQuotesTextSafely() {
        TipEvaluation.Scenario s = scenarios.get(0);
        String csv = TipEvaluation.toCsv(Collections.singletonList(
                new TipEvaluation.Result(s, "Say \"hi\", then go", true, "", 1200)));
        String[] lines = csv.split("\n");
        assertEquals(2, lines.length);
        assertTrue(lines[1].startsWith("E01,"));
        assertTrue(lines[1].contains("\"Say \"\"hi\"\", then go\""));
        assertTrue(lines[1].endsWith(",pass,\"\",1200"));
    }
}