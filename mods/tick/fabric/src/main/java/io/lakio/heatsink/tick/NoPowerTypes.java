package io.lakio.heatsink.tick;

import java.util.AbstractList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.Spliterator;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.function.BinaryOperator;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.IntFunction;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToDoubleFunction;
import java.util.function.ToIntFunction;
import java.util.function.ToLongFunction;
import java.util.stream.Collector;
import java.util.stream.DoubleStream;
import java.util.stream.IntStream;
import java.util.stream.LongStream;
import java.util.stream.Stream;

/**
 * The list of power types of an owner none of whose powers modifies an attribute, for apoli's attribute handler:
 * the handler asks the list for its stream, filters it, flattens it and collects it to a list, to return the value
 * as it is when that list is empty. One shared empty list whose stream answers those three calls with itself and
 * an empty list gives the handler the same end with nothing allocated, 5450 times a tick in Wildcrest (Heatsink
 * R-21). Its stream refuses every other call: the patch that hands it out applies only while the handler makes
 * those three (ADR-007).
 */
public final class NoPowerTypes extends AbstractList<Object> {

    public static final List<Object> LIST = new NoPowerTypes();
    private static final Stream<Object> PIPELINE = new Pipeline();

    private NoPowerTypes() {
    }

    @Override
    public Object get(int index) {
        throw new IndexOutOfBoundsException(index);
    }

    @Override
    public int size() {
        return 0;
    }

    @Override
    public Stream<Object> stream() {
        return PIPELINE;
    }

    @SuppressWarnings("unchecked")
    private static final class Pipeline implements Stream<Object> {

        private static UnsupportedOperationException notAsked() {
            return new UnsupportedOperationException("the stream of no power types answers filter, flatMap and toList only");
        }

        @Override
        public Stream<Object> filter(Predicate<? super Object> predicate) {
            return this;
        }

        @Override
        public <R> Stream<R> flatMap(Function<? super Object, ? extends Stream<? extends R>> mapper) {
            return (Stream<R>) this;
        }

        @Override
        public List<Object> toList() {
            return List.of();
        }

        @Override public <R> Stream<R> map(Function<? super Object, ? extends R> mapper) { throw notAsked(); }
        @Override public IntStream mapToInt(ToIntFunction<? super Object> mapper) { throw notAsked(); }
        @Override public LongStream mapToLong(ToLongFunction<? super Object> mapper) { throw notAsked(); }
        @Override public DoubleStream mapToDouble(ToDoubleFunction<? super Object> mapper) { throw notAsked(); }
        @Override public IntStream flatMapToInt(Function<? super Object, ? extends IntStream> mapper) { throw notAsked(); }
        @Override public LongStream flatMapToLong(Function<? super Object, ? extends LongStream> mapper) { throw notAsked(); }
        @Override public DoubleStream flatMapToDouble(Function<? super Object, ? extends DoubleStream> mapper) { throw notAsked(); }
        @Override public Stream<Object> distinct() { throw notAsked(); }
        @Override public Stream<Object> sorted() { throw notAsked(); }
        @Override public Stream<Object> sorted(Comparator<? super Object> comparator) { throw notAsked(); }
        @Override public Stream<Object> peek(Consumer<? super Object> action) { throw notAsked(); }
        @Override public Stream<Object> limit(long maxSize) { throw notAsked(); }
        @Override public Stream<Object> skip(long n) { throw notAsked(); }
        @Override public void forEach(Consumer<? super Object> action) { throw notAsked(); }
        @Override public void forEachOrdered(Consumer<? super Object> action) { throw notAsked(); }
        @Override public Object[] toArray() { throw notAsked(); }
        @Override public <A> A[] toArray(IntFunction<A[]> generator) { throw notAsked(); }
        @Override public Object reduce(Object identity, BinaryOperator<Object> accumulator) { throw notAsked(); }
        @Override public Optional<Object> reduce(BinaryOperator<Object> accumulator) { throw notAsked(); }
        @Override public <U> U reduce(U identity, BiFunction<U, ? super Object, U> accumulator, BinaryOperator<U> combiner) { throw notAsked(); }
        @Override public <R> R collect(Supplier<R> supplier, BiConsumer<R, ? super Object> accumulator, BiConsumer<R, R> combiner) { throw notAsked(); }
        @Override public <R, A> R collect(Collector<? super Object, A, R> collector) { throw notAsked(); }
        @Override public Optional<Object> min(Comparator<? super Object> comparator) { throw notAsked(); }
        @Override public Optional<Object> max(Comparator<? super Object> comparator) { throw notAsked(); }
        @Override public long count() { throw notAsked(); }
        @Override public boolean anyMatch(Predicate<? super Object> predicate) { throw notAsked(); }
        @Override public boolean allMatch(Predicate<? super Object> predicate) { throw notAsked(); }
        @Override public boolean noneMatch(Predicate<? super Object> predicate) { throw notAsked(); }
        @Override public Optional<Object> findFirst() { throw notAsked(); }
        @Override public Optional<Object> findAny() { throw notAsked(); }
        @Override public Iterator<Object> iterator() { throw notAsked(); }
        @Override public Spliterator<Object> spliterator() { throw notAsked(); }
        @Override public boolean isParallel() { throw notAsked(); }
        @Override public Stream<Object> sequential() { throw notAsked(); }
        @Override public Stream<Object> parallel() { throw notAsked(); }
        @Override public Stream<Object> unordered() { throw notAsked(); }
        @Override public Stream<Object> onClose(Runnable closeHandler) { throw notAsked(); }
        @Override public void close() { throw notAsked(); }
    }
}
