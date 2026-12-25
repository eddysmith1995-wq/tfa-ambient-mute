package com.tfaambientmute;

import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.WorldView;
import net.runelite.api.events.AmbientSoundChanged;
import net.runelite.api.events.AmbientSoundEffectCreated;
import net.runelite.api.events.AreaSoundEffectPlayed;
import net.runelite.api.events.GameStateChanged;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

/**
 * Entering The Fractured Archive turns area sounds back on, even when the player has them muted.
 * The volume itself is the game's to control, so this blocks every sound that the area sound volume
 * covers while the player is in the raid. The Music plugin mutes sounds in the same way.
 */
@PluginDescriptor(
	name = "TFA Ambient Mute",
	description = "Keeps area sounds muted inside The Fractured Archive",
	tags = {"tfa", "fractured", "archive", "raid", "ambient", "area", "sound", "audio", "mute", "volume"}
)
public class TfaAmbientMutePlugin extends Plugin
{
	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Override
	protected void startUp()
	{
		clientThread.invoke(() ->
		{
			if (reloadScene())
			{
				client.setAmbientSound(null);
			}
		});
	}

	@Override
	protected void shutDown()
	{
		// Braces matter: as a method reference this would be retried until it returned true
		clientThread.invoke(() ->
		{
			reloadScene();
		});
	}

	/** Sounds from players, npcs and the environment. */
	@Subscribe
	public void onAreaSoundEffectPlayed(AreaSoundEffectPlayed event)
	{
		if (inFracturedArchive())
		{
			event.consume();
		}
	}

	/** The looping background sound of a room. */
	@Subscribe
	public void onAmbientSoundChanged(AmbientSoundChanged event)
	{
		if (event.getAmbientSound() != null && inFracturedArchive())
		{
			client.setAmbientSound(null);
		}
	}

	/** Looping sounds attached to scenery. */
	@Subscribe
	public void onAmbientSoundEffectCreated(AmbientSoundEffectCreated event)
	{
		if (inFracturedArchive())
		{
			event.getWorldView().getAmbientSoundEffects().clear();
		}
	}

	/** Catches anything that was set while the room was still loading. */
	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN && inFracturedArchive())
		{
			client.getTopLevelWorldView().getAmbientSoundEffects().clear();
			if (client.getAmbientSound() != null)
			{
				client.setAmbientSound(null);
			}
		}
	}

	/** Reloads the room so that turning the plugin on or off mid-raid takes effect straight away. */
	private boolean reloadScene()
	{
		if (client.getGameState() != GameState.LOGGED_IN || !inFracturedArchive())
		{
			return false;
		}
		client.setGameState(GameState.LOADING);
		return true;
	}

	private boolean inFracturedArchive()
	{
		WorldView worldView = client.getTopLevelWorldView();
		if (worldView == null || worldView.getMapRegions() == null)
		{
			return false;
		}

		// In an instance these are the regions the rooms were copied from
		for (int region : worldView.getMapRegions())
		{
			if (isFracturedArchiveRegion(region))
			{
				return true;
			}
		}
		return false;
	}

	/**
	 * The raid sits in its own off-map block, regions 63-65 by 86-90. Known rooms are 16470 (lobby),
	 * 16471 (Archive Guardian), 16214-16216, 16726-16728, 16472 and 16474. The rest of the block is
	 * included so that a room missing from that list is still muted.
	 */
	static boolean isFracturedArchiveRegion(int region)
	{
		int x = region >> 8;
		int y = region & 0xFF;
		return x >= 63 && x <= 65 && y >= 86 && y <= 90;
	}
}
