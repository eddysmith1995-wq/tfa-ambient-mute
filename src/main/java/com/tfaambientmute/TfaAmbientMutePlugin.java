package com.tfaambientmute;

import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Preferences;
import net.runelite.api.WorldView;
import net.runelite.api.events.ClientTick;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;

/**
 * Entering The Fractured Archive resets the "Area sounds" slider to the "Sound effects" level,
 * even when area sounds were muted. This plugin holds the slider at zero for as long as the
 * player is in the raid, then puts it back to whatever it was before.
 */
@PluginDescriptor(
	name = "TFA Ambient Mute",
	description = "Keeps area sounds muted inside The Fractured Archive",
	tags = {"tfa", "fractured", "archive", "raid", "ambient", "area", "sound", "audio", "mute", "volume"}
)
public class TfaAmbientMutePlugin extends Plugin
{
	static final String CONFIG_GROUP = "tfaambientmute";
	static final String SAVED_VOLUME_KEY = "savedAreaVolume";

	/** Game ticks a volume must hold outside the raid before it counts as the player's own setting. */
	static final int SETTLE_TICKS = 5;

	private static final int UNKNOWN = -1;

	@Inject
	private Client client;

	@Inject
	private ClientThread clientThread;

	@Inject
	private ConfigManager configManager;

	private boolean muting;

	/** The player's own area volume, restored when the raid ends. */
	private int normalVolume = UNKNOWN;

	private int candidateVolume = UNKNOWN;
	private int candidateTicks;

	@Override
	protected void startUp()
	{
		clientThread.invoke(this::resumeIfInterrupted);
	}

	@Override
	protected void shutDown()
	{
		clientThread.invoke(() ->
		{
			stopMuting();
			normalVolume = UNKNOWN;
		});
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged event)
	{
		if (event.getGameState() == GameState.LOGGED_IN)
		{
			// Fires as soon as a new area has loaded, so there is no wait for the next game tick
			update();
		}
		else if (event.getGameState() == GameState.LOGIN_SCREEN)
		{
			stopMuting();
		}
	}

	@Subscribe
	public void onGameTick(GameTick event)
	{
		update();
	}

	/** Runs every 20 ms, so if the game turns area sounds back on mid-raid it is undone at once. */
	@Subscribe
	public void onClientTick(ClientTick event)
	{
		if (muting)
		{
			mute();
		}
	}

	private void update()
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			return;
		}

		if (inFracturedArchive())
		{
			startMuting();
		}
		else
		{
			stopMuting();
			trackNormalVolume();
		}
	}

	private void startMuting()
	{
		if (muting)
		{
			return;
		}

		if (normalVolume == UNKNOWN)
		{
			normalVolume = candidateVolume != UNKNOWN
				? candidateVolume
				: client.getPreferences().getAreaSoundEffectVolume();
		}

		// Saved to disk so that closing the client mid-raid can't leave area sounds stuck at zero
		configManager.setConfiguration(CONFIG_GROUP, SAVED_VOLUME_KEY, normalVolume);
		muting = true;
		mute();
	}

	private void stopMuting()
	{
		if (!muting)
		{
			return;
		}

		muting = false;
		client.getPreferences().setAreaSoundEffectVolume(normalVolume);
		configManager.unsetConfiguration(CONFIG_GROUP, SAVED_VOLUME_KEY);
		candidateVolume = UNKNOWN;
		candidateTicks = 0;
	}

	private void mute()
	{
		Preferences preferences = client.getPreferences();
		if (preferences != null && preferences.getAreaSoundEffectVolume() != 0)
		{
			preferences.setAreaSoundEffectVolume(0);
		}
	}

	/** If the client was closed mid-raid, carry on as if still inside; the next login sorts it out. */
	private void resumeIfInterrupted()
	{
		Integer saved = configManager.getConfiguration(CONFIG_GROUP, SAVED_VOLUME_KEY, Integer.class);
		if (saved != null)
		{
			normalVolume = saved;
			muting = true;
		}
	}

	/**
	 * Remember the volume used outside the raid. It has to hold for a few ticks first, because the
	 * game may reset the slider just before the raid loads and that value must not be remembered.
	 */
	private void trackNormalVolume()
	{
		int volume = client.getPreferences().getAreaSoundEffectVolume();
		if (volume != candidateVolume)
		{
			candidateVolume = volume;
			candidateTicks = 0;
		}
		else if (candidateTicks < SETTLE_TICKS && ++candidateTicks == SETTLE_TICKS)
		{
			normalVolume = volume;
		}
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
