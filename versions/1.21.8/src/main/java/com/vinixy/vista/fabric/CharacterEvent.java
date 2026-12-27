package com.vinixy.vista.fabric;

import net.minecraft.util.StringUtil;

/** A character that was typed. */
public record CharacterEvent(int codepoint) {
    public boolean isAllowedChatCharacter() {
        return StringUtil.isAllowedChatCharacter((char) codepoint);
    }
}
