package com.forgebingo.raidfinder.ui;

import com.forgebingo.raidfinder.board.BoardController;
import com.forgebingo.raidfinder.board.BoardState;
import com.forgebingo.raidfinder.core.Models.Application;
import com.forgebingo.raidfinder.core.Models.Catalog;
import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.core.Models.Invocation;
import com.forgebingo.raidfinder.core.Models.Listing;
import com.forgebingo.raidfinder.core.Models.Post;
import com.forgebingo.raidfinder.core.Models.Preset;
import com.forgebingo.raidfinder.core.Models.Role;
import com.forgebingo.raidfinder.core.Models.Tag;
import com.forgebingo.raidfinder.core.TagChecker;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;

/**
 * The bulletin board, laid out like the game's own raid party boards:
 * a party list, a page per party, and a "Make party" page.
 */
public class BoardPanel extends JPanel
{
	private static final String[] RAID_IDS = {"", "COX", "TOB", "TOA", "TFA"};
	private static final String[] RAID_SHORT = {"All", "CoX", "ToB", "ToA", "TFA"};
	private static final String[] RAID_LONG = {"All raids", "Chambers of Xeric", "Theatre of Blood", "Tombs of Amascut",
		"The Fractured Archive"};

	private final BoardController controller;
	private final ItemIcons icons;
	private final CardLayout cards = new CardLayout();
	private String screen = "list";
	/** The listing whose page is open. */
	private String viewing;
	/** Open the player's own party page as soon as the listing exists. */
	private boolean openMineWhenPosted;
	private final Set<String> open = new HashSet<>();

	// Party list
	private final Rs.Button[] raidTabs = new Rs.Button[RAID_IDS.length];
	private final JPanel listRows = Rs.listBox();
	private final Rs.Text listMessage = new Rs.Text("", Rs.small(), Rs.RED, SwingConstants.CENTER);
	private final Rs.Button makeParty = new Rs.Button("Make party");
	private final JPanel regionRow = new JPanel(new BorderLayout());
	/** "I'm learning" and the alerts, under the region. */
	private final JPanel optionsRow = new JPanel(new GridLayout(1, 2, 2, 0));
	/** The alert being put together on the Alerts page. */
	private com.forgebingo.raidfinder.core.Models.Alert alertDraft = new com.forgebingo.raidfinder.core.Models.Alert();
	/** Regions in the order the filter steps through them. */
	private static final String[] REGIONS = {"US East", "US West", "United Kingdom", "Germany", "Australia", "Brazil",
		"Singapore", "Japan", "South Africa"};

	// Party page (someone else's, or the player's own)
	private final Rs.Title pageTitle = new Rs.Title("");
	private final JPanel pageBody = column();
	private final JPanel pageButtons = new JPanel(new GridLayout(0, 2, 3, 3));
	private final Rs.Text pageMessage = new Rs.Text("", Rs.small(), Rs.RED, SwingConstants.CENTER);
	private final JPanel pageTabs = new JPanel();
	/** "details", "members" or "invocations". */
	private String pageTab = "details";

	// Make party
	private final JPanel formBody = column();
	private final JPanel formTabs = new JPanel();
	/** "party", "needs" or "invocations". */
	private String formTab = "party";
	private int formRaid = 2;
	private int formMode;
	private int formSize = 5;
	/** The world the party will meet on. */
	private int formWorld;
	private final Set<String> formTags = new LinkedHashSet<>();
	/** Chambers of Xeric rooms, in order. */
	private final List<String> formLayout = new ArrayList<>();
	/** Tombs of Amascut invocations that are switched on. */
	private final Set<String> formInvocations = new LinkedHashSet<>();
	/** Roles the leader asks for. */
	private final Set<String> formRoles = new LinkedHashSet<>();

	public BoardPanel(BoardController controller, ItemIcons icons, Runnable optIn)
	{
		this.controller = controller;
		this.icons = icons;
		setLayout(cards);
		add(buildOptIn(optIn), "optin");
		add(buildList(), "list");
		add(buildPage(), "page");
		add(buildForm(), "form");
		render();
	}

	// ------------------------------------------------------------------ screens

	private JComponent buildOptIn(Runnable optIn)
	{
		final JPanel frame = screenFrame();
		final JPanel top = column();
		top.add(new Rs.Title("ForgeBingo Raid Finder"));
		top.add(Box.createVerticalStrut(6));
		for (String line : new String[]{
			"The board is kept on a server", "that is not run by RuneLite.", "",
			"Using it sends that server your", "IP address and, when you post", "or apply, your character name,",
			"world, worn items, inventory, and", "which of the listed raid items", "are in your bank.", "",
			"Only want the party panel?", "Use the Party tab above - it", "works without the board."})
		{
			top.add(new Rs.Text(line, Rs.small(), Rs.WHITE, SwingConstants.CENTER));
		}
		top.add(Box.createVerticalStrut(8));
		final Rs.Button on = new Rs.Button("Turn on the board");
		on.addActionListener(e -> optIn.run());
		top.add(on);
		frame.add(top, BorderLayout.NORTH);
		return frame;
	}

	private JComponent buildList()
	{
		final JPanel frame = screenFrame();

		final JPanel top = column();
		top.add(new Rs.Title("Raiding Parties"));
		final JPanel tabs = new JPanel(new GridLayout(1, RAID_IDS.length, 2, 0));
		tabs.setOpaque(false);
		for (int i = 0; i < RAID_IDS.length; i++)
		{
			final int index = i;
			raidTabs[i] = new Rs.Button(RAID_SHORT[i]).font(Rs.small());
			raidTabs[i].setToolTipText(RAID_LONG[i]);
			raidTabs[i].addActionListener(e -> controller.setRaidFilter(RAID_IDS[index]));
			tabs.add(raidTabs[i]);
		}
		top.add(tabs);
		top.add(Box.createVerticalStrut(2));
		regionRow.setOpaque(false);
		top.add(regionRow);
		top.add(Box.createVerticalStrut(2));
		optionsRow.setOpaque(false);
		top.add(optionsRow);
		top.add(Box.createVerticalStrut(2));
		top.add(new ListHeader());
		frame.add(top, BorderLayout.NORTH);

		listRows.setLayout(new BoxLayout(listRows, BoxLayout.Y_AXIS));
		frame.add(scroll(listRows), BorderLayout.CENTER);

		final JPanel bottom = column();
		bottom.add(Box.createVerticalStrut(3));
		bottom.add(listMessage);
		final JPanel buttons = new JPanel(new GridLayout(1, 2, 3, 0));
		buttons.setOpaque(false);
		final Rs.Button refresh = new Rs.Button("Refresh");
		refresh.addActionListener(e -> controller.refresh());
		makeParty.addActionListener(e ->
		{
			if (controller.state().myListing != null)
			{
				pageTab = "details";
				go("mine");
			}
			else
			{
				openForm();
			}
		});
		buttons.add(refresh);
		buttons.add(makeParty);
		bottom.add(buttons);
		frame.add(bottom, BorderLayout.SOUTH);
		return frame;
	}

	private JComponent buildPage()
	{
		final JPanel frame = screenFrame();
		final JPanel top = column();
		top.add(pageTitle);
		pageTabs.setOpaque(false);
		top.add(pageTabs);
		frame.add(top, BorderLayout.NORTH);
		pageBody.setBorder(new EmptyBorder(3, 0, 0, 0));
		frame.add(scroll(anchorTop(pageBody)), BorderLayout.CENTER);
		final JPanel bottom = column();
		bottom.add(Box.createVerticalStrut(3));
		bottom.add(pageMessage);
		pageButtons.setOpaque(false);
		bottom.add(pageButtons);
		frame.add(bottom, BorderLayout.SOUTH);
		return frame;
	}

