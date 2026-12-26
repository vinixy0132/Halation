package com.vinixy.vista.core;

/** Wraps a painted front view around a weapon that is not flat. */
interface FinishModel {
    /** Pixels along one side of the picture that is painted. */
    int size();

    FinishPaint.Picture wrap(int[] color, int[] glow);

    /** Makes the picture that is shown out of a wrapped one, for models with light and shadow of their own. */
    default FinishPaint.Picture dressed(FinishPaint.Picture wrapped) {
        return wrapped;
    }

    /** The picture for all parts without a pattern, or null if there is only one picture. */
    default FinishPaint.Picture body() {
        return null;
    }
}
