package com.alpsbte.visit.velocity.handler;

import com.alpsbte.visit.common.model.WarpLocation;
import com.alpsbte.visit.common.protocol.CityField;
import com.alpsbte.visit.common.protocol.ResultCode;
import com.alpsbte.visit.common.protocol.WarpField;
import com.alpsbte.visit.velocity.data.Outcome;
import com.alpsbte.visit.velocity.data.WarpStore;
import com.alpsbte.visit.velocity.messaging.RequestContext;
import org.jetbrains.annotations.NotNull;
import org.slf4j.Logger;

import java.sql.SQLException;

/**
 * Handles warp and city management. Permissions are checked by the server plugin before a request is sent;
 * the proxy only accepts messages from backend servers, never from clients.
 */
public final class AdminHandler {
    private final WarpStore warpStore;
    private final Logger logger;

    public AdminHandler(@NotNull WarpStore warpStore, @NotNull Logger logger) {
        this.warpStore = warpStore;
        this.logger = logger;
    }

    public void setWarp(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        String area = context.in().readString();
        String displayName = context.in().readString();
        WarpLocation location = context.readLocation();
        boolean overwrite = context.in().readBoolean();
        reply(context, warpStore.setWarp(name, area, displayName, location, overwrite, context.player().getUniqueId()));
    }

    public void deleteWarp(@NotNull RequestContext context) throws SQLException {
        reply(context, warpStore.deleteWarp(context.in().readString()));
    }

    public void editWarp(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        String fieldName = context.in().readString();
        String value = context.in().readString();
        WarpLocation location = context.readLocation();
        WarpField field;
        try {
            field = WarpField.valueOf(fieldName);
        } catch (IllegalArgumentException e) {
            context.reply(ResultCode.INVALID_VALUE, fieldName);
            return;
        }
        reply(context, warpStore.editWarp(name, field, value, location));
    }

    public void alias(@NotNull RequestContext context) throws SQLException {
        String warp = context.in().readString();
        String alias = context.in().readString();
        boolean add = context.in().readBoolean();
        reply(context, warpStore.alias(warp, alias, add));
    }

    public void createCity(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        String area = context.in().readString();
        String displayName = context.in().readString();
        reply(context, warpStore.createCity(name, area, displayName));
    }

    public void deleteCity(@NotNull RequestContext context) throws SQLException {
        reply(context, warpStore.deleteCity(context.in().readString()));
    }

    public void editCity(@NotNull RequestContext context) throws SQLException {
        String name = context.in().readString();
        String fieldName = context.in().readString();
        String value = context.in().readString();
        CityField field;
        try {
            field = CityField.valueOf(fieldName);
        } catch (IllegalArgumentException e) {
            context.reply(ResultCode.INVALID_VALUE, fieldName);
            return;
        }
        reply(context, warpStore.editCity(name, field, value));
    }

    private void reply(RequestContext context, Outcome outcome) {
        if (outcome.code().isSuccess()) {
            logger.info("{} on {}: {} {}", context.player().getUsername(), context.serverName(), outcome.code(), String.join(", ", outcome.args()));
        }
        context.reply(outcome);
    }
}