	private JComponent buildForm()
	{
		final JPanel frame = screenFrame();
		final JPanel top = column();
		top.add(new Rs.Title("Make party"));
		formTabs.setOpaque(false);
		top.add(formTabs);
		frame.add(top, BorderLayout.NORTH);
		formBody.setBorder(new EmptyBorder(3, 0, 0, 0));
		frame.add(scroll(anchorTop(formBody)), BorderLayout.CENTER);
		final JPanel buttons = new JPanel(new GridLayout(1, 3, 3, 0));
		buttons.setOpaque(false);
		buttons.setBorder(new EmptyBorder(3, 0, 0, 0));
		final Rs.Button advertise = new Rs.Button("Advertise").font(Rs.small());
		final Rs.Button presets = new Rs.Button("Presets").font(Rs.small());
		presets.setName("presets");
		final Rs.Button back = new Rs.Button("Back").font(Rs.small());
		advertise.addActionListener(e ->
		{
			openMineWhenPosted = true;
			controller.post(currentPost());
			go("list");
		});
		presets.addActionListener(e ->
		{
			formTab = "presets".equals(formTab) ? "party" : "presets";
			renderForm();
		});
		back.addActionListener(e -> go("list"));
		buttons.add(advertise);
		buttons.add(presets);
		buttons.add(back);
		frame.add(buttons, BorderLayout.SOUTH);
		return frame;
	}

	// ------------------------------------------------------------------ drawing

	private void go(String name)
	{
		screen = name;
		render();
	}

	/** Redraws from the controller's state. Call on the Swing thread. */
	public void render()
	{
		final BoardState s = controller.state();
		if (!s.optedIn)
		{
			cards.show(this, "optin");
			return;
		}
		if (openMineWhenPosted && s.myListing != null)
		{
			openMineWhenPosted = false;
			pageTab = "members";
			screen = "mine";
		}
		if ("mine".equals(screen) && s.myListing == null)
		{
			screen = "list";
		}
		if ("view".equals(screen) && find(s, viewing) == null)
		{
			screen = "list";
		}

		switch (screen)
		{
			case "mine":
				renderMine(s);
				cards.show(this, "page");
				break;
			case "view":
				renderView(s, find(s, viewing));
				cards.show(this, "page");
				break;
			case "form":
				cards.show(this, "form");
				break;
			case "alerts":
				renderAlerts(s);
				cards.show(this, "page");
				break;
			default:
				renderList(s);
				cards.show(this, "list");
				break;
		}
	}

	private static Listing find(BoardState s, String id)
	{
		for (Listing l : s.listings)
		{
			if (l.id.equals(id))
			{
				return l;
			}
		}
		// A full party the player applied to is not on the shared board.
		final Application a = s.myApplications.get(id);
		return a == null ? null : a.listing;
	}

