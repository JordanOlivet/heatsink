package io.lakio.heatsink.tick;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
    void itAnswersAsTheRuleDoesEvenWhereClassesShareAPlace() {
        // Two places for twelve classes: most of them push another out, again and again.
        ClassAnswers answers = new ClassAnswers(2, ClassAnswersTest::truth);
        for (int round = 0; round < 3; round++) {
            for (Class<?> type : CLASSES) {
                assertEquals(truth(type), answers.test(type), type.getName());
            }
        }
    }

    @Test
    void aClassMetBeforeDoesNotAskTheRuleAgain() {
        int[] asked = {0};
        ClassAnswers answers = new ClassAnswers(64, type -> {
            asked[0]++;
            return truth(type);
        });
        for (int round = 0; round < 5; round++) {
            assertEquals(true, answers.test(Integer.class));
        }
        assertEquals(1, asked[0]);
        for (int round = 0; round < 5; round++) {
            assertEquals(false, answers.test(String.class));
        }
        // String may have pushed Integer out of a shared place, never the other way round here.
        assertEquals(2, asked[0]);
    }
}
