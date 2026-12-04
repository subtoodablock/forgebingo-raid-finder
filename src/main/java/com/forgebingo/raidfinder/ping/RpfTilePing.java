package com.forgebingo.raidfinder.ping;

import lombok.EqualsAndHashCode;
import lombok.Value;
import net.runelite.api.coords.WorldPoint;
import net.runelite.client.party.messages.PartyMemberMessage;

/** A party member pinged a tile. Its own message type, so it works without RuneLite's Party plugin. */
@Value
@EqualsAndHashCode(callSuper = true)
public class RpfTilePing extends PartyMemberMessage
{
	WorldPoint point;
	/** The pinger's chosen colour (RGB), or 0 for their party slot's colour. */
	int rgb;
}
