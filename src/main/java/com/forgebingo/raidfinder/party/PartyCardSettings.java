package com.forgebingo.raidfinder.party;

/** The display settings the member cards read. Backed by the plugin's config. */
public interface PartyCardSettings
{
	boolean autoExpandMembers();

	boolean displayVirtualLevels();

	boolean displayPlayerWorlds();

	/** Make party, Join party and Leave buttons. */
	default boolean showPartyControls()
	{
		return true;
	}

	/** The passphrase in plain sight; when off it can still be copied with a click. */
	default boolean showPartyPassphrase()
	{
		return true;
	}

	/** The listing's gear requirement ticks under each member. */
	default boolean showRequirementTicks()
	{
		return true;
	}

	/** Each member's raid kill count and personal best. */
	default boolean showRaidStats()
	{
		return true;
	}
}
