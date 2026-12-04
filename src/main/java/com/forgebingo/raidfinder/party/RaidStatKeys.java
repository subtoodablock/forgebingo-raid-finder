package com.forgebingo.raidfinder.party;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

/**
 * Where RuneLite's chat commands plugin keeps raid kill counts ("killcount" settings)
 * and personal bests ("personalbest" settings, in seconds), by lower-case name.
 */
public final class RaidStatKeys
{
	private RaidStatKeys()
	{
	}

	/** Each raid's names in the game: the main one first, then its other modes. */
	static final Map<String, String[]> NAMES = new LinkedHashMap<>();

	static
	{
		NAMES.put("COX", new String[]{"chambers of xeric", "chambers of xeric challenge mode"});
		NAMES.put("TOB", new String[]{"theatre of blood", "theatre of blood hard mode", "theatre of blood entry mode", "theatre of blood story mode"});
		NAMES.put("TOA", new String[]{"tombs of amascut", "tombs of amascut expert mode", "tombs of amascut entry mode"});
		NAMES.put("TFA", new String[]{"fractured archive"});
	}

	/** Kill counts by raid id, every mode added up. A raid with no count is left out. */
	public static Map<String, Integer> killCounts(Function<String, Integer> lookup)
	{
		final Map<String, Integer> out = new LinkedHashMap<>();
		for (Map.Entry<String, String[]> e : NAMES.entrySet())
		{
			int total = 0;
			boolean any = false;
			for (String name : e.getValue())
			{
				final Integer v = lookup.apply(name);
				if (v != null && v > 0)
				{
					total += v;
					any = true;
				}
			}
			if (any)
			{
				out.put(e.getKey(), total);
			}
		}
		return out;
	}

	/**
	 * Normal-mode personal bests by raid id, for this party size when RuneLite has one,
	 * otherwise its overall best. A raid with no time is left out.
	 */
	public static Map<String, Double> personalBests(int size, Function<String, Double> lookup)
	{
		final Map<String, Double> out = new LinkedHashMap<>();
		for (Map.Entry<String, String[]> e : NAMES.entrySet())
		{
			final String main = e.getValue()[0];
			Double v = lookup.apply(main + " " + teamSize(e.getKey(), size));
			if (v == null || v <= 0)
			{
				v = lookup.apply(main);
			}
			if (v != null && v > 0)
			{
				out.put(e.getKey(), v);
			}
		}
		return out;
	}

	/** How the chat commands plugin names a team size: "solo", "4 players", "11-15 players". */
	static String teamSize(String raid, int size)
	{
		if (size <= 1)
		{
			return "solo";
		}
		if ("COX".equals(raid) && size > 10)
		{
			return size <= 15 ? "11-15 players" : size <= 23 ? "16-23 players" : "24+ players";
		}
		return size + " players";
	}

	/** Seconds as the game shows times: 18:32, or 1:02:05. */
	public static String time(double seconds)
	{
		final long s = Math.round(seconds);
		return s >= 3600 ? String.format("%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60) : String.format("%d:%02d", s / 60, s % 60);
	}
}
