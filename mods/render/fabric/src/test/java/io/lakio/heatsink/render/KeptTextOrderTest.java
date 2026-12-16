package io.lakio.heatsink.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class KeptTextOrderTest {

    /** Each element's text is its translation, through a dictionary that stands for the game's language. */
    private static final class Translated extends KeptTextOrder<String> {
        Map<String, String> language = Map.of();
        boolean onKeepingThread = true;
        final List<String> made = new ArrayList<>();

        @Override
        protected boolean onKeepingThread() {
            return onKeepingThread;
        }

        @Override
        protected Object stamp() {
            return language;
        }

        @Override
        protected String text(String id) {
            made.add(id);
            return language.getOrDefault(id, id);
        }
    }

    // Atmosfera's order is Comparator.comparing(translation): both maps must find the same entries in the same order.
    @Test
    void ordersAsTheComparisonOfTheTextsDoes() {
        Random random = new Random(42);
        Translated kept = new Translated();
        kept.language = Map.of("atmosfera:forest", "zz forest", "atmosfera:cave", "atmosfera:cave_2", "atmosfera:sea", "");
        Comparator<String> original = Comparator.comparing(id -> kept.language.getOrDefault(id, id));
        List<String> ids = new ArrayList<>(List.of("atmosfera:forest", "atmosfera:cave", "atmosfera:sea", "atmosfera:cave_2"));
        for (int index = 0; index < 40; index++) {
            ids.add("atmosfera:" + Integer.toString(random.nextInt(1000), 36));
        }

        for (String first : ids) {
            for (String second : ids) {
                assertEquals(Integer.signum(original.compare(first, second)), Integer.signum(kept.compare(first, second)),
                        first + " against " + second);
            }
        }
    }

    @Test
    void eachTextIsMadeOnceForTheSameLanguage() {
        Translated kept = new Translated();
        TreeMap<String, Integer> volumes = new TreeMap<>(kept);
        List<String> ids = List.of("atmosfera:forest", "atmosfera:cave", "atmosfera:sea", "atmosfera:wind", "atmosfera:rain");
        for (String id : ids) {
            volumes.put(id, 100);
        }

        for (int tick = 0; tick < 3; tick++) {
            volumes.get("atmosfera:sea");
            volumes.get("atmosfera:rain");
            volumes.get("atmosfera:thunder");
        }

        assertEquals(6, kept.made.size(), kept.made.toString());
        assertEquals(6, kept.made.stream().distinct().count(), kept.made.toString());
    }

    // The language manager loads another language at each reload: an equal one is still another object.
    @Test
    void anotherLanguageMakesTheTextsAgain() {
        Translated kept = new Translated();
        kept.language = new TreeMap<>(Map.of("atmosfera:sea", "mer"));
        kept.compare("atmosfera:sea", "atmosfera:wind");
        kept.language = new TreeMap<>(Map.of("atmosfera:sea", "mer"));
        kept.made.clear();

        kept.compare("atmosfera:sea", "atmosfera:wind");

        assertEquals(List.of("atmosfera:sea", "atmosfera:wind"), kept.made);
    }

    @Test
    void offTheKeepingThreadEachTextIsMadeAgain() {
        Translated kept = new Translated();
        kept.onKeepingThread = false;

        kept.compare("atmosfera:sea", "atmosfera:wind");
        kept.compare("atmosfera:sea", "atmosfera:wind");

        assertEquals(List.of("atmosfera:sea", "atmosfera:wind", "atmosfera:sea", "atmosfera:wind"), kept.made);
    }
}
