package com.vinixy.vista.fabric;

import java.util.Set;
import org.joml.Vector3f;

/** Newer versions of the game ask a drawn item how large it is. This one never does. */
interface Extents {
    void getExtents(Set<Vector3f> out);
}
