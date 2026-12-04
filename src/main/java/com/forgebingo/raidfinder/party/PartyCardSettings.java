package com.forgebingo.raidfinder.party;

/** The display settings the member cards read. Backed by the plugin's config. */
public interface PartyCardSettings
{
	boolean autoExpandMembers();

	boolean displayVirtualLevels();

	boolean displayPlayerWorlds();
}
