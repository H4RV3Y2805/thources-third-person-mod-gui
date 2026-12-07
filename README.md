# Thource's Third Person Mod GUI

An in-game settings window for **[thource's Third Person mod](https://github.com/Thource/thources-third-person-mod)** for Wurm Unlimited. Instead of
typing `tp` console commands, you get a window with sliders, buttons and value boxes, and
your camera settings are remembered between logins.

![The Third person camera window in game](docs/screenshot.png)

> This is an unofficial add-on. It is not made by or affiliated with thource. It needs
> thource's Third Person mod installed and does not change that mod in any way.

## Features

- **Camera zoom (0 to 5)** and **horizontal offset (-5 to 5)**, each with:
  - a slider: drag it, click the bar, click or hold the arrows, or use the mouse wheel (0.05 steps)
  - `-` / `+` buttons (0.5 steps)
  - a value box: type a number and press Enter, or Esc to cancel
  - **Reset** (zoom back to 1) / **Center** (offset back to 0)
- **Restore defaults** for both values
- **Enable third person** checkbox, the same as `tp on` / `tp off`
- **Restore these settings on login**. The Third Person mod forgets its settings when you log
  out; this puts them back.
- Changes made with `tp` console commands show up in the window too.
- The window can be resized and remembers its position, like the game's own windows.

## Requirements

- Wurm Unlimited (client)
- Ago's client modlauncher
- thource's Third Person mod (tested with version 1.2.1): [forum post](https://forum.wurmonline.com/index.php?/topic/186142-released-thources-third-person-mod/) · [GitHub](https://github.com/Thource/thources-third-person-mod)

## Installation

1. Download the latest `thources-third-person-mod-gui-<version>.zip` from the
   [Releases](../../releases) page.
2. Unzip it into your `WurmLauncher` folder, e.g.
   `Steam\steamapps\common\Wurm Unlimited\WurmLauncher`. You should end up with:
   ```
   WurmLauncher/mods/thources-third-person-mod-gui.properties
   WurmLauncher/mods/thources-third-person-mod-gui/thources-third-person-mod-gui.jar
   ```
3. Start the game through the modlauncher.

**Uninstall:** delete those two items.

## Usage

Open the window from the main menu (**Third Person**) or type `tpgui` in the console.

Settings are saved in `WurmLauncher/mods/thources-third-person-mod-gui/settings.properties`.

If the window says **"Third Person mod not found!"**, check that thource's Third Person mod is
installed and enabled. A future version of that mod may also have changed in a way this GUI
doesn't expect yet.

## Building from source

You need a JDK (8 or newer) and your own Wurm Unlimited install. The game's jars are
proprietary, so the build uses the copies from your game folder.

1. Run the game once with Ago's client modlauncher, which creates `client-patched.jar`.
2. Tell the build where your `WurmLauncher` folder is. Create a file called `local.properties`
   in the project folder:
   ```properties
   wurmDir=C:/Program Files (x86)/Steam/steamapps/common/Wurm Unlimited/WurmLauncher
   ```
   (or pass `-PwurmDir=...`, or set the `WURM_DIR` environment variable).
3. Build:
   ```
   gradlew build        # release zip in build/distributions/
   gradlew installMod   # copy the mod straight into your game's mods folder
   ```
   On macOS/Linux use `./gradlew`.

The project imports directly into IntelliJ IDEA or any other Gradle-aware IDE.

## Credits

- **thource**: the Third Person mod this GUI controls ([forum post](https://forum.wurmonline.com/index.php?/topic/186142-released-thources-third-person-mod/), [GitHub](https://github.com/Thource/thources-third-person-mod))
- **Ago**: the Wurm Unlimited modlauncher

## License

[MIT](LICENSE)