	private void renderList(BoardState s)
	{
		for (int i = 0; i < RAID_IDS.length; i++)
		{
			raidTabs[i].setActive(RAID_IDS[i].equals(s.raidFilter));
		}
		makeParty.setText(s.myListing != null ? "My party" : "Make party");
		makeParty.color(s.myListing != null ? Rs.YELLOW : Rs.ORANGE);
		makeParty.setEnabled(s.myListing != null || (s.catalog != null && s.loggedIn));
		makeParty.setToolTipText(s.loggedIn || s.myListing != null ? null : "Log in to the game first");
		listMessage.set(s.message, Rs.RED);
		listMessage.setVisible(!s.message.isEmpty());

		regionRow.removeAll();
		final String mine = s.myRegion();
		regionRow.add(new Rs.Field("Region", s.regionFilter.isEmpty()
			? (mine.isEmpty() ? "All" : "All - " + mine + " first") : s.regionFilter).onClick(() ->
		{
			controller.setRegionFilter(nextRegion(s.regionFilter));
		}).named("region"));
		regionRow.revalidate();

		optionsRow.removeAll();
		final Rs.Field learning = new Rs.Field("Learning", null, true, s.learning ? Boolean.TRUE : null).onClick(() -> controller.setLearning(!s.learning))
			.named("learning");
		learning.setToolTipText(s.learning ? "On: your applications say you are learning, and teaching parties come first"
			: "Turn on to tell leaders you are learning, and see teaching parties first");
		optionsRow.add(learning);
		final Rs.Field alerts = new Rs.Field("Alerts", s.alerts.isEmpty() ? "none" : String.valueOf(s.alerts.size())).onClick(() -> go("alerts"))
			.named("alerts");
		alerts.setToolTipText("Get a notification when a party you would join is posted");
		optionsRow.add(alerts);
		optionsRow.revalidate();

		listRows.removeAll();
		if (controller.whatsNew() != null)
		{
			addWhatsNew();
		}
		if (s.savedListing != null && s.myListing == null)
		{
			addSavedBanner(s);
		}
		final List<Listing> shown = new ArrayList<>();
		for (Listing l : s.listings)
		{
			if (s.regionFilter.isEmpty() || s.regionFilter.equals(l.region))
			{
				shown.add(l);
			}
		}
		if (s.regionFilter.isEmpty() && !mine.isEmpty())
		{
			// The player's own region first; otherwise newest first, as the server sends them.
			shown.sort(java.util.Comparator.comparing(l -> !mine.equals(l.region)));
		}
		if (s.learning)
		{
			// Learning: parties that teach or welcome learners first (the sort keeps the region order).
			shown.sort(java.util.Comparator.comparing(l -> !com.forgebingo.raidfinder.core.Alerts.forLearners(l)));
		}
		int n = 0;
		for (Listing l : shown)
		{
			listRows.add(new PartyRow(l, s, n++));
		}
		if (shown.isEmpty() && !s.listings.isEmpty())
		{
			listRows.add(Box.createVerticalStrut(6));
			listRows.add(new Rs.Text("No parties in this region.", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		}
		if (s.listings.isEmpty())
		{
			listRows.add(Box.createVerticalStrut(6));
			listRows.add(new Rs.Text(s.catalog == null ? "Loading..." : "No parties are looking", Rs.small(), Rs.GREY, SwingConstants.CENTER));
			if (s.catalog != null)
			{
				listRows.add(new Rs.Text("for players right now.", Rs.small(), Rs.GREY, SwingConstants.CENTER));
			}
		}
		listRows.revalidate();
		listRows.repaint();
	}

	/** Draws a row of tabs: each entry is {name, label}. */
	private void tabs(JPanel strip, String current, java.util.function.Consumer<String> onPick, String[]... entries)
	{
		strip.removeAll();
		strip.setLayout(new GridLayout(1, entries.length, 2, 0));
		strip.setBorder(new EmptyBorder(0, 0, 3, 0));
		for (String[] entry : entries)
		{
			final Rs.Button b = new Rs.Button(entry[1]).font(Rs.small());
			b.setName("tab:" + entry[0]);
			b.setActive(entry[0].equals(current));
			b.addActionListener(e -> onPick.accept(entry[0]));
			strip.add(b);
		}
		strip.revalidate();
		strip.repaint();
	}

	private void pageTabs(Listing l, String membersLabel)
	{
		final boolean toa = "TOA".equals(l.raid);
		if ("invocations".equals(pageTab) && !toa)
		{
			pageTab = "details";
		}
		final java.util.function.Consumer<String> pick = name ->
		{
			pageTab = name;
			render();
		};
		if (toa)
		{
			tabs(pageTabs, pageTab, pick, new String[]{"details", "Details"}, new String[]{"members", membersLabel},
				new String[]{"invocations", "Invocations"});
		}
		else
		{
			tabs(pageTabs, pageTab, pick, new String[]{"details", "Details"}, new String[]{"members", membersLabel});
		}
	}

	/** Someone else's party. */
	private void renderView(BoardState s, Listing l)
	{
		pageTitle.set("Party of " + l.leader + " (" + l.members + ")");
		pageMessage.set(s.message, Rs.RED);
		pageMessage.setVisible(!s.message.isEmpty());
		pageTabs(l, "Members " + l.members);
		pageBody.removeAll();

		final Application mine = s.myApplications.get(l.id);
		final String status = mine == null ? null : mine.status;
		final boolean in = s.joined.contains(l.id);
		final boolean accepted = "accepted".equals(status) || "joined".equals(status);

		if ("pending".equals(status))
		{
			pageBody.add(status("You have applied. Waiting for the leader.", Rs.YELLOW));
		}
		else if (accepted && !in)
		{
			pageBody.add(status("You have been accepted!", Rs.GREEN));
			pageBody.add(status("Press Join party below.", Rs.WHITE));
		}
		else if (accepted)
		{
			pageBody.add(status("You are in this party.", Rs.GREEN));
			if (l.world > 0)
			{
				pageBody.add(status("Hop to World " + worldText(l.world, l.region), Rs.WHITE));
				pageBody.add(status("and meet " + l.leader + " in the game.", Rs.WHITE));
			}
		}
		else if ("kicked".equals(status))
		{
			pageBody.add(status("The leader removed you from this party.", Rs.RED));
		}
		else if ("declined".equals(status))
		{
			pageBody.add(status("The leader declined your application.", Rs.RED));
		}

		switch (pageTab)
		{
			case "members":
				addMemberNames(pageBody, l);
				break;
			case "invocations":
				addInvocations(pageBody, s, l);
				break;
			default:
				addPartyFields(pageBody, s, l);
				addInfo(pageBody, s, l.tags);
				addRequirements(pageBody, s, l.tags, s.myGear, s.myKc(l.raid), "Requirements - do you meet them?");
				addRoles(pageBody, s, l, status == null);
				addGear(pageBody, "Leader's gear", "g:" + l.id, l.gear);
				if (open.contains("g:" + l.id))
				{
					controller.loadGear(l);
				}
				pageBody.add(Box.createVerticalStrut(6));
				pageBody.add(new Rs.Field("Hide " + l.leader + "'s parties", null).colors(Rs.GREY, Rs.GREY).onClick(() ->
				{
					controller.hide(l.leader);
					go("list");
				}).named("hide-leader"));
				break;
		}

		pageButtons.removeAll();
		if (status == null)
		{
			final String role = chosenRole(s, l);
			final boolean needsRole = !l.roles.isEmpty();
			final Rs.Button apply = new Rs.Button("Apply");
			apply.setEnabled(s.loggedIn && l.members < l.size && (!needsRole || role != null));
			apply.setToolTipText(!s.loggedIn ? "Log in to the game first" : l.members >= l.size ? "This party is full"
				: needsRole && role == null ? "Every role is taken"
				: "Shows the leader your worn items, inventory and requirement items in your bank"
				+ (s.learning ? ", and that you are learning" : ""));
			apply.addActionListener(e -> controller.apply(l, role));
			pageButtons.add(apply);
		}
		else if ("pending".equals(status))
		{
			final Rs.Button withdraw = new Rs.Button("Withdraw").color(Rs.RED);
			withdraw.addActionListener(e -> controller.withdraw(l));
			pageButtons.add(withdraw);
		}
		else if (accepted && !in)
		{
			final Rs.Button join = new Rs.Button("Join party").color(Rs.GREEN);
			join.addActionListener(e -> controller.joinParty(l));
			pageButtons.add(join);
		}
		else if (accepted)
		{
			final Rs.Button leave = new Rs.Button("Leave").color(Rs.RED);
			leave.addActionListener(e -> controller.leaveParty());
			pageButtons.add(leave);
		}
		else
		{
			pageButtons.add(new JLabel());
		}
		final Rs.Button back = new Rs.Button("Back");
		back.addActionListener(e -> go("list"));
		pageButtons.add(back);
		refreshPage();
	}

	/** The player's own party: its details, and who is in it or wants to be. */
	private void renderMine(BoardState s)
	{
		final Listing l = s.myListing;
		int waiting = 0;
		for (Application a : s.applicants)
		{
			if ("pending".equals(a.status))
			{
				waiting++;
			}
		}
		pageTitle.set("Party of " + l.leader + " (" + l.members + ")");
		pageMessage.set(s.message, Rs.RED);
		pageMessage.setVisible(!s.message.isEmpty());
		pageTabs(l, "Members " + l.members + (waiting > 0 ? " +" + waiting : ""));
		pageBody.removeAll();
		if (l.full)
		{
			pageBody.add(status("Full - off the board until a place opens.", Rs.GREY));
		}

		switch (pageTab)
		{
			case "members":
				pageBody.add(heading("In the party"));
				pageBody.add(new Rs.Field(l.leader, "leader").icon(Icons.crown()).colors(Rs.YELLOW, Rs.WHITE));
				for (Application a : s.applicants)
				{
					if ("joined".equals(a.status) || "accepted".equals(a.status))
					{
						addApplicant(pageBody, s, l, a);
					}
				}
				pageBody.add(heading(waiting == 0 ? "No one is waiting to join" : "Wants to join"));
				for (Application a : s.applicants)
				{
					if ("pending".equals(a.status))
					{
						addApplicant(pageBody, s, l, a);
					}
				}
				break;
			case "invocations":
				addInvocations(pageBody, s, l);
				break;
			default:
				addPartyFields(pageBody, s, l);
				addInfo(pageBody, s, l.tags);
				addRequirements(pageBody, s, l.tags, null, -1, "Requirements");
				addRoles(pageBody, s, l, false);
				break;
		}

		pageButtons.removeAll();
		final Rs.Button disband = new Rs.Button("Disband").color(Rs.RED);
		disband.addActionListener(e -> controller.closeListing());
		final Rs.Button back = new Rs.Button("Back");
		back.addActionListener(e -> go("list"));
		pageButtons.add(disband);
		pageButtons.add(back);
		refreshPage();
	}

	private void addApplicant(JPanel body, BoardState s, Listing l, Application a)
	{
		body.add(new ApplicantRow(s, l, a));
		if (open.contains("a:" + a.id))
		{
			addRequirements(body, s, l.tags, a.gear, kcOf(s, a), null);
			body.add(indent(Widgets.gear(a.gear, icons)));
			body.add(new Rs.Field("Hide " + a.name, null).colors(Rs.GREY, Rs.GREY).onClick(() -> controller.hide(a.name))
				.named("hide:" + a.name));
		}
	}

	/** The kill count the leader looked up, -1 while it is unknown. */
	private static int kcOf(BoardState s, Application a)
	{
		final Integer kc = s.applicantKc.get(a.id);
		return kc == null ? -1 : kc;
	}

	/** Tags that say how the party runs, such as FFA or Learners welcome, on one line. */
	private void addInfo(JPanel body, BoardState s, List<String> tags)
	{
		final List<String> labels = new ArrayList<>();
		for (String id : tags)
		{
			final Tag t = s.tag(id);
			if (t != null && "info".equals(t.kind))
			{
				labels.add(t.label);
			}
		}
		if (!labels.isEmpty())
		{
			body.add(new Rs.Field("Runs", String.join(", ", labels)));
		}
	}

	/** The roles a party asked for and who has each. When picking, the player's choice is marked. */
	private void addRoles(JPanel body, BoardState s, Listing l, boolean picking)
	{
		if (l.roles.isEmpty())
		{
			return;
		}
		body.add(heading(picking ? "Roles - click the one you want" : "Roles"));
		final String chosen = picking ? chosenRole(s, l) : null;
		for (String role : l.roles)
		{
			final String holder = l.roleHolders.get(role);
			final String label = s.roleLabel(l.raid, role);
			if (picking && holder == null)
			{
				body.add(new Rs.Field(label, role.equals(chosen) ? "your pick" : "open", true, role.equals(chosen) ? Boolean.TRUE : null)
					.onClick(() ->
					{
						s.applyRole.put(l.id, role);
						render();
					}).named("role:" + role));
			}
			else
			{
				body.add(new Rs.Field(label, holder == null ? "open" : holder).colors(Rs.ORANGE, holder == null ? Rs.GREEN : Rs.WHITE)
					.icon(Icons.role(role)));
			}
		}
	}

	/** The role the player will apply with: their pick if still open, else the first open one. */
	private static String chosenRole(BoardState s, Listing l)
	{
		final String picked = s.applyRole.get(l.id);
		if (picked != null && l.roles.contains(picked) && !l.roleHolders.containsKey(picked))
		{
			return picked;
		}
		for (String r : l.roles)
		{
			if (!l.roleHolders.containsKey(r))
			{
				return r;
			}
		}
		return null;
	}

	/** Who is in a party, as anyone browsing sees it. */
	private void addMemberNames(JPanel body, Listing l)
	{
		body.add(heading("In the party"));
		for (int i = 0; i < l.memberNames.size(); i++)
		{
			final String who = l.memberNames.get(i);
			String role = null;
			for (java.util.Map.Entry<String, String> e : l.roleHolders.entrySet())
			{
				if (who.equalsIgnoreCase(e.getValue()))
				{
					role = e.getKey();
				}
			}
			final Rs.Field f = new Rs.Field(who, i == 0 ? "leader" : role == null ? "" : controller.state().roleLabel(l.raid, role));
			body.add(i == 0 ? f.icon(Icons.crown()).colors(Rs.YELLOW, Rs.WHITE) : f.icon(Icons.role(role)));
		}
		final int free = l.size - l.members;
		body.add(Box.createVerticalStrut(4));
		body.add(new Rs.Text(free > 0 ? free + (free == 1 ? " place left" : " places left") : "This party is full",
			Rs.small(), Rs.GREY, SwingConstants.CENTER));
	}

	private void refreshPage()
	{
		pageBody.revalidate();
		pageBody.repaint();
		pageButtons.revalidate();
		pageButtons.repaint();
	}

	private void addPartyFields(JPanel body, BoardState s, Listing l)
	{
		if (!l.mine && l != s.myListing)
		{
			final Rs.Field leader = new Rs.Field("Leader", l.leader + " - " + runs(l.leaderRuns) + " done");
			leader.setToolTipText("Raids " + l.leader + " finished through the board");
			body.add(leader);
		}
		body.add(new Rs.Field("Raid", raidLong(l.raid)));
		body.add(new Rs.Field("Mode", l.mode));
		if ("TOA".equals(l.raid))
		{
			body.add(new Rs.Field("Raid Level", l.raidLevel + " (" + l.invocations.size() + ")"));
			body.add(new RaidWidgets.LevelBar(l.raidLevel));
		}
		body.add(new Rs.Field("Party size", l.members + " / " + l.size));
		if (l.world > 0)
		{
			body.add(new Rs.Field("World", worldText(l.world, l.region)));
		}
		if ("COX".equals(l.raid) && "Normal".equals(l.mode))
		{
			if (l.layout.isEmpty())
			{
				body.add(new Rs.Field("Layout", "not given"));
			}
			else
			{
				body.add(heading("Layout"));
				body.add(RaidWidgets.layoutChain(l.layout, s.catalog, null));
			}
		}
	}

	/** Tombs of Amascut: every invocation, lit when the leader has it on. */
	private void addInvocations(JPanel body, BoardState s, Listing l)
	{
		if (s.catalog == null)
		{
			return;
		}
		body.add(new Rs.Field("Raid Level", l.raidLevel + " (" + l.invocations.size() + ")"));
		body.add(new RaidWidgets.LevelBar(l.raidLevel));
		body.add(RaidWidgets.invocationGrid(s.catalog, l.invocations, null));
	}

	/** One ticked or crossed row per requirement, checked against the given items. */
	private void addRequirements(JPanel body, BoardState s, List<String> tags, Gear gear, int kc, String title)
	{
		final List<String> checked = new ArrayList<>();
		for (String id : tags)
		{
			final Tag t = s.tag(id);
			if (t == null || !"info".equals(t.kind))
			{
				checked.add(id);
			}
		}
		if (checked.isEmpty())
		{
			return;
		}
		if (title != null)
		{
			body.add(heading(title));
		}
		for (String id : checked)
		{
			final Tag tag = s.tag(id);
			final TagChecker.Result r = gear == null ? TagChecker.Result.UNCHECKED : TagChecker.check(tag, gear, kc);
			final Boolean mark = TagChecker.isMet(r) ? Boolean.TRUE : r == TagChecker.Result.MISSING ? Boolean.FALSE : null;
			final Rs.Field field = new Rs.Field(tag == null ? id : tag.label, r == TagChecker.Result.BANKED ? "in bank" : null, true, mark);
			final String why = r == TagChecker.Result.MET ? "Worn or carried"
				: r == TagChecker.Result.BANKED ? "In the bank the last time it was opened"
				: r == TagChecker.Result.MISSING ? "Not worn, carried or in the bank"
				: tag != null && "kc".equals(tag.kind) ? "Kill count not known yet" : "The leader decides this one";
			field.setToolTipText(tag != null && tag.note != null ? why + ". " + tag.note : why);
			body.add(field);
		}
	}

	private void addGear(JPanel body, String title, String key, Gear gear)
	{
		final boolean isOpen = open.contains(key);
		body.add(Box.createVerticalStrut(3));
		final Rs.Field toggle = new Rs.Field(isOpen ? "Hide " + title.toLowerCase() : "Show " + title.toLowerCase(), null);
		toggle.setName("gear");
		body.add(toggle.onClick(() ->
		{
			if (!open.remove(key))
			{
				open.add(key);
			}
			render();
		}));
		if (isOpen)
		{
			body.add(indent(Widgets.gear(gear, icons)));
		}
	}

	private static JComponent heading(String text)
	{
		final Rs.Text t = new Rs.Text(text, Rs.small(), Rs.ORANGE, SwingConstants.CENTER);
		t.setBorder(new EmptyBorder(4, 0, 2, 0));
		final JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(5, 0, 2, 0));
		p.add(t);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
		return p;
	}

	private static JComponent status(String text, Color color)
	{
		final Rs.Text t = new Rs.Text(text, Rs.small(), color, SwingConstants.CENTER);
		final JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(1, 0, 4, 0));
		p.add(t);
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
		return p;
	}

