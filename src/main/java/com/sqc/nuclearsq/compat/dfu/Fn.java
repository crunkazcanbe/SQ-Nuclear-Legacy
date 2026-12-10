package com.sqc.nuclearsq.compat.dfu;

/** FunctionN shapes used by RecordCodecBuilder / StreamCodec.composite */
public final class Fn {
    private Fn() {}
    @FunctionalInterface public interface F1<T1,R> { R apply(T1 t1); }
    @FunctionalInterface public interface F2<T1,T2,R> { R apply(T1 t1, T2 t2); }
    @FunctionalInterface public interface F3<T1,T2,T3,R> { R apply(T1 t1, T2 t2, T3 t3); }
    @FunctionalInterface public interface F4<T1,T2,T3,T4,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4); }
    @FunctionalInterface public interface F5<T1,T2,T3,T4,T5,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5); }
    @FunctionalInterface public interface F6<T1,T2,T3,T4,T5,T6,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6); }
    @FunctionalInterface public interface F7<T1,T2,T3,T4,T5,T6,T7,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6, T7 t7); }
    @FunctionalInterface public interface F8<T1,T2,T3,T4,T5,T6,T7,T8,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6, T7 t7, T8 t8); }
    @FunctionalInterface public interface F9<T1,T2,T3,T4,T5,T6,T7,T8,T9,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6, T7 t7, T8 t8, T9 t9); }
    @FunctionalInterface public interface F10<T1,T2,T3,T4,T5,T6,T7,T8,T9,T10,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6, T7 t7, T8 t8, T9 t9, T10 t10); }
    @FunctionalInterface public interface F11<T1,T2,T3,T4,T5,T6,T7,T8,T9,T10,T11,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6, T7 t7, T8 t8, T9 t9, T10 t10, T11 t11); }
    @FunctionalInterface public interface F12<T1,T2,T3,T4,T5,T6,T7,T8,T9,T10,T11,T12,R> { R apply(T1 t1, T2 t2, T3 t3, T4 t4, T5 t5, T6 t6, T7 t7, T8 t8, T9 t9, T10 t10, T11 t11, T12 t12); }
}
