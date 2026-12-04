package com.forgebingo.raidfinder.core;

import static org.junit.Assert.assertEquals;

import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.core.Models.Tag;
import com.forgebingo.raidfinder.core.TagChecker.Result;
import org.junit.Test;

public class TagCheckerTest
{
	private static Tag item(int[]... groups)
	{
		final Tag t = new Tag();
		t.kind = "item";
		t.groups = groups;
		return t;
	}

	private static Tag kc(int min)
	{
		final Tag t = new Tag();
		t.kind = "kc";
		t.kc = min;
		return t;
	}

	@Test
	public void itemCountsWhetherWornOrCarried()
	{
		final Tag scythe = item(new int[]{22325, 22486});
		assertEquals(Result.MET, TagChecker.check(scythe, new Gear(new int[]{-1, 22325}, new int[0]), -1));
		assertEquals(Result.MET, TagChecker.check(scythe, new Gear(new int[0], new int[]{-1, 22486}), -1));
		assertEquals(Result.MISSING, TagChecker.check(scythe, new Gear(new int[]{4151}, new int[]{385}), -1));
	}

	@Test
	public void setNeedsOnePieceFromEveryGroup()
	{
		final Tag torva = item(new int[]{26382, 28254}, new int[]{26384, 28256}, new int[]{26386, 28258});
		assertEquals(Result.MET, TagChecker.check(torva, new Gear(new int[]{26382, 28256}, new int[]{26386}), -1));
		assertEquals(Result.MISSING, TagChecker.check(torva, new Gear(new int[]{26382, 26384}, new int[0]), -1));
	}

	@Test
	public void killCountComparesWithTheMinimum()
	{
		assertEquals(Result.MET, TagChecker.check(kc(50), new Gear(), 50));
		assertEquals(Result.MISSING, TagChecker.check(kc(50), new Gear(), 49));
		assertEquals(Result.UNCHECKED, TagChecker.check(kc(50), new Gear(), -1));
	}

	@Test
	public void bankedItemsCountButAreMarkedAsBanked()
	{
		final Tag scythe = item(new int[]{22325});
		final Gear g = new Gear(new int[]{4151}, new int[0]);
		g.bank = new int[]{22325};
		assertEquals(Result.BANKED, TagChecker.check(scythe, g, -1));
		assertEquals(true, TagChecker.isMet(Result.BANKED));

		// A set where one piece is worn and the rest are banked is met, from the bank.
		final Tag torva = item(new int[]{1}, new int[]{2}, new int[]{3});
		final Gear mixed = new Gear(new int[]{1}, new int[]{2});
		mixed.bank = new int[]{3};
		assertEquals(Result.BANKED, TagChecker.check(torva, mixed, -1));
		mixed.bank = new int[0];
		assertEquals(Result.MISSING, TagChecker.check(torva, mixed, -1));
	}

	@Test
	public void tagsFitTheirRaidsAndInfoTagsAreNeverChecked()
	{
		final Tag shadow = item(new int[]{27275});
		shadow.raids = java.util.Arrays.asList("TOA", "TFA");
		assertEquals(true, TagChecker.fits(shadow, "TOA"));
		assertEquals(false, TagChecker.fits(shadow, "TOB"));
		assertEquals(true, TagChecker.fits(kc(50), "TOB"));

		final Tag ffa = new Tag();
		ffa.kind = "info";
		assertEquals(Result.UNCHECKED, TagChecker.check(ffa, new Gear(), 500));
		assertEquals(java.util.Collections.singleton(27275), TagChecker.itemIds(java.util.Arrays.asList(shadow, ffa, kc(5))));
	}

	/** A gear level: its own pieces, then each higher level's. */
	private static Tag level(int[][]... levels)
	{
		final Tag t = new Tag();
		t.kind = "item";
		t.groups = levels[0];
		t.options = levels;
		return t;
	}

	private static final int[][] BANDOS = {{11832, 26718}, {11834, 26719}};
	private static final int[][] TORVA = {{26382}, {26384}, {26386}};
	private static final int[][] AYAK = {{31113, 31115}};
	private static final int[][] SHADOW = {{27275, 27277}};

	@Test
	public void aHigherLevelMeetsALowerRequirement()
	{
		final Tag bandosPlus = level(BANDOS, TORVA);
		assertEquals(Result.MET, TagChecker.check(bandosPlus, new Gear(new int[]{26382, 26384, 26386}, new int[0]), -1));
		assertEquals(Result.MET, TagChecker.check(bandosPlus, new Gear(new int[]{11832, 11834}, new int[0]), -1));
		assertResult(Result.MET, TagChecker.check(bandosPlus, new Gear(new int[]{26718}, new int[]{11834}), -1), "ornament");

		final Tag ayakPlus = level(AYAK, SHADOW);
		assertEquals(Result.MET, TagChecker.check(ayakPlus, new Gear(new int[]{27275}, new int[0]), -1));
		assertResult(Result.MET, TagChecker.check(ayakPlus, new Gear(new int[0], new int[]{27277}), -1), "uncharged");
	}

	@Test
	public void aLowerLevelDoesNotMeetAHigherOne()
	{
		final Tag torva = level(TORVA);
		assertEquals(Result.MISSING, TagChecker.check(torva, new Gear(new int[]{11832, 11834}, new int[0]), -1));
		final Tag shadow = level(SHADOW);
		assertEquals(Result.MISSING, TagChecker.check(shadow, new Gear(new int[]{31113}, new int[0]), -1));
	}

	@Test
	public void aLevelNeedsOneWholeSetNotMixedPieces()
	{
		// Torva helm with a Bandos chestplate and no legs is neither set.
		final Tag bandosPlus = level(BANDOS, TORVA);
		assertEquals(Result.MISSING, TagChecker.check(bandosPlus, new Gear(new int[]{26382, 11832}, new int[0]), -1));
	}

	@Test
	public void aHigherLevelInTheBankCounts()
	{
		final Tag bandosPlus = level(BANDOS, TORVA);
		final Gear g = new Gear(new int[0], new int[0]);
		g.bank = new int[]{26382, 26384, 26386};
		assertEquals(Result.BANKED, TagChecker.check(bandosPlus, g, -1));
		g.worn = new int[]{11832, 11834};
		assertResult(Result.MET, TagChecker.check(bandosPlus, g, -1), "worn beats banked");
		org.junit.Assert.assertTrue("higher-level pieces are remembered from the bank",
			TagChecker.itemIds(java.util.Collections.singletonList(bandosPlus)).contains(26386));
	}

	private static void assertResult(Result expected, Result actual, String why)
	{
		org.junit.Assert.assertEquals(why, expected, actual);
	}

	@Test
	public void manualAndUnknownTagsAreLeftToTheLeader()
	{
		final Tag bis = new Tag();
		bis.kind = "manual";
		assertEquals(Result.UNCHECKED, TagChecker.check(bis, new Gear(), 500));
		assertEquals(Result.UNCHECKED, TagChecker.check(null, new Gear(), 500));
		assertEquals(Result.UNCHECKED, TagChecker.check(item(), new Gear(), 500));
		assertEquals(Result.MISSING, TagChecker.check(item(new int[]{1}), null, 500));
	}
}
