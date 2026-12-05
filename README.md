<h1>
  <img src="preview.png" width="72" align="middle" alt="NPC Party Info icon">
  NPC Party Info
</h1>

A Necesse mod that adds an RPG-style party view to the left side of the screen: portraits, health bars and weapons of the settlers following you, with a click to select and command them.<br>
**[Steam Workshop](https://steamcommunity.com/sharedfiles/filedetails/?id=3781900583)** · Java · Gradle

## Overview

Once a few settlers follow you, it is hard to tell who is still with you, who is hurt and who teleported home. NPC Party Info lists every settler in your adventure party as a portrait with a name, a health bar and their equipped weapon, and keeps that list in sync with the game. Clicking a portrait selects the settler and opens the game's own command menu, so you can send one settler or a whole group where you want them without searching for them first.

![A settler selected through the party bar, with the vanilla command panel open](preview1.png)

*Clicking a portrait selects the settler and opens the vanilla settler panel with its commands and the party inventory.*

![The tooltip shown when hovering a party entry](preview2.png)

*The party bar with two columns and the hover tooltip showing a settler's name and health.*

![The party bar in a full game view](preview3.png)

*In play: twelve followers in two columns with their weapon icons next to the names.*

![Two settlers selected at once](preview4.png)

*Several settlers selected at once, ready to receive a command together.*

![The party bar in a single column](preview5.png)

*A smaller party fits into a single column.*

## Features

- **Party view.** One entry per settler in your adventure party, with a face portrait, the settler's name and a health bar
- **Health at a glance.** The bar shows health as a percentage and is green above 66%, yellow above 33% and red below that
- **Weapon icon.** The equipped weapon is drawn next to the name, with an optional slot-style background
- **Hover tooltip.** Hovering an entry shows the settler's name, current and maximum health and the weapon's name
- **Click to select.** Clicking a portrait selects the settler and opens the game's party menu on its command view. Selected settlers get a white outline on their portrait
- **Group commands.** Select several settlers and give them one command, such as sending them home. With settlers selected, the game's normal right-click "Guard here" command applies to them
- **Stays accurate.** Settlers that die, get downed or teleport away when low on health disappear from the list as soon as they leave the level
- **Fits your screen.** More columns open when the party is large, based on the window height, and long names shrink to fit instead of being cut off
- **Out of the way.** The bar is hidden while a settlement menu is open
- **Configurable size.** One scale value resizes the whole bar, and the weapon slot background can be turned off
- **Client-side.** It only changes the interface, with no new items, objects or world changes

## How it works

The mod is four small classes: the entry point, a config class, one patch and one form component. It draws and selects, and leaves every command to the game's own settler and party systems.

### Hooking into the game UI

Necesse has no public API for adding an element to the in-game HUD, so the mod patches `MainGameFormManager.setup` with a ByteBuddy `@Advice.OnMethodExit`. The advice runs after the vanilla HUD is built, reads the form manager's `client` field and adds a `FormPartyBar` as one more component.

```java
public class MainGameFormManagerPatch {

    @ModMethodPatch(
        target = MainGameFormManager.class,
        name = "setup",
        arguments = {}
    )
    public static class Patch {

        @Advice.OnMethodExit
        public static void onExit(
                @Advice.This MainGameFormManager formManager,
                @Advice.FieldValue("client") Client client) {
            formManager.addComponent(new FormPartyBar(10, 220, client));
        }
    }
}
```

### Reading the party

Every frame the bar asks `client.adventureParty` to refresh its mobs from the current level, then keeps only the `HumanMob`s that are not removed. The party itself is the game's own list, so the bar never has to track who joins or leaves. A settler that dies, is downed or teleports out is removed from the level and is dropped from the next frame on.

### Layout

Entries fill column by column. The number of rows per column is how many entries fit between the bar's top edge and a fixed margin above the bottom of the window, with a minimum of five rows, and it is recalculated whenever the window is resized. Every size in the bar (portrait, bar, gaps, fonts, weapon icon) is a base value multiplied by the configured scale. Names are drawn with the largest font size that fits the space left of the weapon icon, shrinking down to a minimum size.

### Drawing an entry

The portrait comes from the game's own command face draw options, the same ones the settlement lists use. The health bar is drawn as plain quads: a black outline, a dark background and a colored fill, with the percentage centered on top. The weapon is the settler's inventory weapon, drawn with the item's own icon renderer, optionally on the game's big inventory slot texture.

### Selecting and commanding

The bar owns a `SelectedSettlersHandler`, the same class the vanilla settlement UI uses to track selected settlers. Its update hook is overridden with an empty method so selecting a settler does not pop up a form by itself. The handler is tied to a level: when the level changes, the old handler is disposed and a new one is created, so the bar never holds a selection from another surface or cave level.

On a click, the bar selects the settler through that handler and sends the game's `PacketOpenPartyConfig` after setting `PartyConfigContainerForm.startInCommand`, which opens the vanilla party menu directly on its command view. The mod adds no commands of its own. Sending settlers home or to a guard position is the game's own command system working on the selection the bar made.

```mermaid
sequenceDiagram
    participant Player
    participant Bar as Party bar
    participant Server
    Player->>Bar: Click a portrait
    Note right of Bar: Select the settler with the game's SelectedSettlersHandler
    Bar->>Server: PacketOpenPartyConfig (start on the command view)
    Server-->>Player: The vanilla party menu opens
    Note over Player,Server: Commands are then given with the game's own controls
```

## Installation

Subscribe on the [Steam Workshop page](https://steamcommunity.com/sharedfiles/filedetails/?id=3781900583) and Steam downloads the mod for you. Enable it in Necesse's mod list if it is not already enabled, then load your world. The party bar appears on the left side of the screen as soon as settlers follow you.

**Multiplayer.** The mod is flagged as client-side, so it does not have to be installed on the server. It only reads the party your client already knows about and uses the game's own party menu packet.

**Configuration.** On first start the mod writes `config.txt` to the `mods/NPCPartyInfo` folder inside the game's app data folder (on Windows, `C:\Users\<Username>\AppData\Roaming\Necesse\mods\NPCPartyInfo`). The file is read once when the game starts, so restart the game after editing it.

| Option | Default | Description |
| --- | --- | --- |
| `sizeScale` | `1.2` | Scales the whole bar (portrait, name, health bar, weapon icon). Values are clamped to the range 0.5 to 3.0 |
| `showWeaponIconBackground` | `true` | Draws a slot-style background behind the weapon icon |

**Linux.** Reportedly, the game can fail to parse the config file on Linux while it contains the explanatory comment lines. If you want to change a value there, remove the comment statements from the file.

## Building from source

The build compiles against the game's own `Necesse.jar` and `lib` folder, so you need Necesse installed and a JDK. I build with JDK 12, while the code itself is compiled at Java 8 level. The Gradle wrapper is included, so no separate Gradle install is needed.

1. Set `gameDirectory` at the top of `build.gradle` to your Necesse install folder. The build stops with an error if it cannot find `Necesse.jar` there.
2. Point `JAVA_HOME` at your JDK and run the `buildModJar` task from the repository root. In PowerShell:

   ```powershell
   $env:JAVA_HOME = "C:\Program Files\Java\jdk-12.0.2"
   .\gradlew.bat buildModJar
   ```

   The mod jar is written to `build/jar/NPC Party Info.jar`.
3. To test the built mod without being subscribed to it on Steam, and to publish or update it, add a launch option to Necesse in Steam that points at the build output:

   ```
   -mod G:\path\to\NPCPartyInfo\build\jar
   ```

   When the game is started with that option, the in-game mod browser lets you upload the mod as a new Workshop item or update the existing one.

## Tech stack

- Java, compiled at source and target level 1.8
- Gradle build (wrapper included) that generates the mod info file and packages the mod jar
- Necesse modding API: custom form components, HUD and font drawing, the settler selection handler, the adventure party, network packets and the `SaveData` / `LoadData` config files
- ByteBuddy method advice for the game hook
- Mod ID `thealmightylootius.npcpartyinfo`