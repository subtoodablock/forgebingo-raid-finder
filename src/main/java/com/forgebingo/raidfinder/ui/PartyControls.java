package com.forgebingo.raidfinder.ui;

/** What the Party tab needs to make, join and leave a RuneLite party on its own, without the board. */
public interface PartyControls
{
	boolean inParty();

	/** The party's passphrase, to give to friends; empty when not in one. */
	String passphrase();

	/** The passphrase of the party last joined, for "Rejoin"; empty when none. */
	String lastPassphrase();

	void create();

	void join(String passphrase);

	void leave();

	/** A line saying how to ping a tile, such as "Hold Alt and click a tile"; empty when pings are off. */
	String pingHint();
}
