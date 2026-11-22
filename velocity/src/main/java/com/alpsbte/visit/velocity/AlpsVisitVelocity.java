package com.alpsbte.visit.velocity;

import com.alpsbte.alpslib.io.database.DatabaseConnection;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.velocity.config.ConfigLoader;
import com.alpsbte.visit.velocity.config.ProxyConfig;
import com.alpsbte.visit.velocity.data.BackStore;
import com.alpsbte.visit.velocity.data.HomeStore;
import com.alpsbte.visit.velocity.data.WarpStore;
import com.alpsbte.visit.velocity.database.DatabaseSchema;
import com.alpsbte.visit.velocity.database.HomeRepository;
import com.alpsbte.visit.velocity.database.WarpRepository;
import com.alpsbte.visit.velocity.handler.AdminHandler;
import com.alpsbte.visit.velocity.handler.HomeHandler;
import com.alpsbte.visit.velocity.handler.SessionHandler;
import com.alpsbte.visit.velocity.handler.TeleportHandler;
import com.alpsbte.visit.velocity.messaging.ProxyMessageListener;
import com.alpsbte.visit.velocity.messaging.ProxyMessenger;
import com.alpsbte.visit.velocity.teleport.TeleportService;
import com.google.inject.Inject;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.ProxyServer;
import org.slf4j.Logger;

import java.nio.file.Path;
import java.time.Duration;

/**
 * Proxy side of Alps-Visit: owns the database, keeps every server's copy of the warps up to date and routes
 * teleports across servers. All player facing text is rendered by the server plugin.
 */
public final class AlpsVisitVelocity {
    private final ProxyServer proxy;
    private final Logger logger;
    private final Path dataDirectory;

    @Inject
    public AlpsVisitVelocity(ProxyServer proxy, Logger logger, @DataDirectory Path dataDirectory) {
        this.proxy = proxy;
        this.logger = logger;
        this.dataDirectory = dataDirectory;
    }

    @Subscribe
    public void onProxyInitialization(ProxyInitializeEvent event) {
        ProxyConfig config;
        WarpStore warpStore;
        ProxyMessenger messenger = new ProxyMessenger(proxy);
        try {
            config = ConfigLoader.load(dataDirectory);
            DatabaseConnection.initializeDatabase(config.database(), true);
            DatabaseSchema.create();
            warpStore = new WarpStore(new WarpRepository(logger), messenger::broadcastSnapshot);
            warpStore.load();
        } catch (Exception e) {
            logger.error("Alps-Visit could not be enabled. Check config.yml and the database connection.", e);
            return;
        }
        logger.info("Loaded {} warps and {} cities.", warpStore.index().warps().size(), warpStore.index().cities().size());

        HomeStore homeStore = new HomeStore(new HomeRepository());
        BackStore backStore = new BackStore();
        TeleportService teleportService = new TeleportService(proxy, logger, messenger, backStore,
                Duration.ofSeconds(Math.max(5, config.teleport().pendingTimeoutSeconds())));

        SessionHandler session = new SessionHandler(warpStore, homeStore, backStore, teleportService);
        TeleportHandler teleport = new TeleportHandler(warpStore, homeStore, backStore, teleportService);
        HomeHandler homes = new HomeHandler(homeStore);
        AdminHandler admin = new AdminHandler(warpStore, logger);

        ProxyMessageListener listener = new ProxyMessageListener(this, proxy, logger, messenger)
                .register(Labels.PLAYER_READY, session::playerReady)
                .register(Labels.WARP_TELEPORT, teleport::warp)
                .register(Labels.HOME_TELEPORT, teleport::home)
                .register(Labels.BACK_TELEPORT, teleport::back)
                .register(Labels.BACK_UPDATE, teleport::backUpdate)
                .register(Labels.HOME_LIST, homes::list)
                .register(Labels.HOME_SET, homes::set)
                .register(Labels.HOME_DELETE, homes::delete)
                .register(Labels.WARP_SET, admin::setWarp)
                .register(Labels.WARP_DELETE, admin::deleteWarp)
                .register(Labels.WARP_EDIT, admin::editWarp)
                .register(Labels.WARP_ALIAS, admin::alias)
                .register(Labels.CITY_CREATE, admin::createCity)
                .register(Labels.CITY_DELETE, admin::deleteCity)
                .register(Labels.CITY_EDIT, admin::editCity);

        proxy.getChannelRegistrar().register(ProxyMessenger.CHANNEL);
        proxy.getEventManager().register(this, listener);
        proxy.getEventManager().register(this, session);
    }

    @Subscribe
    public void onProxyShutdown(ProxyShutdownEvent event) {
        DatabaseConnection.shutdown();
    }
}
