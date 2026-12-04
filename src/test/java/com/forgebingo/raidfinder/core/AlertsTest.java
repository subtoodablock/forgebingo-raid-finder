package com.forgebingo.raidfinder.core;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.forgebingo.raidfinder.core.Models.Alert;
import com.forgebingo.raidfinder.core.Models.Listing;
import com.forgebingo.raidfinder.party.RaidStatKeys;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import org.junit.Test;

public class AlertsTest
{
	private static Listing tob()
	{
		final Listing l = new Listing();
		l.raid = "TOB";
		l.mode = "Hard Mode";
		l.region = "US East";
		l.roles = Arrays.asList("mage", "mfrz");
		l.roleHolders.put("mfrz", "Someone");
		l.tags = Arrays.asList("scythe");
		return l;
	}

	private static Alert alert(String raid, String mode, String region, String role)
	{
		final Alert a = new Alert();
		a.raid = raid;
		a.mode = mode;
		a.region = region;
		a.role = role;
		return a;
	}

	@Test
	public void anEmptyFieldMatchesAnything()
	{
		assertTrue(Alerts.matches(alert("", "", "", ""), tob()));
		assertTrue(Alerts.matches(alert("TOB", "", "US East", ""), tob()));
		assertFalse(Alerts.matches(alert("COX", "", "", ""), tob()));
		assertFalse(Alerts.matches(alert("TOB", "Normal", "", ""), tob()));
		assertFalse(Alerts.matches(alert("", "", "Germany", ""), tob()));
	}

	@Test
	public void aRoleMatchesOnlyWhileItIsOpen()
	{
		assertTrue(Alerts.matches(alert("TOB", "", "", "mage"), tob()));
		assertFalse("taken", Alerts.matches(alert("TOB", "", "", "mfrz"), tob()));
		assertFalse("not asked for", Alerts.matches(alert("TOB", "", "", "ranger"), tob()));
	}

	@Test
	public void learnerPartiesTeachOrWelcomeLearners()
	{
		final Listing l = tob();
		assertFalse(Alerts.forLearners(l));
		l.tags = Arrays.asList("teaching");
		assertTrue(Alerts.forLearners(l));
		l.tags = Arrays.asList("ffa", "learners");
		assertTrue(Alerts.forLearners(l));
	}

	@Test
	public void namesWithTheGamesSpacesMatchPlainOnes()
	{
		final com.forgebingo.raidfinder.board.BoardState s = new com.forgebingo.raidfinder.board.BoardState();
		s.hidden.add("big bob");
		assertTrue(s.isHidden("Big Bob"));
		assertEquals("Big Bob", com.forgebingo.raidfinder.board.BoardState.plain("Big Bob"));
	}

	@Test
	public void raidStatsAddUpModesAndPickTheTeamSize()
	{
		final Map<String, Integer> kc = new HashMap<>();
		kc.put("chambers of xeric", 100);
		kc.put("chambers of xeric challenge mode", 20);
		kc.put("tombs of amascut expert mode", 5);
		final Map<String, Integer> counts = RaidStatKeys.killCounts(kc::get);
		assertEquals(Integer.valueOf(120), counts.get("COX"));
		assertEquals(Integer.valueOf(5), counts.get("TOA"));
		assertFalse("no count, no entry", counts.containsKey("TOB"));

		final Map<String, Double> pb = new HashMap<>();
		pb.put("theatre of blood 4 players", 1112.4);
		pb.put("theatre of blood", 1000.0);
		pb.put("chambers of xeric", 1500.0);
		pb.put("chambers of xeric 11-15 players", 1300.0);
		assertEquals(Double.valueOf(1112.4), RaidStatKeys.personalBests(4, pb::get).get("TOB"));
		assertEquals("no 3-player time: the overall best", Double.valueOf(1000.0), RaidStatKeys.personalBests(3, pb::get).get("TOB"));
		assertEquals(Double.valueOf(1300.0), RaidStatKeys.personalBests(12, pb::get).get("COX"));
		assertEquals("18:32", RaidStatKeys.time(1112.4));
		assertEquals("1:02:05", RaidStatKeys.time(3725));
	}
}
