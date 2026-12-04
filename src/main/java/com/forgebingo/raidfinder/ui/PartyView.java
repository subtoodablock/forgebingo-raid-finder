/*
 * Copyright (c) 2020, TheStonedTurtle <https://github.com/TheStonedTurtle>
 * Copyright (c) 2026, ForgeBingo Raid Finder
 * All rights reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 * 1. Redistributions of source code must retain the above copyright notice, this
 *    list of conditions and the following disclaimer.
 * 2. Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS" AND
 * ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE IMPLIED
 * WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE ARE
 * DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE LIABLE FOR
 * ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR CONSEQUENTIAL DAMAGES
 * (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES;
 * LOSS OF USE, DATA, OR PROFITS; OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND
 * ON ANY THEORY OF LIABILITY, WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT
 * (INCLUDING NEGLIGENCE OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS
 * SOFTWARE, EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package com.forgebingo.raidfinder.ui;

import com.google.common.base.Strings;
import com.forgebingo.raidfinder.board.BoardState;
import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.party.PartyCardSettings;
import com.forgebingo.raidfinder.party.data.GameItem;
import com.forgebingo.raidfinder.party.data.PartyPlayer;
import com.forgebingo.raidfinder.party.ui.PlayerPanel;
import java.awt.BorderLayout;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.swing.SwingConstants;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.EmptyBorder;
import lombok.Getter;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.ui.DynamicGridLayout;

/**
 * The party tab: one card per party member, adapted from Hub Party Panel's
 * PartyPanel. Adds the listing's requirement tags under each member.
 */
public class PartyView extends JPanel
{
	@Getter
	private final Map<Long, PlayerPanel> playerPanelMap = new HashMap<>();
	private final Map<Long, JPanel> wrappers = new HashMap<>();
	private final Map<Long, JPanel> tagRows = new HashMap<>();
	private final JPanel basePanel = new JPanel(new DynamicGridLayout(0, 1, 0, 5));
	private final Rs.Text line1 = new Rs.Text("", Rs.small(), Rs.WHITE, SwingConstants.CENTER);
	private final Rs.Text line2 = new Rs.Text("", Rs.small(), Rs.GREY, SwingConstants.CENTER);
	private final JPanel passphraseRow = new JPanel(new BorderLayout());
	private final Rs.Text pingLine = new Rs.Text("", Rs.small(), Rs.GREY, SwingConstants.CENTER);
	private final JPanel bottom = new JPanel();
	private String copiedNote = "";
	/** Shown in the member area while it is empty, saying how the party works. */
	private final JPanel help = new JPanel();

	private final Supplier<Map<Long, PartyPlayer>> members;
	private final PartyControls controls;
	private final Supplier<BoardState> board;
	private final PartyCardSettings settings;
	private final SpriteManager spriteManager;
	private final ItemManager itemManager;

	public PartyView(Supplier<Map<Long, PartyPlayer>> members, PartyControls controls, Supplier<BoardState> board,
		PartyCardSettings settings, SpriteManager spriteManager, ItemManager itemManager)
	{
		this.members = members;
		this.controls = controls;
		this.board = board;
		this.settings = settings;
		this.spriteManager = spriteManager;
		this.itemManager = itemManager;
		// Drawn in the same stone style as the board.
		setLayout(new BorderLayout());
		setOpaque(true);
		setBackground(Rs.FRAME);
		setBorder(new EmptyBorder(4, 5, 5, 5));

		final JPanel top = new JPanel();
		top.setLayout(new javax.swing.BoxLayout(top, javax.swing.BoxLayout.Y_AXIS));
		top.setOpaque(false);
		top.add(new Rs.Title("Your party"));
		top.add(line1);
		top.add(line2);
		passphraseRow.setOpaque(false);
		passphraseRow.setBorder(new EmptyBorder(3, 0, 0, 0));
		top.add(passphraseRow);
		top.add(pingLine);
		top.add(javax.swing.Box.createVerticalStrut(3));
		add(top, BorderLayout.NORTH);

		bottom.setLayout(new javax.swing.BoxLayout(bottom, javax.swing.BoxLayout.Y_AXIS));
		bottom.setOpaque(false);
		bottom.setBorder(new EmptyBorder(3, 0, 0, 0));
		add(bottom, BorderLayout.SOUTH);

		basePanel.setOpaque(false);
		basePanel.setBorder(new EmptyBorder(3, 3, 3, 3));
		final JPanel anchor = new JPanel(new BorderLayout());
		anchor.setBackground(Rs.LIST);
		anchor.add(basePanel, BorderLayout.NORTH);
		final JScrollPane scroll = new JScrollPane(anchor);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(javax.swing.BorderFactory.createLineBorder(Rs.FRAME_DARK));
		scroll.getViewport().setBackground(Rs.LIST);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		add(scroll, BorderLayout.CENTER);

		help.setLayout(new javax.swing.BoxLayout(help, javax.swing.BoxLayout.Y_AXIS));
		help.setOpaque(false);
		help.setBorder(new EmptyBorder(8, 2, 8, 2));
		updateParty();
	}

