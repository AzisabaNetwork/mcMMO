package com.gmail.nossr50.util.text;

import java.util.function.Predicate;
import net.kyori.adventure.audience.Audience;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Adventure audiences on Paper and Folia, which implement Adventure natively: players and the
 * console are audiences themselves, so no platform adapter (and no shaded Adventure) is needed.
 * Keeps the method names of adventure-platform's {@code BukkitAudiences}.
 */
public class Audiences {
    /**
     * Gets the audience of a player.
     *
     * @param player the player
     * @return the player as an audience
     */
    public @NotNull Audience player(@NotNull Player player) {
        return player;
    }

    /**
     * Gets an audience of every online player and the console that match a filter.
     *
     * @param filter which command senders to include
     * @return the matching senders as one audience
     */
    public @NotNull Audience filter(@NotNull Predicate<CommandSender> filter) {
        return Bukkit.getServer().filterAudience(
                audience -> audience instanceof CommandSender sender && filter.test(sender));
    }
}
