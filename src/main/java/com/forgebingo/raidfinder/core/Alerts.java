package com.forgebingo.raidfinder.core;

import com.forgebingo.raidfinder.core.Models.Alert;
import com.forgebingo.raidfinder.core.Models.Listing;
import java.util.Collection;

/** Which new parties a player's alerts ask to hear about. */
public final class Alerts
{
	/** Most alerts a player can keep. */
	public static final int MAX = 10;

	private Alerts()
	{
	}

	/** Whether a party matches an alert: every field the alert sets must agree. */
	public static boolean matches(Alert a, Listing l)
	{
		if (a == null || l == null)
		{
			return false;
		}
		if (!empty(a.raid) && !a.raid.equals(l.raid))
		{
			return false;
		}
		if (!empty(a.mode) && !a.mode.equals(l.mode))
		{
			return false;
		}
		if (!empty(a.region) && !a.region.equals(l.region))
		{
			return false;
		}
		if (!empty(a.role))
		{
			// The party asked for that role and nobody has it yet.
			return l.roles != null && l.roles.contains(a.role) && (l.roleHolders == null || !l.roleHolders.containsKey(a.role));
		}
		return true;
	}

	public static boolean any(Collection<Alert> alerts, Listing l)
	{
		for (Alert a : alerts)
		{
			if (matches(a, l))
			{
				return true;
			}
		}
		return false;
	}

	/** Whether a party is open to learners: it says it teaches, or welcomes learners. */
	public static boolean forLearners(Listing l)
	{
		return l != null && l.tags != null && (l.tags.contains("teaching") || l.tags.contains("learners"));
	}

	private static boolean empty(String s)
	{
		return s == null || s.isEmpty();
	}
}