	/** Fills the empty member area with a few lines on how it works. */
	private void renderHelp(boolean in)
	{
		help.removeAll();
		final String[][] lines = in
			? new String[][]{{"Members show up here as they join.", ""}, {"", ""},
				{"Give friends the passphrase above.", ""}, {"They press Join party and type it.", ""}, {"", ""},
				{"You will see each other's gear,", ""}, {"inventory, prayers and stats.", ""}}
			: new String[][]{{"How a party works", "title"}, {"", ""},
				{"1. Press Make party.", ""}, {"2. Give friends the passphrase.", ""}, {"3. They press Join party and type it.", ""}, {"", ""},
				{"Everyone then sees each other's", ""}, {"gear, inventory, prayers and stats,", ""},
				{"and can ping tiles in the game.", ""}, {"", ""},
				{"Looking for a raid group instead?", "grey"}, {"Use the Board tab.", "grey"}};
		for (String[] line : lines)
		{
			help.add(new Rs.Text(line[0], "title".equals(line[1]) ? Rs.bold() : Rs.small(),
				"title".equals(line[1]) ? Rs.ORANGE : "grey".equals(line[1]) ? Rs.GREY : Rs.WHITE, SwingConstants.CENTER));
		}
		help.revalidate();
	}

	public void clearSidebar()
	{
		basePanel.removeAll();
		playerPanelMap.clear();
		wrappers.clear();
		tagRows.clear();
		basePanel.revalidate();
		basePanel.repaint();
	}

	public void renderSidebar()
	{
		final List<PartyPlayer> players = members.get().values().stream()
			.filter(p -> p.getMember() != null)
			.sorted(Comparator.comparing(o -> Strings.isNullOrEmpty(o.getUsername()) ? o.getMember().getDisplayName() : o.getUsername()))
			.collect(Collectors.toList());
		for (final PartyPlayer player : players)
		{
			drawPlayerPanel(player, false);
		}
		updateParty();
		basePanel.revalidate();
		basePanel.repaint();
	}

	/** Each member's raid kill counts and personal bests, by member id; null when not sent yet. */
	private java.util.function.Function<Long, com.forgebingo.raidfinder.party.data.events.RpfRaidStats> raidStats = id -> null;

	public void setRaidStats(java.util.function.Function<Long, com.forgebingo.raidfinder.party.data.events.RpfRaidStats> raidStats)
	{
		this.raidStats = raidStats;
	}

	public void drawPlayerPanel(PartyPlayer player, boolean hasBreakingBannerChange)
	{
		if (player.getMember() == null)
		{
			return;
		}
		final long id = player.getMember().getMemberId();
		PlayerPanel panel = playerPanelMap.get(id);
		if (panel != null)
		{
			panel.updatePlayerData(player, true);
			drawTags(id, player);
			return;
		}

		panel = new PlayerPanel(player, settings, spriteManager, itemManager);
		playerPanelMap.put(id, panel);
		panel.updatePlayerData(player, hasBreakingBannerChange);

		final JPanel wrapper = new JPanel(new BorderLayout());
		final JPanel tagRow = new JPanel(new BorderLayout());
		tagRow.setBackground(Rs.FIELD);
		wrapper.add(panel, BorderLayout.CENTER);
		wrapper.add(tagRow, BorderLayout.SOUTH);
		wrappers.put(id, wrapper);
		tagRows.put(id, tagRow);
		drawTags(id, player);

		basePanel.add(wrapper);
		updateParty();
		basePanel.revalidate();
		basePanel.repaint();
	}

	/** Redraws the requirement ticks under every member, after the listing changes. */
	public void refreshTags()
	{
		members.get().forEach((id, player) -> drawTags(id, player));
		updateParty();
	}

