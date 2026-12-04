package com.forgebingo.raidfinder.board;

import com.forgebingo.raidfinder.core.Models.Gear;
import java.util.Map;
import java.util.function.Consumer;

/** What the board needs from the game client. The plugin supplies the real one. */
public interface GameBridge
{
	class Snapshot
	{
		public boolean loggedIn;
		public String name = "";
		public int world;
		public Gear gear = new Gear();
	}

	/** Reads the player's name, world and items. May answer on any thread. */
	void snapshot(Consumer<Snapshot> out);

	/** Looks up the named player's raid kill counts, keyed by raid id. Empty when unavailable. */
	void killCounts(String name, Consumer<Map<String, Integer>> out);

	/** Returns the current party passphrase, creating a party when not in one. */
	String ensureParty();

	void joinParty(String passphrase);

	void leaveParty();

	/** Room ids of the Chambers of Xeric raid the player has scouted, in order; empty when none. */
	java.util.List<String> scoutedLayout();

	/** The Tombs of Amascut raid level the game shows; 0 when not known. */
	int toaRaidLevel();

	/** Reads a saved setting; empty when not set. */
	String load(String key);

	/** Saves a setting; an empty value clears it. */
	void save(String key, String value);

	/** Tells the player something happened, through RuneLite's own notifications. */
	void notifyPlayer(String message);

	/** The passphrase of the party the player is in; empty when not in one. */
	String partyPassphrase();

	/** Party size including the player; 1 when alone. */
	int partySize();

	/** An on/off setting from the plugin's settings, by key. On unless the player turned it off. */
	default boolean option(String key)
	{
		return true;
	}

	/** Whether the player is inside a raid right now. */
	default boolean inRaid()
	{
		return false;
	}
}
