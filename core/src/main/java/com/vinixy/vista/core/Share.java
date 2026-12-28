package com.vinixy.vista.core;

/** Whether outfits are swapped with other players who have the mod. Off until the player wants it. */
public final class Share {
    /** Others may see mine. */
    public boolean mine;
    /** I see theirs. */
    public boolean others;
    /** Mine is still on the server and has to be taken back once "mine" is off, even if the game was closed since. */
    public boolean left;
    /** The Minecraft account that was linked with Discord last, without dashes. */
    public String link = "";
    /** Whether that account has Halation Plus. */
    public boolean plus;

    /** For the menu. */
    public String title() {
        return mine ? others ? "Both ways" : "Others see mine" : others ? "I see theirs" : "Off";
    }
}
