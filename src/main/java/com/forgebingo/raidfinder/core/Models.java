package com.forgebingo.raidfinder.core;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Plain data sent to and from the board server. Field names match the JSON. */
public final class Models
{
	private Models()
	{
	}

	public static class Gear
	{
		/** Worn item ids by equipment slot, -1 for empty. */
		public int[] worn = new int[0];
		/** Inventory item ids, -1 for empty. */
		public int[] inv = new int[0];
		/** Banked items that match a requirement tag, from the last time the bank was open. */
		public int[] bank = new int[0];

		public Gear()
		{
		}

		public Gear(int[] worn, int[] inv)
		{
			this.worn = worn;
			this.inv = inv;
		}
	}

	public static class Tag
	{
		public String id;
		public String label;
		/** "item", "kc", "manual" or "info". */
		public String kind;
		/** Raids the tag is offered for; null or empty means every raid. */
		public List<String> raids;
		/** Item tags: the player needs at least one id from every group. */
		public int[][] groups;
		/**
		 * Gear levels: this level's groups and those of every higher level. Meeting
		 * any one of them in full meets the tag. Null for tags that are not a level.
		 */
		public int[][][] options;
		/** Heading the tag is shown under, such as "Melee armour". */
		public String group;
		/** What else counts, such as "Also met by: Oathplate, Torva". */
		public String note;
		/** Kill count tags: the minimum. */
		public int kc;
	}

	public static class Listing
	{
		public String id;
		public String raid;
		public String mode;
		/** Chambers of Xeric: room ids in the order they are met. Empty when not given. */
		public List<String> layout = new ArrayList<>();
		/** Tombs of Amascut: ids of the invocations that are switched on. */
		public List<String> invocations = new ArrayList<>();
		public int raidLevel;
		public int size;
		public int members;
		/** The leader first, then everyone who joined through the board. */
		public List<String> memberNames = new ArrayList<>();
		/** Role ids the leader asked for. Empty when the party has no roles. */
		public List<String> roles = new ArrayList<>();
		/** Role id to the name of the accepted player who has it. */
		public Map<String, String> roleHolders = new LinkedHashMap<>();
		/** Every place is taken, so the party is off the board for everyone else. */
		public boolean full;
		public int world;
		/** Where the world is hosted, such as "US East". Empty when unknown. */
		public String region = "";
		public String leader;
		public List<String> tags = new ArrayList<>();
		public Gear gear = new Gear();
		public long createdAt;
		/** Seconds since the listing was posted, by the server clock. */
		public int age;
		public boolean mine;
		/** null, "pending", "accepted" or "declined". */
		public String myApplication;
		/** Raids the leader has finished through the board. */
		public int leaderRuns;
	}

	public static class Application
	{
		public String id;
		public String listingId;
		public String name;
		public Gear gear = new Gear();
		/** Role id the applicant picked, or null. */
		public String role;
		/** "pending", "accepted", "joined", "declined", "kicked" or "closed". */
		public String status;
		/** Only present on the applicant's own accepted application. */
		public String passphrase;
		/** The applicant is learning this raid. */
		public boolean learner;
		/** Raids the applicant has finished through the board. */
		public int runs;
		public Listing listing;
	}

	public static class Role
	{
		public String id;
		public String label;
	}

	/** What a leader posts. Also kept on disk so a listing can be put back up after a restart. */
	public static class Post
	{
		public String raid;
		public String mode;
		public int size;
		public int world;
		public List<String> tags = new ArrayList<>();
		public List<String> layout = new ArrayList<>();
		public List<String> invocations = new ArrayList<>();
		public List<String> roles = new ArrayList<>();
	}

	/** A named set of Make party settings the player saved. */
	public static class Preset
	{
		public String name;
		public Post post;
	}

	/** New parties the player wants to hear about. Empty fields match anything. */
	public static class Alert
	{
		public String raid = "";
		public String mode = "";
		public String region = "";
		public String role = "";
	}

	public static class Room
	{
		public String id;
		public String label;
		/** "combat" or "puzzle". */
		public String kind;
	}

	public static class Invocation
	{
		public String id;
		public String label;
		public int level;
		public String group;
	}

	public static class Catalog
	{
		public List<Tag> tags = new ArrayList<>();
		public List<Room> rooms = new ArrayList<>();
		public List<Invocation> invocations = new ArrayList<>();
		/** Groups where only one invocation can be on. */
		public List<String> exclusiveGroups = new ArrayList<>();
		/** Invocation id to the invocation it needs switched on first. */
		public Map<String, String> requires = new LinkedHashMap<>();
		/** World number to where it is hosted. */
		public Map<String, String> worlds = new LinkedHashMap<>();
		/** Raid id to the roles a leader can ask for. */
		public Map<String, List<Role>> roles = new LinkedHashMap<>();
		public Map<String, List<String>> raids = new LinkedHashMap<>();
	}

	public static class ListingsReply
	{
		public List<Listing> listings = new ArrayList<>();
	}

	public static class ListingReply
	{
		public Listing listing;
		public List<Application> applications = new ArrayList<>();
	}

	public static class ApplicationReply
	{
		public Application application;
	}

	public static class ApplicationsReply
	{
		public List<Application> applications = new ArrayList<>();
	}

	public static class ErrorReply
	{
		public String error;
	}
}
