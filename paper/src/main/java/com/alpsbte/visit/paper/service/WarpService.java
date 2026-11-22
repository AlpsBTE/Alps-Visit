package com.alpsbte.visit.paper.service;

import com.alpsbte.visit.common.model.City;
import com.alpsbte.visit.common.model.Warp;
import com.alpsbte.visit.common.model.WarpIndex;
import com.alpsbte.visit.common.protocol.Labels;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.paper.data.WarpCache;
import com.alpsbte.visit.paper.lang.LangPaths;
import com.alpsbte.visit.paper.menu.CityMenu;
import com.alpsbte.visit.paper.menu.MainMenu;
import com.alpsbte.visit.paper.menu.SearchMenu;
import com.alpsbte.visit.paper.messaging.PaperMessenger;
import com.alpsbte.visit.paper.util.Chat;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Warp related player actions, shared by commands and menus.
 */
public final class WarpService {
    private final PaperMessenger messenger;
    private final WarpCache warpCache;
    private final HomeService homeService;

    public WarpService(@NotNull PaperMessenger messenger, @NotNull WarpCache warpCache, @NotNull HomeService homeService) {
        this.messenger = messenger;
        this.warpCache = warpCache;
        this.homeService = homeService;
    }

    public @NotNull WarpCache cache() {
        return warpCache;
    }

    public void openMenu(@NotNull Player player) {
        if (checkLoaded(player)) new MainMenu(player, this, homeService).open();
    }

    public void teleport(@NotNull Player player, @NotNull Warp warp) {
        messenger.request(player, Labels.WARP_TELEPORT,
                out -> out.writeInt(warp.id()).writeLocation(PaperMessenger.toWarpLocation(player.getLocation())),
                response -> {
                    if (response.code() != ResultCode.TELEPORTING) Chat.result(player, response.code(), response.args());
                });
    }

    public void teleportRandom(@NotNull Player player) {
        if (!checkLoaded(player)) return;
        List<Warp> warps = warpCache.index().warps();
        if (warps.isEmpty()) {
            Chat.alert(player, LangPaths.Message.NO_WARPS);
            return;
        }
        teleport(player, warps.get(ThreadLocalRandom.current().nextInt(warps.size())));
    }

    /**
     * Handles {@code /warp <query>}: teleports to a matching warp, opens a matching city or shows search results.
     */
    public void handleQuery(@NotNull Player player, @NotNull String query) {
        if (!checkLoaded(player)) return;
        switch (warpCache.index().resolve(query)) {
            case WarpIndex.Resolution.WarpMatch(Warp warp) -> teleport(player, warp);
            case WarpIndex.Resolution.CityMatch(City city) -> new CityMenu(player, this, homeService, city).open();
            case WarpIndex.Resolution.SearchResults results -> new SearchMenu(player, this, homeService, results.query(), results.results()).open();
            case WarpIndex.Resolution.NoMatch(String q) -> Chat.alert(player, LangPaths.Message.NO_RESULTS, q);
        }
    }

    /**
     * @return whether a snapshot was received; tells the player to wait otherwise
     */
    public boolean checkLoaded(@NotNull Player player) {
        if (warpCache.isLoaded()) return true;
        Chat.alert(player, LangPaths.Message.NOT_LOADED);
        return false;
    }
}
