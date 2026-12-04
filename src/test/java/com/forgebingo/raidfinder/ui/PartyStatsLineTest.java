package com.forgebingo.raidfinder.ui;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

import com.forgebingo.raidfinder.party.data.events.RpfRaidStats;
import java.util.LinkedHashMap;
import java.util.Map;
import org.junit.Test;

public class PartyStatsLineTest
{
	@Test
	public void showsThePartysRaidOrEveryKillCount()
	{
		final Map<String, Integer> kc = new LinkedHashMap<>();
		kc.put("COX", 120);
		kc.put("TOB", 45);
		final Map<String, Double> pb = new LinkedHashMap<>();
		pb.put("TOB", 1112.0);
		final RpfRaidStats stats = new RpfRaidStats(kc, pb, 4);
		assertEquals("ToB: 45 KC, PB 18:32 (4)", PartyView.statsLine(stats, "TOB"));
		assertEquals("CoX: 120 KC", PartyView.statsLine(stats, "COX"));
		assertEquals("ToA: no KC", PartyView.statsLine(stats, "TOA"));
		assertEquals("KC: CoX 120, ToB 45", PartyView.statsLine(stats, null));
		assertNull(PartyView.statsLine(null, "TOB"));
		assertNull(PartyView.statsLine(new RpfRaidStats(new LinkedHashMap<>(), new LinkedHashMap<>(), 1), null));
	}
}