	private static JComponent indent(JComponent c)
	{
		final JPanel p = new JPanel(new BorderLayout());
		p.setOpaque(false);
		p.setBorder(new EmptyBorder(0, 3, 4, 3));
		p.add(c, BorderLayout.WEST);
		p.setAlignmentX(Component.CENTER_ALIGNMENT);
		return p;
	}

	// ------------------------------------------------------------------ make party

	private List<String> modes()
	{
		final BoardState s = controller.state();
		final List<String> modes = s.catalog == null ? null : s.catalog.raids.get(RAID_IDS[formRaid]);
		return modes == null ? new ArrayList<>() : modes;
	}

	private static final int COX = 1;
	private static final int TOB = 2;
	private static final int TOA = 3;

	private int maxSize()
	{
		return formRaid == TOB ? 5 : formRaid == COX ? 100 : 8;
	}

	/** Only a normal Chambers raid has a layout worth telling people about. */
	private boolean layoutApplies()
	{
		final List<String> modes = modes();
		return formRaid == COX && !modes.isEmpty() && "Normal".equals(modes.get(Math.min(formMode, modes.size() - 1)));
	}

	private int formRaidLevel()
	{
		int level = 0;
		for (Invocation i : controller.state().catalog.invocations)
		{
			if (formInvocations.contains(i.id))
			{
				level += i.level;
			}
		}
		return level;
	}

	/** Switches an invocation on or off, keeping to the game's rules about which can be on together. */
	private void toggleInvocation(Invocation inv)
	{
		final Catalog c = controller.state().catalog;
		if (formInvocations.remove(inv.id))
		{
			// Anything that needed this one goes off with it.
			boolean changed = true;
			while (changed)
			{
				changed = false;
				for (java.util.Map.Entry<String, String> e : c.requires.entrySet())
				{
					if (formInvocations.contains(e.getKey()) && !formInvocations.contains(e.getValue()))
					{
						formInvocations.remove(e.getKey());
						changed = true;
					}
				}
			}
			return;
		}
		if (c.exclusiveGroups.contains(inv.group))
		{
			for (Invocation other : c.invocations)
			{
				if (other.group.equals(inv.group))
				{
					formInvocations.remove(other.id);
				}
			}
		}
		String id = inv.id;
		while (id != null)
		{
			formInvocations.add(id);
			id = c.requires.get(id);
		}
	}

	private void openForm()
	{
		if (controller.state().catalog == null)
		{
			return;
		}
		formMode = Math.max(0, modes().indexOf("Normal"));
		formTab = "party";
		applyLast();
		if (formWorld == 0 || !controller.state().catalog.worlds.containsKey(String.valueOf(formWorld)))
		{
			formWorld = nearestWorld(controller.state().myWorld, 0);
		}
		screen = "form";
		renderForm();
		cards.show(this, "form");
	}

