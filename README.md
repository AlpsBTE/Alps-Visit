# Alps-Visit

Warps, homes and `/back` for the [Alps BTE](https://alps-bte.com) network. Warps point to real-world places in Austria,
Switzerland and Liechtenstein. Players browse them by country → state/canton → city, or jump straight to one with `/warp <name>`.

Alps-Visit is a hard fork of [BTEG-Teleportation](https://github.com/BTE-Germany/BTEG-Teleportation) by BuildTheEarth Germany e.V.
(MIT). We kept its proxy/server split and plugin-messaging approach and rewrote the rest for our needs.

## Modules

| Module                | Runs on  | Purpose                                                                                      |
|-----------------------|----------|----------------------------------------------------------------------------------------------|
| `alps-visit-common`   | both     | Domain model (countries, regions, warps, cities, homes), lookup index and the wire protocol   |
| `alps-visit-velocity` | Velocity | Owns the MariaDB database, validates all changes, keeps every server's copy of the warps up to date, routes teleports across servers, stores `/back` locations |
| `alps-visit-paper`    | Paper    | Commands, menus, translations (LangLibs) and the teleport itself (message, title, sound)     |

Install the Velocity jar on the proxy and the Paper jar on every server where players should be able to use the commands
(e.g. lobby and Terra). Warps and homes can lie on any server; the proxy connects the player there first.

### How it works

- The proxy loads all warps and cities and sends a snapshot to every server. Each change creates a new version, which is
  pushed to all servers with players. Servers that were empty pick it up when the next player joins (`player_ready` carries
  the version the server knows). Tab completion, search and menus therefore work without database round trips.
- Server → proxy messages always concern the player whose connection carries them. The proxy never forwards the
  `alpsbte:visit` channel, so clients can't inject messages.
- Messages are split into frames of at most 30 KB, because proxy → server plugin messages are limited to 32 KB.
- All text is translated on the Paper side. The proxy answers with result codes (`ResultCode`) that map to `result.*` keys.

## Features

- **Warps:** unique, case- and accent-insensitive name (`/warp vIeNNa`, `/warp zurich` → `Zürich`), display name, aliases,
  location (server, world, x/y/z, yaw/pitch), country (AT/CH/LI) and state/canton (AT/CH only), optional city, and an optional item.
- **Cities** group warps of one state/canton. They appear in the warp list with their own item and open a city menu.
  The city's **main warp** (the most significant built area) comes first in that menu and is highlighted.
  Warp lists and tab completion show cities first, then warps, each alphabetically.
- **Warp names, aliases and city names share one namespace**, so `/warp <x>` always resolves the same way:
  warp/alias → teleport, city → city menu, otherwise search results.
- **Random warp:** `/warp random` picks from all warps. In the menus, the random warp button (top left) picks from what
  the menu shows: everywhere on the main menu, otherwise the selected country, state/canton or city, or the search results.
- **On arrival** the player gets a chat message ("Welcome to …!"), a title with the display name and a "Welcome!"
  subtitle in Unicode small caps (ᴡᴇʟᴄᴏᴍᴇ!), and a teleport sound.
- **Homes:** up to `homes.max-homes` per player, or `alpsbte.home.limit.<n>` if granted.
- **`/back`** returns to where you were before your last teleport, including teleports by other plugins and across servers.

## Commands & permissions

| Command                                                         | Permission                         | Default |
|-----------------------------------------------------------------|------------------------------------|---------|
| `/warp` (`/warps`), `/warp <name\|city\|search>`, `/warp random` | `alpsbte.warp`                     | everyone |
| `/home [name]` (`/homes`), `/sethome <name>`, `/delhome <name>` | `alpsbte.home`                     | everyone |
| `/back`                                                         | `alpsbte.back`                     | everyone |
| `/setwarp <name> <AT <state>\|CH <canton>\|LI> [display name]`  | `alpsbte.warp.set`                 | op |
| `/setwarp <name>` (move an existing warp, confirm by repeating) | `alpsbte.warp.set`                 | op |
| `/delwarp <name>` (confirm by repeating)                        | `alpsbte.warp.delete`              | op |
| `/visitadmin …` (see below)                                     | `alpsbte.visit.admin`              | op |
| more homes                                                      | `alpsbte.home.limit.<n>`           | – |

States and cantons are entered as slug (`wien`, `tirol`, `zuerich`), ISO suffix (`9`, `ZH`) or ISO code (`AT-9`, `CH-ZH`).

```
/visitadmin warp <warp> info | location | removecity
/visitadmin warp <warp> name <name> | displayname <text> | city <city> | item <MATERIAL|head(id)|default>
/visitadmin warp <warp> area <AT <state>|CH <canton>|LI>
/visitadmin warp <warp> alias add|remove <alias>
/visitadmin city create <name> <AT <state>|CH <canton>|LI> [display name]
/visitadmin city <city> info | delete | removemainwarp
/visitadmin city <city> name <name> | displayname <text> | mainwarp <warp> | item <MATERIAL|head(id)|default>
/visitadmin city <city> area <AT <state>|CH <canton>|LI>     (moves all of the city's warps along)
/visitadmin reload | resync
```

Typical workflow for a new city:

```
/visitadmin city create Wien AT wien
/setwarp Stephansplatz AT wien Stephansplatz          (at the location)
/visitadmin warp Stephansplatz city Wien
/visitadmin city Wien mainwarp Stephansplatz
```

## Configuration

- **Velocity** `plugins/alps-visit/config.yml`: database connection and pending teleport timeout.
- **Paper** `plugins/Alps-Visit/config.yml`: chat prefixes, teleport sound and title, home limit, the worlds in which homes can be set (`homes.allowed-worlds`, per server, e.g. `[]` on the hub), menu options.
- **Paper** `plugins/Alps-Visit/items.yml`: base item (`material` or `head(<id>)`, `model-id`) of every menu item, country and state/canton.
  Names and descriptions live in the language files.
- **Paper** `plugins/Alps-Visit/lang/*.yml`: English, German, French and Italian (via [LangLibs](https://github.com/AlpsBTE/LangLibs)).

Requirements: **Paper 26.3** or newer (`api-version: 26.3`) and **Velocity 4.3**, both on Java 25.
Paper needs **LangLibs**. **HeadDatabase** or **HeadDB** are optional and only needed for `head(<id>)` items.
If you also run Alps-Essentials, disable its `/back` (`commands.back: false`) on servers running Alps-Visit.

## Building

```
./gradlew build
```

The plugin jars end up in `paper/build/libs` and `velocity/build/libs`. Everything targets Java 25, which both
Paper 26.x and Velocity 4 require.

## License

MIT, see [LICENSE](LICENSE). Contains work by BuildTheEarth Germany e.V.
