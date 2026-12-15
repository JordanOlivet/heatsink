package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ClassAnswersTest {

    private static final List<Class<?>> CLASSES = List.of(String.class, Integer.class, Long.class, List.class, Map.class,
            ArrayList.class, HashMap.class, Object.class, Thread.class, Runnable.class, Number.class, Character.class);

    private static boolean truth(Class<?> type) {
        return Number.class.isAssignableFrom(type) || type.isInterface();
    }

    @Test
    void aClassNeverMetIsUnknown() {
        assertEquals(ClassAnswers.UNKNOWN, new ClassAnswers(64).known(String.class));
    }

    @Test
    void aKeptAnswerIsReadBack() {
        ClassAnswers answers = new ClassAnswers(64);
        answers.keep(Integer.class, true);
        answers.keep(String.class, false);

        assertEquals(ClassAnswers.YES, answers.known(Integer.class));
        assertEquals(ClassAnswers.NO, answers.known(String.class));
    }

    @Test
    void aClassPushedOutOfASharedPlaceIsUnknownNeverWrong() {
        // Two places for twelve classes: most of them push another out, again and again.
        ClassAnswers answers = new ClassAnswers(2);
        for (int round = 0; round < 3; round++) {
            for (Class<?> type : CLASSES) {
                int before = answers.known(type);
                assertTrue(before == ClassAnswers.UNKNOWN || before == (truth(type) ? ClassAnswers.YES : ClassAnswers.NO), type.getName());
                answers.keep(type, truth(type));
                assertEquals(truth(type) ? ClassAnswers.YES : ClassAnswers.NO, answers.known(type), type.getName());
            }
        }
    }
}
