package com.alpsbte.visit.velocity.handler;

import com.alpsbte.visit.common.model.Home;
import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.PacketWriter;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.velocity.data.HomeStore;
import com.alpsbte.visit.velocity.messaging.RequestContext;
import org.jetbrains.annotations.NotNull;

import java.sql.SQLException;
import java.util.List;
import java.util.UUID;

/**
 * Handles listing, setting and deleting homes.
 */
public final class HomeHandler {
    private final HomeStore homeStore;

    public HomeHandler(@NotNull HomeStore homeStore) {
        this.homeStore = homeStore;
    }

    public void list(@NotNull RequestContext context) throws SQLException {
        List<Home> homes = homeStore.homes(context.player().getUniqueId());
        PacketWriter response = context.response(ResultCode.OK).writeInt(homes.size());
        homes.forEach(response::writeHome);
        context.reply(response);
    }

    public void set(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        WarpLocation location = context.readLocation();
        boolean overwrite = context.in().readBoolean();
        int limit = context.in().readInt();
        UUID owner = context.player().getUniqueId();
        context.reply(homeStore.set(owner, name, location, overwrite, limit));
    }

    public void delete(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        context.reply(homeStore.delete(context.player().getUniqueId(), name));
    }
}
