package com.vinixy.vista.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class HudColumnTest {
    /** Where the texts on the left side are drawn, from top to bottom. */
    private static List<Integer> rows(VistaSettings s, int ping) {
        Map<Integer, String> texts = new TreeMap<>();
        Canvas canvas = (Canvas) Proxy.newProxyInstance(Canvas.class.getClassLoader(), new Class<?>[] {Canvas.class},
                (self, method, args) -> {
                    if (method.getName().equals("panel") && (int) args[0] == 5) {
                        texts.put((int) args[1], "");
                    }
                    if (method.getName().equals("textWidth")) {
                        return ((String) args[0]).length() * 5;
                    }
                    return method.getReturnType() == int.class ? (Object) 6 : null;
                });
        GameView v = GameView.sample(s.pvp);
        s.drawHud(canvas, new GameView(v.fps(), v.x(), v.y(), v.z(), v.yaw(), ping, v.keys(), v.leftCps(), v.rightCps(),
                v.gear(), v.effects(), v.sessionMillis(), v.time(), v.combat(), v.music(), v.body()), 640, 360);
        return List.copyOf(texts.keySet());
    }

    @Test
    void withoutPingThePartsBelowMoveUp() {
        VistaSettings s = new VistaSettings();
        s.elements.forEach(e -> e.enabled = List.of("fps", "ping", "coords", "speed").contains(e.id));
        assertEquals(List.of(5, 23, 41, 113), rows(s, 40));
        // Speed stands further down by itself and stays there.
        assertEquals(List.of(5, 23, 113), rows(s, -1).stream().sorted().toList());
        s.elements.stream().filter(e -> e.id.equals("coords")).forEach(e -> e.offsetY = 60);
        assertEquals(List.of(5, 60, 113), rows(s, -1), "whatever was moved by hand stays");
    }

    @Test
    void killEffectsMakeRoomForWhoeverStandsInThem() {
        assertEquals(1, WorldEffects.beside(3, -1.6, 0));
        assertTrue(WorldEffects.beside(0.2, -1.6, 0) < 0.25);
        assertTrue(WorldEffects.beside(1.6, -1.6, 0) > 0.3 && WorldEffects.beside(1.6, -1.6, 0) < 1);
        assertEquals(1, WorldEffects.beside(0, -8, 0), "from high above nothing is in the way");
    }
}
