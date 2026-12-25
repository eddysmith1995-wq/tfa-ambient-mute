package com.tfaambientmute;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class TfaAmbientMutePluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(TfaAmbientMutePlugin.class);
		RuneLite.main(args);
	}
}
