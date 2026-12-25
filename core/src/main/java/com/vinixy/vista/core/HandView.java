package com.vinixy.vista.core;

/** Size and offset of the first-person hands. Offsets are in blocks; x moves both hands outward. */
public final class HandView {
    public static final double MAX_OFFSET = 0.5;

    public boolean enabled;
    public double scale = 1;
    public double x;
    public double y;
    public double z;
}
