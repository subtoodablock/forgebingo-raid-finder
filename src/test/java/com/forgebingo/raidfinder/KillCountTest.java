package com.forgebingo.raidfinder;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class KillCountTest
{
	@Test
	public void unrankedIsUnknownNotZero()
	{
		assertEquals(-1, ForgeBingoRaidFinderPlugin.sumKc(-1, -1));
		assertEquals(40, ForgeBingoRaidFinderPlugin.sumKc(40, -1));
		assertEquals(12, ForgeBingoRaidFinderPlugin.sumKc(-1, 12));
		assertEquals(52, ForgeBingoRaidFinderPlugin.sumKc(40, 12));
		assertEquals(0, ForgeBingoRaidFinderPlugin.sumKc(0, -1));
	}
}