	/** What Make party would post right now. */
	private Post currentPost()
	{
		final List<String> modes = modes();
		final Post post = new Post();
		post.raid = RAID_IDS[formRaid];
		post.mode = modes.isEmpty() ? "" : modes.get(Math.min(formMode, modes.size() - 1));
		if (formRaid == TOA)
		{
			// Tombs: the mode follows from the raid level, as the form shows it.
			final int level = formRaidLevel();
			post.mode = level >= 300 ? "Expert" : level >= 150 ? "Normal" : "Entry";
		}
		post.size = formSize;
		post.world = formWorld;
		post.tags = new ArrayList<>(fittingTags());
		post.layout = layoutApplies() ? new ArrayList<>(formLayout) : new ArrayList<>();
		post.invocations = formRaid == TOA ? new ArrayList<>(formInvocations) : new ArrayList<>();
		post.roles = new ArrayList<>(fittingRoles());
		return post;
	}

	/** Fills Make party from saved settings. A Chambers layout is never part of them. */
	private void applyPost(Post p)
	{
		for (int i = 1; i < RAID_IDS.length; i++)
		{
			if (RAID_IDS[i].equals(p.raid))
			{
				formRaid = i;
			}
		}
		final int mode = modes().indexOf(p.mode);
		formMode = mode >= 0 ? mode : Math.max(0, modes().indexOf("Normal"));
		if (p.size >= 2)
		{
			formSize = p.size;
		}
		if (p.world > 0 && controller.state().catalog.worlds.containsKey(String.valueOf(p.world)))
		{
			formWorld = p.world;
		}
		formTags.clear();
		formTags.addAll(p.tags);
		formRoles.clear();
		formRoles.addAll(p.roles);
		formInvocations.clear();
		formInvocations.addAll(p.invocations);
	}

	/** The settings last posted for the chosen raid, if there are any. */
	private void applyLast()
	{
		final Post last = controller.lastFor(RAID_IDS[formRaid]);
		if (last != null)
		{
			applyPost(last);
		}
	}

	private String summary(Post p)
	{
		if ("TOA".equals(p.raid))
		{
			int level = 0;
			for (Invocation i : controller.state().catalog.invocations)
			{
				if (p.invocations.contains(i.id))
				{
					level += i.level;
				}
			}
			return "ToA " + level;
		}
		return raidShort(p.raid) + modeShort(p.mode) + ", " + p.size;
	}

