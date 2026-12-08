package com.example.lab7;

import org.junit.Test;
import static org.junit.Assert.assertEquals;

public class CoachContextTest {
    @Test public void withoutContextOnlySendsSystemPromptAndCurrentQuestion() {
        var messages = TrainingModel.messagesFor(null, "Как размяться?", false, false);

        assertEquals(2, messages.size());
        assertEquals("system", messages.get(0).role);
        assertEquals("user", messages.get(1).role);
        assertEquals("Как размяться?", messages.get(1).content);
    }
}
