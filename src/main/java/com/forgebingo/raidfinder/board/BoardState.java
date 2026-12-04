package com.forgebingo.raidfinder.board;

import com.forgebingo.raidfinder.core.Models.Application;
import com.forgebingo.raidfinder.core.Models.Catalog;
import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.core.Models.Listing;
import com.forgebingo.raidfinder.core.Models.Tag;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Everything the board screen draws. Only touched on the Swing thread. */
public class BoardState
{
	public boolean optedIn;
	public boolean loggedIn;
	/** Shown under the controls; empty when there is nothing to say. */
	public String message = "";
	/** Read from the client thread too, when remembering bank items. */
	public volatile Catalog catalog;
	/** "" for all raids. */
	public String raidFilter = "";
	/** "" for every region. */
	public String regionFilter = "";
	/** Lower-case names whose parties and applications the player has hidden. */
	public Set<String> hidden = new HashSet<>();
	/** A listing that was up when RuneLite closed, which can be put back up. */
	public com.forgebingo.raidfinder.core.Models.Post savedListing;
	/** Kill counts the leader looked up for each applicant, by application id. */
	public Map<String, Integer> applicantKc = new HashMap<>();
	/** The role the player will apply with, by listing id. */
	public Map<String, String> applyRole = new HashMap<>();
	public List<Listing> listings = new ArrayList<>();
	public Listing myListing;
	public List<Application> applicants = new ArrayList<>();
	/** My applications, by listing id. */
	public Map<String, Application> myApplications = new HashMap<>();
	/** Listings whose party I have joined this session. */
	public Set<String> joined = new HashSet<>();
	/** My own worn and carried items, for the ticks on other people's listings. */
	public Gear myGear;
	/** The world the player is on; 0 when not logged in. */
	public int myWorld;
	/** My kill counts by raid id; missing when not looked up yet. */
	public Map<String, Integer> myKc = new HashMap<>();
	/** "I'm learning": applications say so, and parties for learners are listed first. */
	public boolean learning;
	/** New parties the player wants to be told about. */
	public List<com.forgebingo.raidfinder.core.Models.Alert> alerts = new ArrayList<>();

	public Tag tag(String id)
	{
		if (catalog != null)
		{
			for (Tag t : catalog.tags)
			{
				if (t.id.equals(id))
				{
					return t;
				}
			}
		}
		return null;
	}

	public String myRegion()
	{
		return catalog == null ? "" : catalog.worlds.getOrDefault(String.valueOf(myWorld), "");
	}

	public String roleLabel(String raid, String roleId)
	{
		if (catalog != null && catalog.roles.get(raid) != null)
		{
			for (com.forgebingo.raidfinder.core.Models.Role r : catalog.roles.get(raid))
			{
				if (r.id.equals(roleId))
				{
					return r.label;
				}
			}
		}
		return roleId;
	}

	/** The listing of the party the player is in through the board: their own, or one they joined. */
	public com.forgebingo.raidfinder.core.Models.Listing partyListing()
	{
		if (myListing != null)
		{
			return myListing;
		}
		for (Application a : myApplications.values())
		{
			if (a.listing != null && joined.contains(a.listingId))
			{
				return a.listing;
			}
		}
		return null;
	}

	/** The role a party member took, or null. */
	public String roleOf(String raw)
	{
		final String name = plain(raw);
		if (name == null)
		{
			return null;
		}
		if (myListing != null)
		{
			for (Application a : applicants)
			{
				if (name.equalsIgnoreCase(a.name))
				{
					return a.role;
				}
			}
			return null;
		}
		final com.forgebingo.raidfinder.core.Models.Listing l = partyListing();
		if (l != null)
		{
			for (Map.Entry<String, String> e : l.roleHolders.entrySet())
			{
				if (name.equalsIgnoreCase(e.getValue()))
				{
					return e.getKey();
				}
			}
		}
		return null;
	}

	public boolean isHidden(String name)
	{
		return name != null && hidden.contains(plain(name).toLowerCase());
	}

	/** A name as the board keeps it: the game's non-breaking spaces made plain. */
	public static String plain(String name)
	{
		return name == null ? null : name.replace(' ', ' ').trim();
	}

	public int myKc(String raid)
	{
		final Integer v = myKc.get(raid);
		return v == null ? -1 : v;
	}

	/** Tags of the party I am in through the board, or an empty list. */
	public List<String> partyTags()
	{
		if (myListing != null)
		{
			return myListing.tags;
		}
		for (Application a : myApplications.values())
		{
			if (a.listing != null && joined.contains(a.listingId))
			{
				return a.listing.tags;
			}
		}
		return new ArrayList<>();
	}
}
