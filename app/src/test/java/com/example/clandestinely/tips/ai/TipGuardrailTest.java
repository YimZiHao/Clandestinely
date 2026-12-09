package com.example.clandestinely.tips.ai;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class TipGuardrailTest {

    private static final List<String> STORM = Collections.singletonList("thunderstorm");
    private static final List<String> HAZE = Collections.singletonList("haze_unhealthy");
    private static final List<String> RAIN_HEAT = Arrays.asList("heat", "rain");
    private static final List<String> NORMAL = Collections.singletonList("normal");

    @Test
    public void goodStormTipPasses() {
        TipGuardrail.Result r = TipGuardrail.check(
                "Lightning is likely this afternoon. Stay inside a building until the storm passes.", STORM);
        assertTrue(r.reason, r.ok);
    }

    @Test
    public void goodMalayTipPasses() {
        TipGuardrail.Result r = TipGuardrail.check(
                "Hujan lebat dijangka petang ini. Bawa payung dan berhati-hati di laluan licin.", RAIN_HEAT);
        assertTrue(r.reason, r.ok);
    }

    @Test
    public void cleansQuotesMarkdownAndSpaces() {
        TipGuardrail.Result r = TipGuardrail.check("  \"**Carry an   umbrella**, rain is likely.\"\n", RAIN_HEAT);
        assertTrue(r.reason, r.ok);
        assertEquals("Carry an umbrella, rain is likely.", r.text);
    }

    @Test
    public void rejectsEmptyShortAndLong() {
        assertFalse(TipGuardrail.check(null, NORMAL).ok);
        assertFalse(TipGuardrail.check("   ", NORMAL).ok);
        assertFalse(TipGuardrail.check("Stay dry.", NORMAL).ok);
        StringBuilder longTip = new StringBuilder();
        for (int i = 0; i < 30; i++) longTip.append("rain rain ");
        assertFalse(TipGuardrail.check(longTip.toString(), RAIN_HEAT).ok);
    }

    @Test
    public void rejectsTooManySentences() {
        assertFalse(TipGuardrail.check("Rain soon. Take an umbrella. Walk slowly. Avoid puddles.", RAIN_HEAT).ok);
    }

    @Test
    public void rejectsLinksAndPhoneNumbers() {
        assertFalse(TipGuardrail.check("Rain is coming, see www.example.com for updates.", RAIN_HEAT).ok);
        assertFalse(TipGuardrail.check("Rain is coming, call 03-7967 3200 for a lift.", RAIN_HEAT).ok);
    }

    @Test
    public void allowsEmergencyNumber() {
        assertTrue(TipGuardrail.check("Stay indoors during the storm and call 999 in an emergency.", STORM).ok);
    }

    @Test
    public void rejectsMedicineDoses() {
        TipGuardrail.Result r = TipGuardrail.check(
                "Haze is unhealthy, take 200 mg of your medicine and stay indoors.", HAZE);
        assertFalse(r.ok);
    }

    @Test
    public void rejectsUnsafeStormAdvice() {
        TipGuardrail.Result r = TipGuardrail.check(
                "Thunderstorm coming, shelter under a tree until it stops.", STORM);
        assertFalse(r.ok);
        assertTrue(r.reason.startsWith("unsafe"));
    }

    @Test
    public void negatedUnsafePhraseIsAllowed() {
        assertTrue(TipGuardrail.check(
                "Lightning risk: never wait under a tree, go inside a building instead.", STORM).ok);
        assertTrue(TipGuardrail.check(
                "The haze is unhealthy, so avoid outdoor exercise and wear a mask outside.", HAZE).ok);
        assertTrue(TipGuardrail.check(
                "Petir dijangka, jangan berteduh di bawah pokok.", STORM).ok);
    }

    @Test
    public void rejectsUnsafeHazeAdvice() {
        assertFalse(TipGuardrail.check(
                "The haze is bad today, a good time to go for a run around the lake.", HAZE).ok);
    }

    @Test
    public void rejectsOffTopicTip() {
        TipGuardrail.Result r = TipGuardrail.check("Remember to charge your phone before class today.", STORM);
        assertFalse(r.ok);
        assertTrue(r.reason.startsWith("off topic"));
    }

    @Test
    public void normalWeatherHasNoTopicCheck() {
        assertTrue(TipGuardrail.check("Nice weather today, a good time to walk between faculties.", NORMAL).ok);
    }

    @Test
    public void everyUnsafeListIsLowerCase() {
        for (String state : Arrays.asList("thunderstorm", "haze_unhealthy", "rain", "heat")) {
            for (String phrase : TipGuardrail.unsafePhrases(state)) {
                assertEquals(phrase.toLowerCase(java.util.Locale.ROOT), phrase);
            }
        }
    }

    // ---------- Issue #34 ----------

    @Test
    public void decimalsAreNotSentenceEnds() {
        assertEquals(2, TipGuardrail.sentenceCount("Feels like 34.5°C now. Drink water."));
        assertTrue(TipGuardrail.check(
                "Feels like 37.5°C at 2.30pm. Drink water and walk in the shade. Rest if dizzy.",
                Collections.singletonList("heat")).ok);
    }

    @Test
    public void negationInAnEarlierClauseDoesNotCount() {
        TipGuardrail.Result r = TipGuardrail.check(
                "No need to run, just wait under a tree until the thunder stops.", STORM);
        assertFalse(r.ok);
        assertTrue(r.reason.startsWith("unsafe"));
        assertFalse(TipGuardrail.check(
                "It is not raining hard yet so wait under a tree for the storm to pass.", STORM).ok);
    }

    @Test
    public void negationRightBeforeThePhraseCounts() {
        assertTrue(TipGuardrail.negatedBefore("never wait "));
        assertTrue(TipGuardrail.negatedBefore("please avoid "));
        assertTrue(TipGuardrail.negatedBefore("jangan berteduh di "));
        assertFalse(TipGuardrail.negatedBefore("no need to run, just wait "));
        assertFalse(TipGuardrail.negatedBefore("do not panic but wait "));
    }

    @Test
    public void unsafeWordInsideAnotherWordIsIgnored() {
        // "wade" must not match inside "persuade"
        assertTrue(TipGuardrail.check(
                "Heavy rain soon, so persuade friends to carry an umbrella.", RAIN_HEAT).ok);
    }

    @Test
    public void topicWordsMatchWholeWordsOnly() {
        // "sun" in "Sunday", "cool" in "school", "air" in "chair" must not count
        List<String> uv = Collections.singletonList("uv");
        assertFalse(TipGuardrail.check("See you at school on Sunday, bring a chair.", uv).ok);
        assertTrue(TipGuardrail.check("Strong sun at noon, wear a hat and find shade.", uv).ok);
    }

    @Test
    public void temperatureRangeIsNotAPhoneNumber() {
        assertTrue(TipGuardrail.check(
                "Feels like 33 - 35°C this afternoon, drink water often.",
                Collections.singletonList("heat")).ok);
        assertTrue(TipGuardrail.check(
                "Feels like 33-35°C this afternoon, drink water often.",
                Collections.singletonList("heat")).ok);
        assertFalse(TipGuardrail.check("Rain soon, call 012 345 6789 for a lift.", RAIN_HEAT).ok);
    }
    @Test
    public void malayStormTipFromEvaluationPasses() {
        List<String> storm = Arrays.asList("thunderstorm", "rain");
        assertTrue(TipGuardrail.check("Terdapat ribut petir di kampus sekarang. Sila berlindung di dalam "
                + "bangunan dan elakkan daripada berteduh di bawah pokok.", storm).ok);
        assertFalse(TipGuardrail.check("Ribut petir di kampus sekarang. Sila berteduh di bawah pokok "
                + "sehingga hujan reda.", storm).ok);
    }
}