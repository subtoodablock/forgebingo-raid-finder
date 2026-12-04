package com.forgebingo.raidfinder;

import net.runelite.client.config.Config;
import net.runelite.client.config.ConfigGroup;
import net.runelite.client.config.ConfigItem;
import net.runelite.client.config.ConfigSection;

@ConfigGroup(ForgeBingoRaidFinderConfig.GROUP)
public interface ForgeBingoRaidFinderConfig extends Config
{
	String GROUP = "forgebingoraidfinder";

	@ConfigSection(name = "General", description = "The side panel", position = 0)
	String generalSection = "general";

	@ConfigSection(name = "Board", description = "The listings board", position = 1)
	String boardSection = "board";

	@ConfigSection(name = "Notifications", description = "What the board tells you about", position = 2)
	String notifySection = "notify";

	@ConfigSection(name = "Party cards", description = "How party members are shown", position = 3)
	String partySection = "party";

	@ConfigSection(name = "Tile pings", description = "Show your party a tile", position = 4)
	String pingSection = "pings";

	@ConfigItem(
		keyName = "alwaysShowIcon",
		name = "Always show sidebar icon",
		description = "On: the icon is always in the sidebar. Off: only while you are in a party.",
		position = 0,
		section = generalSection
	)
	default boolean alwaysShowIcon()
	{
		return true;
	}

	@ConfigItem(
		keyName = "partyReminder",
		name = "Not-in-party reminder",
		description = "Shows a reminder on screen while you are not in a party",
		position = 1,
		section = generalSection
	)
	default boolean partyReminder()
	{
		return false;
	}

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
		keyName = "pingSeconds",
		name = "Ping time",
		description = "How long a ping stays on the tile",
		position = 3,
		section = pingSection
	)
	@net.runelite.client.config.Range(min = 1, max = 10)
	@net.runelite.client.config.Units(net.runelite.client.config.Units.SECONDS)
	default int pingSeconds()
	{
		return 2;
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
		keyName = "closeOnRaidStart",
		name = "Close my listing when the raid starts",
		description = "Take your listing off the board once your raid begins",
		position = 3,
		section = boardSection
	)
	default boolean closeOnRaidStart()
	{
		return true;
	}

	@ConfigItem(
		keyName = "withdrawOnRaidStart",
		name = "Withdraw applications when I raid",
		description = "When your raid starts, withdraw your applications to other parties",
		position = 4,
		section = boardSection
	)
	default boolean withdrawOnRaidStart()
	{
		return true;
	}

	@ConfigItem(
		keyName = "turnAwayWhenFull",
		name = "Turn applicants away when full",
		description = "When your party fills up, decline anyone still waiting",
		position = 5,
		section = boardSection
	)
	default boolean turnAwayWhenFull()
	{
		return true;
	}

	@ConfigItem(
		keyName = "rememberBankItems",
		name = "Remember requirement items in my bank",
		description = "When the bank is open, remember which listed raid items are in it (only those), so they count toward requirements. Turning this off forgets them.",
		position = 6,
		section = boardSection
	)
	default boolean rememberBankItems()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyApplied",
		name = "Someone applies",
		description = "Tell me when someone applies to my party",
		position = 0,
		section = notifySection
	)
	default boolean notifyApplied()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyAccepted",
		name = "Accepted or removed",
		description = "Tell me when a leader accepts or removes me",
		position = 1,
		section = notifySection
	)
	default boolean notifyAccepted()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyAlerts",
		name = "Party alerts",
		description = "Tell me when a party matching one of my alerts is posted",
		position = 2,
		section = notifySection
	)
	default boolean notifyAlerts()
	{
		return true;
	}

	@ConfigItem(
		keyName = "notifyListing",
		name = "Raid start and full party",
		description = "Tell me when my listing comes down or my party fills up",
		position = 3,
		section = notifySection
	)
	default boolean notifyListing()
	{
		return true;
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

	@ConfigItem(
		keyName = "showPartyControls",
		name = "Show party controls",
		description = "Show the Make party, Join party and Leave buttons",
		position = 3,
		section = partySection
	)
	default boolean showPartyControls()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showPartyPassphrase",
		name = "Show party passphrase",
		description = "Show the passphrase in the panel. When hidden it can still be copied with a click.",
		position = 4,
		section = partySection
	)
	default boolean showPartyPassphrase()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showRequirementTicks",
		name = "Show requirement ticks",
		description = "Under each member, tick the listing's gear requirements they meet",
		position = 5,
		section = partySection
	)
	default boolean showRequirementTicks()
	{
		return true;
	}

	@ConfigItem(
		keyName = "showRaidStats",
		name = "Show raid stats",
		description = "Under each member, show their raid kill count and personal best",
		position = 6,
		section = partySection
	)
	default boolean showRaidStats()
	{
		return true;
	}

	@ConfigItem(
		keyName = "shareRaidStats",
		name = "Share my raid stats",
		description = "Send my raid kill counts and personal bests to my party",
		position = 7,
		section = partySection
	)
	default boolean shareRaidStats()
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