	/** Saved presets: click one to load it, the cross to delete it, or save the current settings. */
	private void renderPresets()
	{
		final List<Preset> all = controller.presets();
		// The chosen raid's presets first.
		all.sort(java.util.Comparator.comparing(x -> !RAID_IDS[formRaid].equals(x.post.raid)));
		formBody.add(heading(all.isEmpty() ? "No presets yet" : "Presets - click one to load it"));
		for (Preset preset : all)
		{
			final JPanel row = new JPanel(new BorderLayout(2, 0));
			row.setOpaque(false);
			row.add(new Rs.Field(preset.name, summary(preset.post)).onClick(() ->
			{
				applyPost(preset.post);
				formTab = "party";
				renderForm();
			}).named("preset:" + preset.name), BorderLayout.CENTER);
			final Rs.Button delete = new Rs.Button("").color(Rs.RED).mark(false);
			delete.setToolTipText("Delete " + preset.name);
			delete.addActionListener(e ->
			{
				controller.deletePreset(preset.name);
				renderForm();
			});
			row.add(delete, BorderLayout.EAST);
			row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
			formBody.add(row);
		}
		formBody.add(Box.createVerticalStrut(6));
		final Rs.Button save = new Rs.Button("Save these settings");
		save.setToolTipText("Saves the raid, mode, size, world, requirements, roles and invocations (not a Chambers layout)");
		save.addActionListener(e ->
		{
			final Post post = currentPost();
			final String typed = javax.swing.JOptionPane.showInputDialog(this, "Name this preset:", summary(post));
			if (typed == null)
			{
				return;
			}
			final String name = typed.trim();
			if (name.isEmpty() || name.length() > 30)
			{
				javax.swing.JOptionPane.showMessageDialog(this, "Use a name of 1 to 30 characters.", "Presets",
					javax.swing.JOptionPane.WARNING_MESSAGE);
				return;
			}
			if (!controller.savePreset(name, post))
			{
				javax.swing.JOptionPane.showMessageDialog(this, "You can keep up to " + BoardController.MAX_PRESETS + " presets. Delete one first.",
					"Presets", javax.swing.JOptionPane.WARNING_MESSAGE);
				return;
			}
			renderForm();
		});
		formBody.add(save);
		formBody.add(Box.createVerticalStrut(6));
		formBody.add(new Rs.Text("Your last settings for each raid", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		formBody.add(new Rs.Text("are filled in for you anyway.", Rs.small(), Rs.GREY, SwingConstants.CENTER));
	}

	private void addTagToggle(Tag t)
	{
		final boolean on = formTags.contains(t.id);
		final Rs.Field field = new Rs.Field(t.label, null, true, on ? Boolean.TRUE : null).onClick(() ->
		{
			if (!formTags.remove(t.id))
			{
				formTags.add(t.id);
			}
			renderForm();
		}).named("tag:" + t.id);
		field.setToolTipText(t.note);
		formBody.add(field);
	}

	/** The ticked tags that apply to the chosen raid; others stay ticked in case the raid is switched back. */
	private List<String> fittingTags()
	{
		final List<String> out = new ArrayList<>();
		for (String id : formTags)
		{
			if (TagChecker.fits(controller.state().tag(id), RAID_IDS[formRaid]))
			{
				out.add(id);
			}
		}
		return out;
	}

	private List<String> fittingRoles()
	{
		final List<String> out = new ArrayList<>();
		final List<Role> roles = controller.state().catalog == null ? null : controller.state().catalog.roles.get(RAID_IDS[formRaid]);
		if (roles != null)
		{
			for (Role r : roles)
			{
				if (formRoles.contains(r.id))
				{
					out.add(r.id);
				}
			}
		}
		return out;
	}

	/** "Your listing was taken down when RuneLite closed" with a way to put it back up. */
	private void addSavedBanner(BoardState s)
	{
		final Post p = s.savedListing;
		final JPanel box = column();
		box.setBorder(new EmptyBorder(4, 3, 6, 3));
		box.add(new Rs.Text("Your " + raidShort(p.raid) + " listing was taken", Rs.small(), Rs.YELLOW, SwingConstants.CENTER));
		box.add(new Rs.Text("down when RuneLite closed.", Rs.small(), Rs.YELLOW, SwingConstants.CENTER));
		box.add(Box.createVerticalStrut(3));
		final JPanel buttons = new JPanel(new GridLayout(1, 2, 3, 0));
		buttons.setOpaque(false);
		final Rs.Button again = new Rs.Button("Put it back up").font(Rs.small()).color(Rs.GREEN);
		again.setEnabled(s.loggedIn);
		again.setToolTipText(s.loggedIn ? "Posts it again with the same details, in a new party" : "Log in to the game first");
		again.addActionListener(e ->
		{
			openMineWhenPosted = true;
			controller.repostSaved();
		});
		final Rs.Button forget = new Rs.Button("Forget it").font(Rs.small());
		forget.addActionListener(e -> controller.forgetSaved());
		buttons.add(again);
		buttons.add(forget);
		buttons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		box.add(buttons);
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		listRows.add(box);
	}

	private static String runs(int n)
	{
		return n == 1 ? "1 raid" : n + " raids";
	}

	/** After an update: what changed, until the player closes it. */
	private void addWhatsNew()
	{
		final JPanel box = column();
		box.setBorder(new EmptyBorder(4, 3, 6, 3));
		box.add(new Rs.Text("What's new", Rs.small(), Rs.ORANGE, SwingConstants.CENTER));
		for (String line : controller.whatsNew())
		{
			box.add(new Rs.Text(line, Rs.small(), Rs.WHITE, SwingConstants.CENTER));
		}
		box.add(Box.createVerticalStrut(3));
		final Rs.Button ok = new Rs.Button("Got it").font(Rs.small());
		ok.setName("whats-new-ok");
		ok.addActionListener(e -> controller.whatsNewSeen());
		ok.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		box.add(ok);
		box.setMaximumSize(new Dimension(Integer.MAX_VALUE, box.getPreferredSize().height));
		listRows.add(box);
	}

	/** Alerts: the saved ones, and a row of choices to add another. */
	private void renderAlerts(BoardState s)
	{
		pageTitle.set("Party alerts");
		pageMessage.set(s.message, Rs.RED);
		pageMessage.setVisible(!s.message.isEmpty());
		pageTabs.removeAll();
		pageTabs.revalidate();
		pageBody.removeAll();
		pageBody.add(status("Get a notification when a new", Rs.WHITE));
		pageBody.add(status("party like this is posted.", Rs.WHITE));

		pageBody.add(heading("New alert"));
		final com.forgebingo.raidfinder.core.Models.Alert d = alertDraft;
		pageBody.add(new Rs.Field("Raid", d.raid.isEmpty() ? "Any" : raidLong(d.raid)).onClick(() ->
		{
			d.raid = cycle(d.raid, java.util.Arrays.asList(RAID_IDS).subList(1, RAID_IDS.length));
			d.mode = "";
			d.role = "";
			render();
		}).named("alert-raid"));
		if (!d.raid.isEmpty() && !"TOA".equals(d.raid) && s.catalog != null && s.catalog.raids.get(d.raid) != null
			&& s.catalog.raids.get(d.raid).size() > 1)
		{
			pageBody.add(new Rs.Field("Mode", d.mode.isEmpty() ? "Any" : d.mode).onClick(() ->
			{
				d.mode = cycle(d.mode, s.catalog.raids.get(d.raid));
				render();
			}).named("alert-mode"));
		}
		pageBody.add(new Rs.Field("Region", d.region.isEmpty() ? "Any" : d.region).onClick(() ->
		{
			d.region = cycle(d.region, java.util.Arrays.asList(REGIONS));
			render();
		}).named("alert-region"));
		final List<Role> roles = d.raid.isEmpty() || s.catalog == null ? null : s.catalog.roles.get(d.raid);
		if (roles != null && !roles.isEmpty())
		{
			final List<String> ids = new ArrayList<>();
			for (Role r : roles)
			{
				ids.add(r.id);
			}
			pageBody.add(new Rs.Field("Needs role", d.role.isEmpty() ? "Any" : s.roleLabel(d.raid, d.role)).onClick(() ->
			{
				d.role = cycle(d.role, ids);
				render();
			}).named("alert-role"));
		}

		pageBody.add(heading(s.alerts.isEmpty() ? "No alerts yet" : "Your alerts - click one to remove it"));
		for (com.forgebingo.raidfinder.core.Models.Alert a : new ArrayList<>(s.alerts))
		{
			final Rs.Field row = new Rs.Field(describe(s, a), null).colors(Rs.YELLOW, Rs.WHITE).onClick(() -> controller.removeAlert(a));
			row.setToolTipText("Remove this alert");
			pageBody.add(row);
		}
		if (!s.alerts.isEmpty())
		{
			pageBody.add(status("Checked about once a minute.", Rs.GREY));
		}

		pageButtons.removeAll();
		final Rs.Button add = new Rs.Button("Add alert").color(Rs.GREEN);
		add.setName("alert-add");
		add.setEnabled(s.alerts.size() < com.forgebingo.raidfinder.core.Alerts.MAX);
		add.setToolTipText(add.isEnabled() ? null : "You can keep up to " + com.forgebingo.raidfinder.core.Alerts.MAX + " alerts");
		add.addActionListener(e ->
		{
			controller.addAlert(alertDraft);
			alertDraft = new com.forgebingo.raidfinder.core.Models.Alert();
		});
		final Rs.Button back = new Rs.Button("Back");
		back.addActionListener(e -> go("list"));
		pageButtons.add(add);
		pageButtons.add(back);
		refreshPage();
	}

	/** The next choice after current, with "" (any) before the first. */
	private static String cycle(String current, List<String> options)
	{
		final int i = options.indexOf(current);
		return i + 1 < options.size() ? options.get(i + 1) : "";
	}

	private String describe(BoardState s, com.forgebingo.raidfinder.core.Models.Alert a)
	{
		final List<String> parts = new ArrayList<>();
		parts.add(a.raid.isEmpty() ? "Any raid" : raidShort(a.raid));
		if (!a.mode.isEmpty())
		{
			parts.add(a.mode);
		}
		if (!a.region.isEmpty())
		{
			parts.add(a.region);
		}
		if (!a.role.isEmpty())
		{
			parts.add("needs " + s.roleLabel(a.raid, a.role));
		}
		return String.join(", ", parts);
	}

	private static String nextRegion(String current)
	{
		if (current.isEmpty())
		{
			return REGIONS[0];
		}
		for (int i = 0; i < REGIONS.length; i++)
		{
			if (REGIONS[i].equals(current))
			{
				return i + 1 < REGIONS.length ? REGIONS[i + 1] : "";
			}
		}
		return "";
	}

	private void renderForm()
	{
		final BoardState s = controller.state();
		final List<String> modes = modes();
		formSize = Math.max(2, Math.min(formSize, maxSize()));
		if ("invocations".equals(formTab) && formRaid != TOA)
		{
			formTab = "party";
		}
		final java.util.function.Consumer<String> pick = name ->
		{
			formTab = name;
			renderForm();
		};
		if ("presets".equals(formTab))
		{
			tabs(formTabs, "", name -> pick.accept(name), new String[]{"party", "Back to the party"});
			formBody.removeAll();
			renderPresets();
			formBody.revalidate();
			formBody.repaint();
			return;
		}
		final int picked = fittingTags().size() + fittingRoles().size();
		final String needs = "Needs" + (picked == 0 ? "" : " " + picked);
		if (formRaid == TOA)
		{
			tabs(formTabs, formTab, pick, new String[]{"party", "Party"}, new String[]{"needs", needs},
				new String[]{"invocations", "Invocations"});
		}
		else
		{
			tabs(formTabs, formTab, pick, new String[]{"party", "Party"}, new String[]{"needs", needs});
		}
		formBody.removeAll();
		if ("party".equals(formTab))
		{
		formBody.add(new Rs.Field("Raid", RAID_LONG[formRaid]).onClick(() ->
		{
			formRaid = formRaid % (RAID_IDS.length - 1) + 1;
			formMode = Math.max(0, modes().indexOf("Normal"));
			applyLast();
			renderForm();
		}).named("raid"));
		if (formRaid == TOA)
		{
			// As in the game, the mode follows from the invocations.
			final int level = formRaidLevel();
			formBody.add(new Rs.Field("Mode", level >= 300 ? "Expert" : level >= 150 ? "Normal" : "Entry"));
			formBody.add(new Rs.Field("Raid Level", level + " (" + formInvocations.size() + ")"));
			formBody.add(new RaidWidgets.LevelBar(level));
		}
		else if (modes.size() <= 1)
		{
			formBody.add(new Rs.Field("Mode", modes.isEmpty() ? "-" : modes.get(0)));
		}
		else
		{
			formBody.add(new Rs.Field("Mode", modes.get(Math.min(formMode, modes.size() - 1))).onClick(() ->
			{
				formMode = (formMode + 1) % modes.size();
				renderForm();
			}).named("mode"));
		}

		final JPanel size = new JPanel(new BorderLayout(2, 0));
		size.setOpaque(false);
		final Rs.Button less = new Rs.Button("-");
		final Rs.Button more = new Rs.Button("+");
		less.addActionListener(e ->
		{
			formSize--;
			renderForm();
		});
		more.addActionListener(e ->
		{
			formSize++;
			renderForm();
		});
		less.setEnabled(formSize > 2);
		more.setEnabled(formSize < maxSize());
		size.add(less, BorderLayout.WEST);
		size.add(new Rs.Field("Party size", String.valueOf(formSize)), BorderLayout.CENTER);
		size.add(more, BorderLayout.EAST);
		size.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		formBody.add(size);

		final JPanel world = new JPanel(new BorderLayout(2, 0));
		world.setOpaque(false);
		final Rs.Button prevWorld = new Rs.Button("-");
		final Rs.Button nextWorld = new Rs.Button("+");
		prevWorld.setToolTipText("Previous world");
		nextWorld.setToolTipText("Next world");
		prevWorld.addActionListener(e ->
		{
			formWorld = nearestWorld(formWorld, -1);
			renderForm();
		});
		nextWorld.addActionListener(e ->
		{
			formWorld = nearestWorld(formWorld, 1);
			renderForm();
		});
		final Rs.Field worldField = new Rs.Field("World", worldText(formWorld, s.catalog.worlds.get(String.valueOf(formWorld)))).onClick(() ->
		{
			final String typed = javax.swing.JOptionPane.showInputDialog(this, "Which world will the party meet on?", formWorld);
			if (typed == null)
			{
				return;
			}
			final String digits = typed.replaceAll("[^0-9]", "");
			if (!digits.isEmpty() && digits.length() < 5 && s.catalog.worlds.containsKey(String.valueOf(Integer.parseInt(digits))))
			{
				formWorld = Integer.parseInt(digits);
				renderForm();
			}
			else
			{
				javax.swing.JOptionPane.showMessageDialog(this, "That is not a world on the list.", "World", javax.swing.JOptionPane.WARNING_MESSAGE);
			}
		}).named("world");
		worldField.setToolTipText("Click to type a world number");
		world.add(prevWorld, BorderLayout.WEST);
		world.add(worldField, BorderLayout.CENTER);
		world.add(nextWorld, BorderLayout.EAST);
		world.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		formBody.add(world);

		if (layoutApplies())
		{
			formBody.add(heading("Layout - click rooms in order"));
			formBody.add(RaidWidgets.layoutChain(formLayout, s.catalog, index ->
			{
				formLayout.remove(index);
				renderForm();
			}));
			formBody.add(Box.createVerticalStrut(3));
			formBody.add(RaidWidgets.roomPalette(s.catalog, id ->
			{
				if (formLayout.size() < 12)
				{
					formLayout.add(id);
				}
				renderForm();
			}));
			formBody.add(Box.createVerticalStrut(3));
			final JPanel layoutButtons = new JPanel(new GridLayout(1, 2, 3, 0));
			layoutButtons.setOpaque(false);
			final List<String> scouted = controller.scoutedLayout();
			final Rs.Button useScouted = new Rs.Button("Use scouted").font(Rs.small());
			useScouted.setEnabled(!scouted.isEmpty());
			useScouted.setToolTipText(scouted.isEmpty() ? "Scout a raid in the game first (needs RuneLite's Chambers of Xeric plugin)"
				: "Fill in the layout of the raid you are standing in");
			useScouted.addActionListener(e ->
			{
				formLayout.clear();
				formLayout.addAll(scouted);
				renderForm();
			});
			final Rs.Button clear = new Rs.Button("Clear").font(Rs.small());
			clear.addActionListener(e ->
			{
				formLayout.clear();
				renderForm();
			});
			layoutButtons.add(useScouted);
			layoutButtons.add(clear);
			layoutButtons.setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
			formBody.add(layoutButtons);
		}
		else if (formRaid == COX)
		{
			formBody.add(Box.createVerticalStrut(3));
			formBody.add(new Rs.Text("Challenge mode always has the", Rs.small(), Rs.GREY, SwingConstants.CENTER));
			formBody.add(new Rs.Text("same rooms, so no layout is needed.", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		}

		}

		if (formRaid == TOA && "invocations".equals(formTab))
		{
			final int level = formRaidLevel();
			formBody.add(new Rs.Field("Raid Level", level + " (" + formInvocations.size() + ")"));
			formBody.add(new RaidWidgets.LevelBar(level));
			final int inGame = controller.gameRaidLevel();
			if (inGame > 0)
			{
				// The game only tells the plugin the total, so check the grid against it.
				final boolean same = inGame == level;
				formBody.add(new Rs.Field("In game", inGame + (same ? " - matches" : " - does not match"))
					.colors(Rs.ORANGE, same ? Rs.GREEN : Rs.RED));
			}
			formBody.add(RaidWidgets.invocationGrid(s.catalog, formInvocations, inv ->
			{
				toggleInvocation(inv);
				renderForm();
			}));
			formBody.add(Box.createVerticalStrut(3));
			final Rs.Button clearAll = new Rs.Button("Clear All");
			clearAll.addActionListener(e ->
			{
				formInvocations.clear();
				renderForm();
			});
			formBody.add(clearAll);
		}

		if ("needs".equals(formTab))
		{
		final String raidId = RAID_IDS[formRaid];
		formBody.add(heading("How it runs"));
		for (Tag t : s.catalog.tags)
		{
			if ("info".equals(t.kind))
			{
				addTagToggle(t);
			}
		}
		final List<Role> roles = s.catalog.roles.get(raidId);
		if (roles != null && !roles.isEmpty())
		{
			formBody.add(heading("Roles wanted - optional"));
			for (Role r : roles)
			{
				final boolean on = formRoles.contains(r.id);
				formBody.add(new Rs.Field(r.label, null, true, on ? Boolean.TRUE : null).onClick(() ->
				{
					if (!formRoles.remove(r.id))
					{
						formRoles.add(r.id);
					}
					renderForm();
				}).named("formrole:" + r.id));
			}
		}
		formBody.add(heading("Requirements"));
		formBody.add(new Rs.Text("A level is met by that level", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		formBody.add(new Rs.Text("or anything better (Bandos+ takes Torva).", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		String lastGroup = null;
		for (Tag t : s.catalog.tags)
		{
			if ("info".equals(t.kind) || !TagChecker.fits(t, raidId))
			{
				continue;
			}
			if (t.group != null && !t.group.equals(lastGroup))
			{
				lastGroup = t.group;
				final Rs.Text h = new Rs.Text(t.group, Rs.small(), Rs.YELLOW, SwingConstants.LEFT);
				h.setBorder(new EmptyBorder(4, 2, 1, 0));
				formBody.add(h);
			}
			addTagToggle(t);
		}
		formBody.add(Box.createVerticalStrut(4));
		formBody.add(new Rs.Text("Your worn items and inventory", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		formBody.add(new Rs.Text("are shown on the listing.", Rs.small(), Rs.GREY, SwingConstants.CENTER));
		}
		formBody.revalidate();
		formBody.repaint();
	}

	// ------------------------------------------------------------------ pieces

	private static String raidShort(String raid)
	{
		for (int i = 1; i < RAID_IDS.length; i++)
		{
			if (RAID_IDS[i].equals(raid))
			{
				return RAID_SHORT[i];
			}
		}
		return raid == null ? "" : raid;
	}

	private static String raidLong(String raid)
	{
		for (int i = 1; i < RAID_IDS.length; i++)
		{
			if (RAID_IDS[i].equals(raid))
			{
				return RAID_LONG[i];
			}
		}
		return raid == null ? "" : raid;
	}

	private static String worldText(int world, String region)
	{
		return world + (region == null || region.isEmpty() ? "" : " - " + region);
	}

	/** The listed world at or next to the given one: step -1 or 1 moves along the list, 0 snaps to the closest. */
	private int nearestWorld(int from, int step)
	{
		final java.util.TreeSet<Integer> all = new java.util.TreeSet<>();
		for (String w : controller.state().catalog.worlds.keySet())
		{
			all.add(Integer.parseInt(w));
		}
		if (all.isEmpty())
		{
			return from;
		}
		Integer next = step < 0 ? all.lower(from) : step > 0 ? all.higher(from) : all.ceiling(from);
		if (next == null)
		{
			next = step < 0 ? all.last() : all.first();
		}
		return next;
	}

	private static String modeShort(String mode)
	{
		if (mode == null)
		{
			return "";
		}
		switch (mode)
		{
			case "Normal":
				return "";
			case "Challenge Mode":
				return " CM";
			case "Hard Mode":
				return " HM";
			case "Expert":
				return " Exp";
			default:
				return " " + mode;
		}
	}

	private static String age(int seconds)
	{
		final int minutes = seconds / 60;
		return minutes >= 60 ? (minutes / 60) + "h" + (minutes % 60 < 10 ? "0" : "") + (minutes % 60)
			: minutes + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
	}

	private static final int COL_SIZE = 34;
	private static final int COL_RAID = 52;
	private static final int COL_AGE = 32;

	/** Column names above the party list. */
	private static class ListHeader extends JComponent
	{
		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(10, 15);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, 15);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			final int w = getWidth();
			final int h = getHeight();
			g.setColor(Rs.FIELD);
			g.fillRect(0, 0, w, h);
			final int nameW = w - COL_SIZE - COL_RAID - COL_AGE;
			Rs.text(g, "Size", Rs.small(), Rs.ORANGE, 3, 0, COL_SIZE - 3, h, SwingConstants.LEFT);
			Rs.text(g, "Leader", Rs.small(), Rs.ORANGE, COL_SIZE, 0, nameW, h, SwingConstants.CENTER);
			Rs.text(g, "Raid", Rs.small(), Rs.ORANGE, COL_SIZE + nameW, 0, COL_RAID, h, SwingConstants.CENTER);
			Rs.text(g, "Age", Rs.small(), Rs.ORANGE, w - COL_AGE, 0, COL_AGE - 3, h, SwingConstants.RIGHT);
		}
	}

	/** One party in the list. Click to open its page. */
	private class PartyRow extends JComponent
	{
		private final Listing l;
		private final Color color;
		private final boolean band;
		private boolean hover;
		/** Whether the player meets this party's requirements: green, red, or null when nothing is checked. */
		private final Color verdict;

		PartyRow(Listing l, BoardState s, int index)
		{
			this.l = l;
			this.band = index % 2 == 1;
			setName("row:" + l.leader);
			boolean any = false;
			boolean missing = false;
			for (String id : l.tags)
			{
				final TagChecker.Result r = s.myGear == null ? TagChecker.Result.UNCHECKED : TagChecker.check(s.tag(id), s.myGear, s.myKc(l.raid));
				any |= r != TagChecker.Result.UNCHECKED;
				missing |= r == TagChecker.Result.MISSING;
			}
			this.verdict = missing ? Rs.RED : any ? Rs.GREEN : null;
			final Application mine = s.myApplications.get(l.id);
			final String status = mine == null ? null : mine.status;
			final boolean in = "accepted".equals(status) || "joined".equals(status);
			this.color = in ? Rs.GREEN : "pending".equals(status) ? Rs.YELLOW
				: "declined".equals(status) ? Rs.RED : l.members >= l.size ? Rs.GREY : Rs.ORANGE;
			setToolTipText(("joined".equals(status) ? "You are in this party. " : "accepted".equals(status) ? "You have been accepted. " : "pending".equals(status) ? "You have applied. "
				: "declined".equals(status) ? "Declined. " : l.members >= l.size ? "Full. " : "")
				+ (verdict == Rs.GREEN ? "You meet the requirements. " : verdict == Rs.RED ? "You are missing a requirement. " : "")
				+ "Click to view this party.");
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					viewing = l.id;
					pageTab = "details";
					go("view");
				}

				@Override
				public void mouseEntered(MouseEvent e)
				{
					hover = true;
					repaint();
				}

				@Override
				public void mouseExited(MouseEvent e)
				{
					hover = false;
					repaint();
				}
			});
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(10, 31);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, 31);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			final int w = getWidth();
			final int h = 16;
			g.setColor(hover ? Rs.LIST_HOVER : band ? Rs.LIST_BAND : Rs.LIST);
			g.fillRect(0, 0, w, getHeight());
			// Second line: the world and where it is hosted.
			Rs.text(g, "World " + worldText(l.world, l.region), Rs.small(), hover ? Rs.WHITE : Rs.GREY, 3, 14, w - 6, 15, SwingConstants.CENTER);
			final Color c = hover ? Rs.WHITE : color;
			final int nameW = w - COL_SIZE - COL_RAID - COL_AGE;
			if (verdict != null)
			{
				// You meet this party's requirements (green) or not (red).
				g.setColor(java.awt.Color.BLACK);
				g.fillOval(3, 5, 7, 7);
				g.setColor(verdict);
				g.fillOval(2, 4, 7, 7);
			}
			Rs.text(g, l.members + " /" + l.size, Rs.small(), c, 12, 0, COL_SIZE - 10, h, SwingConstants.LEFT);
			Rs.text(g, l.leader, Rs.small(), c, COL_SIZE, 0, nameW, h, SwingConstants.CENTER);
			Rs.text(g, "TOA".equals(l.raid) ? "ToA " + l.raidLevel : raidShort(l.raid) + modeShort(l.mode), Rs.small(), c, COL_SIZE + nameW, 0, COL_RAID, h, SwingConstants.CENTER);
			Rs.text(g, age(l.age), Rs.small(), c, w - COL_AGE, 0, COL_AGE - 3, h, SwingConstants.RIGHT);
		}
	}

	/** One person on the leader's Members tab: waiting, accepted, or in the party. */
	private class ApplicantRow extends JPanel
	{
		ApplicantRow(BoardState s, Listing l, Application a)
		{
			setLayout(new BorderLayout(2, 0));
			setOpaque(false);
			final boolean pending = "pending".equals(a.status);
			final int kcValue = kcOf(s, a);
			final String kc = kcValue >= 0 ? kcValue + " KC" : "KC ?";
			final String role = a.role == null ? "" : s.roleLabel(l.raid, a.role) + ", ";
			final String note = role + (a.learner ? "learner, " : "") + (pending ? kc : "joined".equals(a.status) ? "in party" : "accepted");

			// The verdict at a glance: green when every checkable requirement is met, red when any is not.
			final List<String> missing = new ArrayList<>();
			boolean anyChecked = false;
			for (String id : l.tags)
			{
				final TagChecker.Result r = TagChecker.check(s.tag(id), a.gear, kcValue);
				if (r == TagChecker.Result.MISSING)
				{
					final Tag t = s.tag(id);
					missing.add(t == null ? id : t.label);
				}
				anyChecked |= r != TagChecker.Result.UNCHECKED;
			}
			final Color verdict = !missing.isEmpty() ? Rs.RED : anyChecked ? Rs.GREEN : Rs.ORANGE;

			final Rs.Field name = new Rs.Field(a.name, note).colors(verdict, Rs.WHITE).icon(Icons.role(a.role)).onClick(() ->
			{
				if (!open.remove("a:" + a.id))
				{
					open.add("a:" + a.id);
				}
				render();
			});
			name.setToolTipText((missing.isEmpty() ? (anyChecked ? "Meets every checked requirement. " : "")
				: "Missing: " + String.join(", ", missing) + ". ") + (a.learner ? "Learning this raid. " : "")
				+ "Finished " + runs(a.runs) + " through the board. Click to see their gear");
			name.setName("applicant:" + a.name);
			add(name, BorderLayout.CENTER);

			final JPanel buttons = new JPanel(new GridLayout(1, 0, 2, 0));
			buttons.setOpaque(false);
			if (pending)
			{
				final Rs.Button yes = new Rs.Button("").color(Rs.GREEN).mark(true);
				yes.setToolTipText("Accept " + a.name);
				yes.setName("accept:" + a.name);
				yes.addActionListener(e -> controller.decide(a, true));
				buttons.add(yes);
			}
			final Rs.Button no = new Rs.Button("").color(Rs.RED).mark(false);
			no.setToolTipText(pending ? "Decline " + a.name : "Remove " + a.name + " from the party");
			no.setName("remove:" + a.name);
			no.addActionListener(e ->
			{
				if (pending)
				{
					controller.decide(a, false);
				}
				else
				{
					controller.kick(a);
				}
			});
			buttons.add(no);
			add(buttons, BorderLayout.EAST);
			setMaximumSize(new Dimension(Integer.MAX_VALUE, 22));
		}
	}

	private static JPanel screenFrame()
	{
		final JPanel frame = Rs.frame();
		frame.setLayout(new BorderLayout());
		frame.setBorder(new EmptyBorder(4, 5, 5, 5));
		return frame;
	}

	private static JPanel column()
	{
		final JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setOpaque(false);
		return p;
	}

	private static JComponent anchorTop(JComponent c)
	{
		final JPanel p = Rs.listBox();
		p.setLayout(new BorderLayout());
		p.setBorder(new EmptyBorder(3, 3, 3, 3));
		p.add(c, BorderLayout.NORTH);
		return p;
	}

	private static JScrollPane scroll(JComponent view)
	{
		final JScrollPane scroll = new JScrollPane(view);
		scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scroll.setBorder(BorderFactory.createLineBorder(Rs.FRAME_DARK));
		scroll.getViewport().setBackground(Rs.LIST);
		scroll.getVerticalScrollBar().setUnitIncrement(16);
		return scroll;
	}
}
