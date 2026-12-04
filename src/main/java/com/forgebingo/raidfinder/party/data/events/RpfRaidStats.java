package com.forgebingo.raidfinder.party.data.events;

import java.util.Map;
import lombok.EqualsAndHashCode;
import lombok.Value;
import net.runelite.client.party.messages.PartyMemberMessage;

/**
 * A member's raid kill counts and personal bests, from their own RuneLite (the counts
 * and times RuneLite's chat commands plugin keeps). Its own message type, like pings.
 */
@Value
@EqualsAndHashCode(callSuper = true)
public class RpfRaidStats extends PartyMemberMessage
{
	/** Raid id ("COX", "TOB", "TOA", "TFA") to kill count, every mode together. */
	Map<String, Integer> kc;
	/** Raid id to the personal best in seconds, for the party size below. */
	Map<String, Double> pb;
	/** The party size the personal bests are for. */
	int size;
}
