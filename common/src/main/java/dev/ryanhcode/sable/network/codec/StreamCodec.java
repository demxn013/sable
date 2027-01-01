package dev.ryanhcode.sable.network.codec;

import java.util.function.BiConsumer;
import java.util.function.Function;

public interface StreamCodec<B, V> {
    V decode(B buffer);

    void encode(B buffer, V value);

    static <B, V> StreamCodec<B, V> of(final BiConsumer<B, V> encoder, final Function<B, V> decoder) {
        return new StreamCodec<>() {
            @Override
            public V decode(final B buffer) {
                return decoder.apply(buffer);
            }

            @Override
            public void encode(final B buffer, final V value) {
                encoder.accept(buffer, value);
            }
        };
    }

    static <B, V> StreamCodec<B, V> ofMember(final BiConsumer<V, B> encoder, final Function<B, V> decoder) {
        return of((buffer, value) -> encoder.accept(value, buffer), decoder);
    }

    default <O> StreamCodec<B, O> apply(final Function<StreamCodec<B, V>, StreamCodec<B, O>> transformer) {
        return transformer.apply(this);
    }

    static <B, V> StreamCodec<B, V> unit(final V value) {
        return of((buffer, ignored) -> {
        }, buffer -> value);
    }

    default <O> StreamCodec<B, O> map(final Function<? super V, ? extends O> to, final Function<? super O, ? extends V> from) {
        return of((buffer, value) -> this.encode(buffer, from.apply(value)), buffer -> to.apply(this.decode(buffer)));
    }

