# TFA Ambient Mute

Entering The Fractured Archive turns area sounds back on at the same level as sound effects, even if
you had them muted. This plugin blocks area sounds while you are in the raid and its lobby.

- There are no settings. Turn the plugin on and it works.
- Music and sound effects are not changed.
- The game's area sound slider may still show a volume in the raid. That is expected: the sounds are
  blocked, the slider is not moved.
- Everything the area sound slider covers is blocked, which includes some sounds made by you, other
  players and NPCs, not only background ambience.

## What it uses

The plugin reads which map area is loaded and stops area sounds from playing there. It saves nothing,
has no network access, does not read or write files, and never sees your login details.

## Changes

- **1.0.2** Blocks the sounds themselves. Lowering the volume, as earlier versions did, did not work.
- **1.0.1** Rebuilt on the official plugin template for the Plugin Hub.
- **1.0.0** First version.
