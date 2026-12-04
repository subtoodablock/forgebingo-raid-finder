package com.forgebingo.raidfinder;

import net.runelite.client.RuneLite;
import net.runelite.client.externalplugins.ExternalPluginManager;

public class ForgeBingoRaidFinderPluginTest
{
	public static void main(String[] args) throws Exception
	{
		ExternalPluginManager.loadBuiltin(ForgeBingoRaidFinderPlugin.class);
		RuneLite.main(args);
	}
}
