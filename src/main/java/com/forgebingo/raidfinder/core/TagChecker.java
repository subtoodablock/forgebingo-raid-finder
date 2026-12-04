package com.forgebingo.raidfinder.core;

import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.core.Models.Tag;

/** Decides whether a player's items meet a requirement tag. */
public final class TagChecker
{
	public enum Result
	{
		/** Worn or carried. */
		MET,
		/** Not worn or carried, but in the bank the last time it was opened. */
		BANKED,
		/** The requirement is not met. */
		MISSING,
		/** Nothing to check automatically: the leader decides, or the tag only describes the party. */
		UNCHECKED
	}

	private TagChecker()
	{
	}

	public static boolean isMet(Result r)
	{
		return r == Result.MET || r == Result.BANKED;
	}

	public static Result check(Tag tag, Gear gear, int kc)
	{
		if (tag == null || tag.kind == null)
		{
			return Result.UNCHECKED;
		}
		switch (tag.kind)
		{
			case "item":
				if (tag.options != null && tag.options.length > 0)
				{
					// A gear level: the level itself or any higher one, in full.
					Result best = Result.MISSING;
					for (int[][] option : tag.options)
					{
						final Result r = checkGroups(option, gear);
						if (r == Result.MET)
						{
							return Result.MET;
						}
						if (r == Result.BANKED)
						{
							best = Result.BANKED;
						}
					}
					return best;
				}
				if (tag.groups == null || tag.groups.length == 0)
				{
					return Result.UNCHECKED;
				}
				return checkGroups(tag.groups, gear);
			case "kc":
				if (kc < 0)
				{
					return Result.UNCHECKED;
				}
				return kc >= tag.kc ? Result.MET : Result.MISSING;
			default:
				return Result.UNCHECKED;
		}
	}

	/** Met when every group has one of its ids worn, carried or (marked BANKED) in the bank. */
	private static Result checkGroups(int[][] groups, Gear gear)
	{
		if (groups == null || groups.length == 0)
		{
			return Result.MISSING;
		}
		boolean banked = false;
		for (int[] group : groups)
		{
			if (gear != null && (contains(gear.worn, group) || contains(gear.inv, group)))
			{
				continue;
			}
			if (gear != null && contains(gear.bank, group))
			{
				banked = true;
				continue;
			}
			return Result.MISSING;
		}
		return banked ? Result.BANKED : Result.MET;
	}

	/** Whether the tag is offered for this raid. */
	public static boolean fits(Tag tag, String raid)
	{
		return tag != null && (tag.raids == null || tag.raids.isEmpty() || tag.raids.contains(raid));
	}

	/** Every item id any item tag looks for: the only banked items worth remembering. */
	public static java.util.Set<Integer> itemIds(java.util.List<Tag> tags)
	{
		final java.util.Set<Integer> ids = new java.util.HashSet<>();
		if (tags != null)
		{
			for (Tag t : tags)
			{
				if ("item".equals(t.kind) && t.groups != null)
				{
					for (int[] g : t.groups)
					{
						for (int id : g)
						{
							ids.add(id);
						}
					}
				}
				if ("item".equals(t.kind) && t.options != null)
				{
					for (int[][] option : t.options)
					{
						for (int[] g : option)
						{
							for (int id : g)
							{
								ids.add(id);
							}
						}
					}
				}
			}
		}
		return ids;
	}

	private static boolean contains(int[] have, int[] want)
	{
		if (have == null)
		{
			return false;
		}
		for (int h : have)
		{
			for (int w : want)
			{
				if (h == w)
				{
					return true;
				}
			}
		}
		return false;
	}
}
