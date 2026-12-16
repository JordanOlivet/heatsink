package io.lakio.heatsink.tick;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Accessories' own slot check, reached by name once, when the class loads (ADR-007: no compile dependency;
 * ADR-019: nothing by name on a hot path), and the count of the emptyings of its cache, which every kept yes
 * holds (Heatsink R-23).
 */
public final class AccessoriesSlotsCheck {

    private static final Logger LOG = LoggerFactory.getLogger("Heatsink: Tick");

    /**
     * Set by the environment variable HEATSINK_TICK_VERIFY=1, for a game that proves the patch: each kept yes is
     * also asked of the mod. A constant, so a game without it pays nothing.
     */
    public static final boolean VERIFY = "1".equals(System.getenv("HEATSINK_TICK_VERIFY"));
    private static final AtomicLong COMPARED = new AtomicLong();
    private static final AtomicLong DIFFERENT = new AtomicLong();
    // Moved before and after the mod empties its cache: a yes the mod gave while another thread emptied it holds
    // the epoch of the first move, which the second makes stale.
    private static final AtomicInteger EPOCH = new AtomicInteger();
    /** (Object capability, Object holder) boolean: the mod's private isEntitySlotsValid. */
    private static final MethodHandle OWN;

    static {
        MethodHandle own = null;
        try {
            ClassLoader loader = AccessoriesSlotsCheck.class.getClassLoader();
            Class<?> capability = Class.forName("io.wispforest.accessories.impl.AccessoriesCapabilityImpl", false, loader);
            Class<?> holder = Class.forName("io.wispforest.accessories.impl.AccessoriesHolderImpl", false, loader);
            own = MethodHandles.privateLookupIn(capability, MethodHandles.lookup())
                    .findVirtual(capability, "isEntitySlotsValid", MethodType.methodType(boolean.class, holder))
                    .asType(MethodType.methodType(boolean.class, Object.class, Object.class));
        } catch (ReflectiveOperationException | RuntimeException | LinkageError error) {
            LOG.error("cannot reach Accessories' own slot check, though its shape fits: the game stops at the first check of"
                    + " an entity's accessories", error);
        }
        OWN = own;
    }

    private AccessoriesSlotsCheck() {
    }

    /** The emptyings of the mod's cache counted so far, each counted twice. */
    public static int epoch() {
        return EPOCH.get();
    }

    /** Counts one move of an emptying of the mod's cache. */
    public static void cleared() {
        EPOCH.incrementAndGet();
    }

    /** The mod's own answer for that capability and holder. */
    public static boolean own(Object capability, Object holder) {
        if (OWN == null) {
            throw new IllegalStateException("Accessories' slot check has the shape the patch was written against but could"
                    + " not be reached: report this to Heatsink; without Heatsink: Tick the game runs as it did");
        }
        try {
            return (boolean) OWN.invokeExact(capability, holder);
        } catch (RuntimeException | Error thrown) {
            throw thrown;
        } catch (Throwable impossible) {
            throw new IllegalStateException("Accessories' slot check declares no checked exception", impossible);
        }
    }

    /** Counts one kept yes against the mod's own answer, and says so: the first differences, then a count now and then. */
    public static void compare(boolean own) {
        long compared = COMPARED.incrementAndGet();
        if (!own && DIFFERENT.incrementAndGet() <= 10) {
            LOG.error("Accessories' slot check kept as yes where the mod answers no");
        }
        if (compared % 100_000 == 0) {
            LOG.info("Accessories' slot checks compared {}, different {}", compared, DIFFERENT.get());
        }
    }
}
