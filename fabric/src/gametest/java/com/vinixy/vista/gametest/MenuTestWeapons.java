package com.vinixy.vista.gametest;

import com.vinixy.vista.core.Finish;
import com.vinixy.vista.core.Knife;
import com.vinixy.vista.core.VistaSettings;
import com.vinixy.vista.core.Weapons;

/** Chooses knives and skins on the Weapons page with the mouse. */
public final class MenuTestWeapons extends MenuTestMouse {
    @Override
    void use(VistaSettings s) {
        Weapons w = s.weapons;
        page(4);
        for (Knife knife : Knife.values()) {
            tile("Shape", knife.ordinal());
            check(w.knife == knife, "clicking " + knife + " gave " + w.knife);
            context.waitTicks(40);
            picture("knives-" + knife.ordinal());
        }
        for (String[] choice : new String[][] {{"None", "NONE"}, {"One", "ONE"}, {"Two", "TWO"}}) {
            chip("Hands", choice[0]);
            check(w.hands == Weapons.Hands.valueOf(choice[1]), "clicking " + choice[0] + " gave " + w.hands);
        }
        chip("Arms", "Gloves only");
        check(!w.arms, "the arms are still there");
        chip("Arms", "Arms");
        check(w.arms, "the arms did not come back");
        tab(1);
        tile("Skin", Finish.THOUSAND_FOLDS.ordinal());
        check(w.sword == Finish.THOUSAND_FOLDS, "the skin is " + w.sword);
        context.waitTicks(60);
        picture("skins");
        tab(2);
        picture("inspect");
        tab(3);
        picture("details");
    }
}
