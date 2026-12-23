# BetterMOTDS

A professional MOTD and Server List customization plugin for Paper/Purpur 26.4 and 26.4.1 (Java 25).

## Features

- Customize MOTD, player counts, server icon, and hover text.
- Support for normal and maintenance modes.
- MOTD rotation (random, sequential, per-day).
- **Per-MOTD icons** — associate a different server icon with each MOTD entry.
- Advanced formatting with legacy, hex, and gradient colors.
- Placeholder support in MOTD and hover text.
- Localization support (en_US, pt_PT).

## Configuration

The main configuration file is `config.yml`.

### Language

To change the language of plugin messages, modify `language` in `config.yml`:

```yaml
language: en_US
```

Available languages: `en_US`, `pt_PT`.

### MOTD (exact two-line format)

BetterMOTDS always sends a **two-line** MOTD to the server list.

Configure MOTDs as a list of entries. Each entry contains **two explicit lines**:
- `line1`
- `line2`

If `line2` is missing or empty, the plugin will still send a blank second line.

Example:

```yaml
normal:
  motd:
    rotation-mode: random

  motds:
    - line1: "<gradient:#ff8a00:#ffe600>Community</gradient> &7| &fPvP"
      line2: "&7Online: &a{online}&7/&a{max}  &8|  &fJoin now!"
    - line1: "&bWelcome to the server!"
      line2: "&7Type &f/discord &7for news"

maintenance:
  motds:
    - line1: "&cMaintenance Mode"
      line2: "&7We'll be back soon! &f{reason}"
```

### Formatting

You can use any of these formats in MOTD lines and hover lines:

- **Legacy:** `&a`, `&b`, `&c`, etc.
- **Hex:** `&#RRGGBB`
- **Gradients:** `<gradient:#ff0000:#00ff00>Your Text</gradient>`

### Placeholders

- `{online}` `{max}`
- `{fake_online}` `{fake_max}`
- `{tps}`
- `{reason}` (maintenance reason)

### Server Icon (favicon)

Icons must be **64x64 PNG** files.

#### Icon Locations

BetterMOTDS will look for icon files in these locations:

1. **Recommended:** `plugins/BetterMOTDS/icons/<filename>.png`
2. Also supported: `plugins/BetterMOTDS/<filename>.png`

#### Default Icons

Set a default icon for each profile (normal/maintenance):

```yaml
normal:
  default-icon: "icons/server-icon.png"

maintenance:
  default-icon: "icons/maintenance-icon.png"
```

#### Per-MOTD Icons

Each MOTD entry can optionally have its own icon. When that MOTD is displayed, its icon will be shown instead of the default:

```yaml
normal:
  default-icon: "icons/server-icon.png"
  
  motds:
    - line1: "<gradient:#ff8a00:#ffe600>PvP Server</gradient>"
      line2: "&7Join the battle!"
      icon: "icons/pvp.png"         # This MOTD uses pvp.png
    
    - line1: "&bSurvival Server"
      line2: "&7Build your world!"
      icon: "icons/survival.png"    # This MOTD uses survival.png
    
    - line1: "&aWelcome!"
      line2: "&7Have fun!"
      # No icon specified -> uses default-icon (icons/server-icon.png)
```

#### Icon Fallback Behavior

1. If a MOTD entry has an `icon` set and it loads successfully → use that icon
2. If the per-MOTD icon fails to load → fall back to `default-icon`
3. If `default-icon` fails → fall back to legacy `icon.files` list
4. If all fail → no custom icon (Minecraft uses default behavior)

#### Icon Caching

All icons are loaded into memory on startup and `/motd reload`. This ensures:
- Fast O(1) lookups during server list pings
- No disk I/O during pings
- Invalid icons are detected immediately and logged

When reloading, you'll see logs like:
```
[BetterMOTDS] Loaded icon: icons/server-icon.png
[BetterMOTDS] Loaded icon: icons/pvp.png
[BetterMOTDS] Icon loading complete: 2 loaded, 0 failed.
```

## Commands

- `/motd reload` - Reloads configuration, languages, and all icons.
- `/motd status` - Shows the current mode.

## Permissions

- `motd.admin` - Access to all MOTD commands
- `motd.maintenance.bypass` - Bypass maintenance mode join block

## How to add a new language

1. Create a new `.yml` in `plugins/BetterMOTDS/lang/` (e.g. `fr_FR.yml`).
2. Copy keys from `en_US.yml` and translate the values.
3. Set `language: fr_FR` in `config.yml`.
4. Run `/motd reload`.
