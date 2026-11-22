package com.alpsbte.visit.paper;

import com.alpsbte.alpslib.utils.head.HeadLookupService;
import com.alpsbte.visit.common.protocol.VisitChannel;
import com.alpsbte.visit.paper.command.AlpsCommand;
import com.alpsbte.visit.paper.command.CommandLauncher;
import com.alpsbte.visit.paper.command.DelWarpCommand;
import com.alpsbte.visit.paper.command.HomeCommands;
import com.alpsbte.visit.paper.command.SetWarpCommand;
import com.alpsbte.visit.paper.command.VisitAdminCommand;
import com.alpsbte.visit.paper.command.WarpCommand;
import com.alpsbte.visit.paper.config.ConfigUtil;
import com.alpsbte.visit.paper.data.Confirmations;
import com.alpsbte.visit.paper.data.HomeCache;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.lang.LangUtil;
import com.alpsbte.visit.paper.listener.PlayerListener;
import com.alpsbte.visit.paper.messaging.PaperMessageListener;
import com.alpsbte.visit.paper.messaging.PaperMessenger;
import com.alpsbte.visit.paper.service.AdminService;
import com.alpsbte.visit.paper.service.HomeService;
import com.alpsbte.visit.paper.service.WarpService;
import com.alpsbte.visit.paper.teleport.ArrivalHandler;
import org.bukkit.plugin.java.JavaPlugin;
import org.ipvp.canvas.MenuFunctionListener;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.configurate.ConfigurateException;

import java.util.List;

/**
 * Server side of Alps-Visit: commands, menus and teleport feedback. Warps and homes are stored by the
 * Alps-Visit proxy plugin, which this plugin talks to via plugin messages.
 */
public final class AlpsVisit extends JavaPlugin {
    private static @Nullable HeadLookupService headLookupService;

    @Override
    public void onEnable() {
        try {
            ConfigUtil.init();
        } catch (ConfigurateException e) {
            getComponentLogger().error("Could not load the configuration. Disabling Alps-Visit.", e);
            getServer().getPluginManager().disablePlugin(this);
            return;
        }
        LangUtil.init();
        headLookupService = HeadLookupService.createForPlugin(this).registerEvents(this);
        getServer().getPluginManager().registerEvents(new MenuFunctionListener(), this);

        WarpCache warpCache = new WarpCache();
        HomeCache homeCache = new HomeCache();
        Confirmations confirmations = new Confirmations();
        PaperMessenger messenger = new PaperMessenger(this);
        ArrivalHandler arrivalHandler = new ArrivalHandler(this);
        HomeService homeService = new HomeService(messenger, homeCache, confirmations);
        WarpService warpService = new WarpService(messenger, warpCache, homeService);
        AdminService adminService = new AdminService(messenger, confirmations);

        getServer().getMessenger().registerOutgoingPluginChannel(this, VisitChannel.ID);
        getServer().getMessenger().registerIncomingPluginChannel(this, VisitChannel.ID, new PaperMessageListener(this, messenger, warpCache, arrivalHandler));
        getServer().getPluginManager().registerEvents(new PlayerListener(this, messenger, warpCache, homeCache, homeService, confirmations, arrivalHandler), this);

        List<AlpsCommand> commands = List.of(
                new WarpCommand(warpService),
                new SetWarpCommand(adminService, warpCache),
                new DelWarpCommand(adminService, warpCache),
                new HomeCommands.Home(homeService),
                new HomeCommands.SetHome(homeService),
                new HomeCommands.DelHome(homeService),
                new HomeCommands.Back(homeService),
                new VisitAdminCommand(this, adminService, warpCache, messenger));
        CommandLauncher.register(this, commands);
    }

    @Override
    public void onDisable() {
        getServer().getMessenger().unregisterIncomingPluginChannel(this);
        getServer().getMessenger().unregisterOutgoingPluginChannel(this);
    }

    public static AlpsVisit getPlugin() {
        return getPlugin(AlpsVisit.class);
    }

    public static @Nullable HeadLookupService getHeadLookupService() {
        return headLookupService;
    }
}
