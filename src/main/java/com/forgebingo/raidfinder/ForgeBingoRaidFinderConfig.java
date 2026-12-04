package com.forgebingo.raidfinder;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(ForgeBingoRaidFinderConfig.GROUP)
public interface ForgeBingoRaidFinderConfig extends Config
{
	String GROUP = "forgebingoraidfinder";

	@ConfigSection(name = "Board", description = "The listings board", position = 0)
	String boardSection = "board";

	@ConfigSection(name = "Party cards", description = "How party members are shown", position = 1)
	String partySection = "party";

	@ConfigSection(name = "Tile pings", description = "Show your party a tile", position = 2)
	String pingSection = "pings";

	@ConfigItem(
		keyName = "pings",
		name = "Tile pings",
		description = "Hold the ping key and click a tile to show it to your party",
		position = 0,
		section = pingSection
	)
	default boolean pings()
	{
		return true;
	}

	@ConfigItem(
		keyName = "pingHotkey",
		name = "Ping key",
		description = "Hold this and click a tile to ping it",
		position = 1,
		section = pingSection
	)
	default net.runelite.client.config.Keybind pingHotkey()
	{
		return net.runelite.client.config.Keybind.ALT;
	}

	@ConfigItem(
		keyName = "pingSound",
		name = "Ping sound",
		description = "Play a sound when someone in your party pings",
		position = 2,
		section = pingSection
	)
	default boolean pingSound()
	{
		return true;
	}

	@ConfigItem(
		keyName = "useBoard",
		name = "Use the board server",
		description = "The board is kept on a server that is not run by RuneLite.",
		warning = "The board is kept on a third-party server that is not controlled or verified by the RuneLite developers."
			+ " Turning this on sends that server your IP address and, when you post or apply,"
			+ " your character name, world, worn items, inventory, and which of the listed raid items are in your bank.",
		position = 0,
		section = boardSection
	)
	default boolean useBoard()
	{
		return false;
	}

	@ConfigItem(keyName = "useBoard", name = "", description = "")
	void setUseBoard(boolean on);

	@ConfigItem(
		keyName = "serverUrl",
		name = "Server address",
		description = "Where the board lives. Leave as it is unless you are testing.",
		position = 1,
		section = boardSection
	)
	default String serverUrl()
	{
		// The ForgeBingo board. For local testing use dev-server/server.mjs at http://127.0.0.1:8787/
		return "https://bkdhejyrltialyqjjnko.supabase.co/functions/v1/raid-finder-api";
	}

	@ConfigItem(
		keyName = "hiddenPlayers",
		name = "Hidden players",
		description = "Names whose parties and applications you do not see, separated by commas. Remove a name to see them again.",
		position = 2,
		section = boardSection
	)
	default String hiddenPlayers()
	{
		return "";
	}

	@ConfigItem(
		keyName = "autoExpandMembers",
		name = "Expand members by default",
		description = "Show each member's inventory, gear, prayers and skills without clicking",
		position = 0,
		section = partySection
	)
	default boolean autoExpandMembers()
	{
		return false;
	}

	@ConfigItem(
		keyName = "displayVirtualLevels",
		name = "Display virtual levels",
		description = "Show levels above 99 on the skills tab",
		position = 1,
		section = partySection
	)
	default boolean displayVirtualLevels()
	{
		return true;
	}

	@ConfigItem(
		keyName = "displayPlayerWorlds",
		name = "Display player worlds",
		description = "Show each member's world on their card",
		position = 2,
		section = partySection
	)
	default boolean displayPlayerWorlds()
	{
		return true;
	}

	@ConfigItem(keyName = "token", name = "", description = "", hidden = true, secret = true)
	default String token()
	{
		return "";
	}

	@ConfigItem(keyName = "token", name = "", description = "", hidden = true, secret = true)
	void setToken(String token);
}
