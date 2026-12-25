package com.vinixy.vista.core;

/** Wraps a painted front view around a weapon that is not flat. */
interface FinishModel {
    /** Pixels along one side of the wrapped picture. */
    int size();

    FinishPaint.Picture wrap(int[] color, int[] glow);
}
