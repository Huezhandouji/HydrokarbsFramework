package com.hydrokarbs.artifact;

/**
 * 三个形参的consumer。
 */
@FunctionalInterface
public interface TriConsumer<T1, T2, T3> {

    void accept(T1 t1, T2 t2, T3 t3);

}
