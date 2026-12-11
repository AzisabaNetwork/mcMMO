package com.gmail.nossr50.commands;

import com.gmail.nossr50.commands.chat.AdminChatCommand;
import com.gmail.nossr50.commands.chat.PartyChatCommand;
import com.gmail.nossr50.commands.skills.PowerLevelCommand;
import com.gmail.nossr50.config.ChatConfig;
import com.gmail.nossr50.datatypes.chat.ChatChannel;
import com.gmail.nossr50.datatypes.player.McMMOPlayer;
import com.gmail.nossr50.locale.LocaleLoader;
import com.gmail.nossr50.mcMMO;
import com.gmail.nossr50.util.Permissions;
import com.gmail.nossr50.util.player.UserManager;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

/**
 * Wires the commands that only exist when their feature is enabled (power level, admin chat,
 * party chat) and holds the checks they share. The other commands are wired by
 * {@link com.gmail.nossr50.util.commands.CommandRegistrationManager}.
 */
public class CommandManager {
    private final @NotNull mcMMO pluginRef;

    public CommandManager(@NotNull mcMMO pluginRef) {
        this.pluginRef = pluginRef;
        registerCommands();
    }

    private void registerCommands() {
        if (mcMMO.p.getGeneralConfig().isMasterySystemEnabled()) {
            register("mmopower", new PowerLevelCommand(this));
        }

        if (ChatConfig.getInstance().isChatEnabled()) {
            if (ChatConfig.getInstance().isChatChannelEnabled(ChatChannel.ADMIN)) {
                register("adminchat", new AdminChatCommand(pluginRef, this));
            }
            if (pluginRef.getPartyConfig().isPartyEnabled() && ChatConfig.getInstance()
                    .isChatChannelEnabled(ChatChannel.PARTY)) {
                register("partychat", new PartyChatCommand(pluginRef, this));
            }
        }
    }

    private void register(@NotNull String name, @NotNull CommandExecutor executor) {
        final PluginCommand command = pluginRef.getCommand(name);
        if (command != null) {
            command.setExecutor(executor);
        }
    }

    /**
     * Checks that the player's mcMMO data is loaded, telling them otherwise.
     *
     * @param player the player running the command
     * @return the player's data, or null when it is not loaded yet
     */
    public McMMOPlayer requireLoadedData(@NotNull Player player) {
        final McMMOPlayer mmoPlayer = UserManager.getPlayer(player);
        if (mmoPlayer == null) {
            player.sendMessage(LocaleLoader.getString("Profile.PendingLoad"));
        }
        return mmoPlayer;
    }

    /**
     * Checks that the player may use admin chat, telling them otherwise.
     *
     * @param player the player running the command
     * @return true if the player may use admin chat
     */
    public boolean checkAdmin(@NotNull Player player) {
        if (player.isOp() || Permissions.adminChat(player)) {
            return true;
        }
        player.sendMessage("You are lacking the correct permissions to use this command.");
        return false;
    }

    /**
     * Checks that parties are enabled and the player is in one, telling them otherwise.
     *
     * @param mmoPlayer the player running the command
     * @return true if the player is in a party
     */
    public boolean checkInParty(@NotNull McMMOPlayer mmoPlayer) {
        if (pluginRef.getPartyConfig().isPartyEnabled() && mmoPlayer.getParty() != null) {
            return true;
        }
        mmoPlayer.getPlayer().sendMessage(LocaleLoader.getString("Commands.Party.None"));
        return false;
    }
}
