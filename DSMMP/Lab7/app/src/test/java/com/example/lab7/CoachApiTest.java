package com.example.lab7;

import org.junit.Test;
import static org.junit.Assert.*;

public class CoachApiTest {
    @Test public void readsPlanAndPlainText() throws Exception {
        var plan = CoachApi.parse("{\"answer\":\"Снизьте нагрузку\",\"nextTitle\":\" Жим \",\"nextMinutes\":30}");
        assertEquals("Жим", plan.nextTitle);
        assertEquals(30, plan.nextMinutes);
        assertEquals("Удерживайте нейтральное положение спины", CoachApi.parse("Удерживайте нейтральное положение спины").answer);
    }

    @Test public void unsafeOrInvalidDurationIsDiscarded() throws Exception {
        var reply = CoachApi.parse("{\"answer\":\"Снизьте нагрузку\",\"nextTitle\":\"Жим\",\"nextMinutes\":1000}");
        assertNull(reply.nextTitle);
        assertEquals(0, reply.nextMinutes);
        assertTrue(CoachApi.httpError(402).contains("оплату"));
        assertTrue(CoachApi.httpError(429).contains("Лимит"));
    }

    @Test(expected = CoachApi.Failure.class)
    public void emptyAnswerIsAnError() throws Exception { CoachApi.parse(" "); }

    @Test(expected = CoachApi.Failure.class)
    public void brokenJsonIsAnError() throws Exception { CoachApi.parse("{\"answer\":"); }
}