    static <B, A, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final Function<A, V> constructor) {
        return of((buffer, value) -> first.encode(buffer, firstGetter.apply(value)),
                buffer -> constructor.apply(first.decode(buffer)));
    }

    static <B, A, C, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final StreamCodec<? super B, C> second, final Function<V, C> secondGetter,
            final BiFunction2<A, C, V> constructor) {
        return of((buffer, value) -> {
            first.encode(buffer, firstGetter.apply(value));
            second.encode(buffer, secondGetter.apply(value));
        }, buffer -> constructor.apply(first.decode(buffer), second.decode(buffer)));
    }

    static <B, A, C, D, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final StreamCodec<? super B, C> second, final Function<V, C> secondGetter,
            final StreamCodec<? super B, D> third, final Function<V, D> thirdGetter,
            final Function3<A, C, D, V> constructor) {
        return of((buffer, value) -> {
            first.encode(buffer, firstGetter.apply(value));
            second.encode(buffer, secondGetter.apply(value));
            third.encode(buffer, thirdGetter.apply(value));
        }, buffer -> constructor.apply(first.decode(buffer), second.decode(buffer), third.decode(buffer)));
    }

    static <B, A, C, D, E, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final StreamCodec<? super B, C> second, final Function<V, C> secondGetter,
            final StreamCodec<? super B, D> third, final Function<V, D> thirdGetter,
            final StreamCodec<? super B, E> fourth, final Function<V, E> fourthGetter,
            final Function4<A, C, D, E, V> constructor) {
        return of((buffer, value) -> {
            first.encode(buffer, firstGetter.apply(value));
            second.encode(buffer, secondGetter.apply(value));
            third.encode(buffer, thirdGetter.apply(value));
            fourth.encode(buffer, fourthGetter.apply(value));
        }, buffer -> constructor.apply(first.decode(buffer), second.decode(buffer), third.decode(buffer), fourth.decode(buffer)));
    }

    static <B, A, C, D, E, F, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final StreamCodec<? super B, C> second, final Function<V, C> secondGetter,
            final StreamCodec<? super B, D> third, final Function<V, D> thirdGetter,
            final StreamCodec<? super B, E> fourth, final Function<V, E> fourthGetter,
            final StreamCodec<? super B, F> fifth, final Function<V, F> fifthGetter,
            final Function5<A, C, D, E, F, V> constructor) {
        return of((buffer, value) -> {
            first.encode(buffer, firstGetter.apply(value));
            second.encode(buffer, secondGetter.apply(value));
            third.encode(buffer, thirdGetter.apply(value));
            fourth.encode(buffer, fourthGetter.apply(value));
            fifth.encode(buffer, fifthGetter.apply(value));
        }, buffer -> constructor.apply(first.decode(buffer), second.decode(buffer), third.decode(buffer), fourth.decode(buffer), fifth.decode(buffer)));
    }

    static <B, A, C, D, E, F, G, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final StreamCodec<? super B, C> second, final Function<V, C> secondGetter,
            final StreamCodec<? super B, D> third, final Function<V, D> thirdGetter,
            final StreamCodec<? super B, E> fourth, final Function<V, E> fourthGetter,
            final StreamCodec<? super B, F> fifth, final Function<V, F> fifthGetter,
            final StreamCodec<? super B, G> sixth, final Function<V, G> sixthGetter,
            final Function6<A, C, D, E, F, G, V> constructor) {
        return of((buffer, value) -> {
            first.encode(buffer, firstGetter.apply(value));
            second.encode(buffer, secondGetter.apply(value));
            third.encode(buffer, thirdGetter.apply(value));
            fourth.encode(buffer, fourthGetter.apply(value));
            fifth.encode(buffer, fifthGetter.apply(value));
            sixth.encode(buffer, sixthGetter.apply(value));
        }, buffer -> constructor.apply(first.decode(buffer), second.decode(buffer), third.decode(buffer), fourth.decode(buffer), fifth.decode(buffer), sixth.decode(buffer)));
    }

    static <B, A, C, D, E, F, G, H, V> StreamCodec<B, V> composite(
            final StreamCodec<? super B, A> first, final Function<V, A> firstGetter,
            final StreamCodec<? super B, C> second, final Function<V, C> secondGetter,
            final StreamCodec<? super B, D> third, final Function<V, D> thirdGetter,
            final StreamCodec<? super B, E> fourth, final Function<V, E> fourthGetter,
            final StreamCodec<? super B, F> fifth, final Function<V, F> fifthGetter,
            final StreamCodec<? super B, G> sixth, final Function<V, G> sixthGetter,
            final StreamCodec<? super B, H> seventh, final Function<V, H> seventhGetter,
            final Function7<A, C, D, E, F, G, H, V> constructor) {
        return of((buffer, value) -> {
            first.encode(buffer, firstGetter.apply(value));
            second.encode(buffer, secondGetter.apply(value));
            third.encode(buffer, thirdGetter.apply(value));
            fourth.encode(buffer, fourthGetter.apply(value));
            fifth.encode(buffer, fifthGetter.apply(value));
            sixth.encode(buffer, sixthGetter.apply(value));
            seventh.encode(buffer, seventhGetter.apply(value));
        }, buffer -> constructor.apply(first.decode(buffer), second.decode(buffer), third.decode(buffer), fourth.decode(buffer), fifth.decode(buffer), sixth.decode(buffer), seventh.decode(buffer)));
    }

    @FunctionalInterface
    interface BiFunction2<A, B, R> {
        R apply(A first, B second);
    }

    @FunctionalInterface
    interface Function3<A, B, C, R> {
        R apply(A first, B second, C third);
    }

    @FunctionalInterface
    interface Function4<A, C, D, E, R> {
        R apply(A first, C second, D third, E fourth);
    }

    @FunctionalInterface
    interface Function5<A, C, D, E, F, R> {
        R apply(A first, C second, D third, E fourth, F fifth);
    }

    @FunctionalInterface
    interface Function6<A, C, D, E, F, G, R> {
        R apply(A first, C second, D third, E fourth, F fifth, G sixth);
    }

    @FunctionalInterface
    interface Function7<A, C, D, E, F, G, H, R> {
        R apply(A first, C second, D third, E fourth, F fifth, G sixth, H seventh);
    }
}
