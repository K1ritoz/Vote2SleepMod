package com.github.k1ritoz.vote2sleep.core.spi;

import com.github.k1ritoz.vote2sleep.core.text.RichText;

public interface ModCommandSender {
    String getName();

    boolean isPlayer();

    ModPlayer asPlayer();

    boolean hasPermission(String permission);

    void sendChat(RichText text);
}