	private void drawTags(long id, PartyPlayer player)
	{
		final JPanel row = tagRows.get(id);
		if (row == null)
		{
			return;
		}
		row.removeAll();
		final BoardState s = board.get();
		final com.forgebingo.raidfinder.core.Models.Listing listing = s.partyListing();
		final String name = player.getUsername();
		if (listing != null && name != null)
		{
			final boolean leader = com.forgebingo.raidfinder.board.BoardState.plain(name).equalsIgnoreCase(listing.leader);
			final String role = leader ? null : s.roleOf(name);
			if (leader || role != null)
			{
				final Rs.Field who = new Rs.Field(leader ? "Party leader" : s.roleLabel(listing.raid, role), null)
					.icon(leader ? Icons.crown() : Icons.role(role)).colors(leader ? Rs.YELLOW : Rs.WHITE, Rs.WHITE);
				row.add(who, BorderLayout.NORTH);
			}
		}
		final List<String> tags = s.partyTags().stream()
			.filter(t -> s.tag(t) != null && "item".equals(s.tag(t).kind))
			.collect(Collectors.toList());
		if (!tags.isEmpty() && settings.showRequirementTicks())
		{
			final JPanel chips = Widgets.chips(tags, s::tag, gearOf(player), -1);
			chips.setBorder(new EmptyBorder(3, 4, 4, 4));
			row.add(chips, BorderLayout.CENTER);
		}
		final String stats = settings.showRaidStats() ? statsLine(raidStats.apply(id), listing == null ? null : listing.raid) : null;
		if (stats != null)
		{
			final Rs.Text line = new Rs.Text(stats, Rs.small(), Rs.ORANGE, SwingConstants.LEFT);
			line.setBorder(new EmptyBorder(1, 5, 2, 4));
			row.add(line, BorderLayout.SOUTH);
		}
		row.revalidate();
		row.repaint();
	}

	private static final String[][] RAID_NAMES = {{"COX", "CoX"}, {"TOB", "ToB"}, {"TOA", "ToA"}, {"TFA", "TFA"}};

	/**
	 * One line of raid stats: for the party's raid, its kill count and personal best at
	 * this party size; with no raid picked, every raid's kill count.
	 */
	static String statsLine(com.forgebingo.raidfinder.party.data.events.RpfRaidStats stats, String raid)
	{
		if (stats == null || stats.getKc() == null || stats.getPb() == null)
		{
			return null;
		}
		final List<String> parts = new java.util.ArrayList<>();
		for (String[] r : RAID_NAMES)
		{
			if (raid != null && !raid.equals(r[0]))
			{
				continue;
			}
			final Integer kc = stats.getKc().get(r[0]);
			final Double pb = stats.getPb().get(r[0]);
			if (raid != null)
			{
				parts.add(r[1] + ": " + (kc == null ? "no" : kc) + " KC"
					+ (pb == null ? "" : ", PB " + com.forgebingo.raidfinder.party.RaidStatKeys.time(pb)
					+ (stats.getSize() <= 1 ? " solo" : " (" + stats.getSize() + ")")));
			}
			else if (kc != null)
			{
				parts.add(r[1] + " " + kc);
			}
		}
		if (parts.isEmpty())
		{
			return null;
		}
		return raid != null ? parts.get(0) : "KC: " + String.join(", ", parts);
	}

	private static Gear gearOf(PartyPlayer player)
	{
		return new Gear(ids(player.getEquipment()), ids(player.getInventory()));
	}

	private static int[] ids(GameItem[] items)
	{
		if (items == null)
		{
			return new int[0];
		}
		final int[] out = new int[items.length];
		for (int i = 0; i < items.length; i++)
		{
			out[i] = items[i] == null ? -1 : items[i].getId();
		}
		return out;
	}

	public void removePartyPlayer(final PartyPlayer player)
	{
		if (player == null || player.getMember() == null)
		{
			return;
		}
		final long id = player.getMember().getMemberId();
		playerPanelMap.remove(id);
		tagRows.remove(id);
		final JPanel wrapper = wrappers.remove(id);
		if (wrapper != null)
		{
			basePanel.remove(wrapper);
			basePanel.revalidate();
			basePanel.repaint();
		}
		updateParty();
	}

	public void updatePartyMembersExpand(boolean expand)
	{
		for (PlayerPanel panel : playerPanelMap.values())
		{
			panel.setShowInfo(expand);
			panel.getBanner().setExpandIcon(expand);
			panel.updatePanel();
		}
	}

