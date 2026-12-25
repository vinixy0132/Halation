package com.vinixy.vista.core;

/** A rectangle inside a texture. Positions go from 0 to 1 across it. */
public interface Region {
    float u(double amount);

    float v(double amount);
}
