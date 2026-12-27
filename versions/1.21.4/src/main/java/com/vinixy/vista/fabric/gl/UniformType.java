package com.vinixy.vista.fabric.gl;

/** What kind of number a shader gets, in the words of its files. */
public enum UniformType {
    MATRIX4X4("matrix4x4", 16), VEC4("float", 4), VEC3("float", 3);

    final String name;
    final int count;

    UniformType(String name, int count) {
        this.name = name;
        this.count = count;
    }
}
