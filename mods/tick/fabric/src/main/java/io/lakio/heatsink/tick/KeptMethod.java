package io.lakio.heatsink.tick;

/** Whether a class keeps a public method as a base class declares it, with no override on the way down. */
public final class KeptMethod {

    private KeptMethod() {
    }

    /**
     * False for a class outside the base, for one that overrides the method or stands under one that does, and
     * for a method the class does not have. Reading a class's methods resolves the types they name: a class that
     * names a type that is not there throws a {@link LinkageError}, left to the caller.
     */
    public static boolean keeps(Class<?> type, Class<?> base, String method, Class<?>... parameters) {
        if (!base.isAssignableFrom(type)) {
            return false;
        }
        try {
            return type.getMethod(method, parameters).getDeclaringClass() == base;
        } catch (NoSuchMethodException absent) {
            return false;
        }
    }
}
