package com.vinixy.vista.fabric.mixin;

import java.util.List;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Reads how much room the chat takes. */
@Mixin(ChatComponent.class)
public interface HudChatAccessor {
    /** The newest comes first. */
    @Accessor("trimmedMessages")
    List<GuiMessage.Line> vista$lines();

    @Invoker("getLineHeight")
    int vista$lineHeight();

    @Invoker("getWidth")
    int vista$width();
}
