# TFA Ambient Mute

Entering The Fractured Archive turns the "Area sound volume" slider back on at the same level as
"Sound effect volume", even if you had it muted. This plugin holds the slider at zero while you are
in the raid and its lobby, then puts your own level back when you leave.

- There are no settings. Turn the plugin on and it works.
- Music and sound effects are not changed.
- Everything on the area sound slider is muted, which includes some sounds made by other players and
  NPCs, not only background ambience.

## What it uses

The plugin reads which map area is loaded and changes the area sound volume. The only thing it saves
is your previous volume, so it can be restored if the client closes mid-raid. It has no network
access, does not read or write files, and never sees your login details.

## Changes

- **1.0.1** Rebuilt on the official plugin template for the Plugin Hub.
- **1.0.0** First version.