	public void updateParty()
	{
		final boolean in = controls.inParty();
		renderControls(in);
		renderHelp(in);
		if (playerPanelMap.isEmpty())
		{
			if (help.getParent() != basePanel)
			{
				basePanel.add(help);
			}
		}
		else
		{
			basePanel.remove(help);
		}
		basePanel.revalidate();
		basePanel.repaint();
		if (!in)
		{
			line1.set("You are not in a party.", Rs.WHITE);
			line2.set("Make one, join a friend's, or use the Board.", Rs.GREY);
		}
		else if (playerPanelMap.isEmpty())
		{
			line1.set("You are in a party.", Rs.WHITE);
			line2.set("Waiting for other members.", Rs.GREY);
		}
		else
		{
			line1.set(playerPanelMap.size() + 1 + " in the party", Rs.WHITE);
			line2.set("Click a member for their gear.", Rs.GREY);
		}
	}

	/** Party controls, so the tab works on its own like a party panel. */
	private void renderControls(boolean in)
	{
		passphraseRow.removeAll();
		bottom.removeAll();
		final String hint = controls.pingHint();
		pingLine.set(in ? hint : "", Rs.GREY);
		pingLine.setVisible(in && !hint.isEmpty());
		if (in)
		{
			final String pass = controls.passphrase();
			final String shown = settings.showPartyPassphrase() ? pass : "hidden - click to copy";
			final Rs.Field field = new Rs.Field("Passphrase", copiedNote.isEmpty() ? shown : copiedNote).onClick(() ->
			{
				java.awt.Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new java.awt.datatransfer.StringSelection(pass), null);
				copiedNote = "copied - share it with friends";
				updateParty();
				final javax.swing.Timer reset = new javax.swing.Timer(2500, e ->
				{
					copiedNote = "";
					updateParty();
				});
				reset.setRepeats(false);
				reset.start();
			}).named("passphrase");
			field.setToolTipText("Click to copy. Friends join with Join party on their Party tab.");
			passphraseRow.add(field);
			if (settings.showPartyControls())
			{
				final Rs.Button leave = new Rs.Button("Leave party").color(Rs.RED);
				leave.addActionListener(e -> controls.leave());
				bottom.add(leave);
			}
		}
		else if (settings.showPartyControls())
		{
			final JPanel two = new JPanel(new java.awt.GridLayout(1, 2, 3, 0));
			two.setOpaque(false);
			final Rs.Button create = new Rs.Button("Make party").color(Rs.GREEN);
			create.setToolTipText("Start a party and get a passphrase to give friends");
			create.setName("party-create");
			create.addActionListener(e -> controls.create());
			final Rs.Button join = new Rs.Button("Join party");
			join.setToolTipText("Join a friend's party with their passphrase");
			join.addActionListener(e -> askToJoin());
			two.add(create);
			two.add(join);
			two.setMaximumSize(new java.awt.Dimension(Integer.MAX_VALUE, 22));
			final String last = controls.lastPassphrase();
			if (!last.isEmpty())
			{
				final Rs.Button rejoin = new Rs.Button("Rejoin last party").font(Rs.small());
				rejoin.setToolTipText("Rejoin " + last);
				rejoin.addActionListener(e -> controls.join(last));
				bottom.add(rejoin);
				bottom.add(javax.swing.Box.createVerticalStrut(3));
			}
			bottom.add(two);
		}
		passphraseRow.revalidate();
		bottom.revalidate();
		bottom.repaint();
	}

	private void askToJoin()
	{
		final String typed = javax.swing.JOptionPane.showInputDialog(this, "Your friend's party passphrase:", "Join party",
			javax.swing.JOptionPane.PLAIN_MESSAGE);
		if (typed == null)
		{
			return;
		}
		final String pass = typed.trim().replace(' ', '-').toLowerCase(java.util.Locale.ROOT);
		if (!pass.matches("[a-z0-9-]{1,80}"))
		{
			javax.swing.JOptionPane.showMessageDialog(this, "A passphrase uses only letters, numbers and dashes.",
				"Join party", javax.swing.JOptionPane.WARNING_MESSAGE);
			return;
		}
		controls.join(pass);
	}

	public void updateDisplayVirtualLevels()
	{
		playerPanelMap.values().forEach(PlayerPanel::updateDisplayVirtualLevels);
	}

	public void updateDisplayPlayerWorlds()
	{
		playerPanelMap.values().forEach(PlayerPanel::updateDisplayPlayerWorlds);
	}
}
