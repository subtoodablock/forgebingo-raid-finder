package com.forgebingo.raidfinder.board;

import com.google.gson.JsonObject;
import com.forgebingo.raidfinder.core.BoardApi;
import com.forgebingo.raidfinder.core.Models.Application;
import com.forgebingo.raidfinder.core.Models.ApplicationReply;
import com.forgebingo.raidfinder.core.Models.ApplicationsReply;
import com.forgebingo.raidfinder.core.Models.Catalog;
import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.core.Models.Listing;
import com.forgebingo.raidfinder.core.Models.ListingReply;
import com.forgebingo.raidfinder.core.Models.ListingsReply;
import com.forgebingo.raidfinder.core.Models.Post;
import com.forgebingo.raidfinder.core.TagChecker;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executor;
import java.util.function.Consumer;

/**
 * Runs the board: polls the server, and carries out what the player clicks.
 * All state changes happen on the UI executor (the Swing thread in the client).
 */
public class BoardController
{
	// Gentle on purpose: the board shares its server allowance with the ForgeBingo plugin.
	// The server hides a listing after 2 minutes without a check-in, so 45 s is safe.
	private static final long LIST_EVERY_MS = 20_000;
	private static final long STATUS_EVERY_MS = 15_000;
	private static final long HEARTBEAT_SEEN_MS = 20_000;
	private static final long HEARTBEAT_HIDDEN_MS = 45_000;
	/** With alerts set, the board is checked this often while the list is not on screen. */
	private static final long ALERTS_EVERY_MS = 60_000;

	private final BoardApi api;
	private final GameBridge game;
	private final Executor ui;
	private final BoardState state = new BoardState();

	private Runnable onChange = () -> { };
	private Runnable onJoined = () -> { };
	private boolean visible;
	private boolean catalogAsked;
	/** The character whose kill counts were last asked for, and when. */
	private String kcName;
	private long kcAskedAt;
	/** A listing is being created: its reply has not arrived yet. */
	private boolean posting;
	/** The party passphrase the player's own listing was posted with. */
	private String myPassphrase;
	private long lastList;
	private long lastStatus;
	private long lastHeartbeat;
	private final java.util.Set<String> seenApplicants = new java.util.HashSet<>();
	/** Applicants whose kill count has been asked for. */
	private final java.util.Set<String> kcLookedUp = new java.util.HashSet<>();
	/** Parties already checked against the alerts, so each one alerts once. */
	private final java.util.Set<String> alertSeen = new java.util.HashSet<>();
	/** The first look at the board only learns what is there: no alerts for old parties. */
	private boolean alertsPrimed;
	private long lastAlertList;
	/** The leader was told their party is full; reset when a place opens. */
	private boolean fullTold;
	private int lastPartySize;

	static final String KEY_LAST_LISTING = "lastListing";
	static final String KEY_HIDDEN = "hiddenPlayers";
	static final String KEY_PRESETS = "presets";
	static final String KEY_LAST_BY_RAID = "lastByRaid";
	static final String KEY_LEARNING = "learning";
	private static final Map<String, String> RAID_NAMES = new HashMap<>();

	static
	{
		RAID_NAMES.put("COX", "Chambers of Xeric");
		RAID_NAMES.put("TOB", "Theatre of Blood");
		RAID_NAMES.put("TOA", "Tombs of Amascut");
		RAID_NAMES.put("TFA", "Fractured Archive");
	}

	static final String KEY_ALERTS = "alerts";
	static final String KEY_FILTERS = "filters";
	static final String KEY_JOINED = "joinedParty";
	public static final int MAX_PRESETS = 20;

	public BoardController(BoardApi api, GameBridge game, Executor ui)
	{
		this.api = api;
		this.game = game;
		this.ui = ui;
		reloadHidden();
		state.learning = "true".equals(game.load(KEY_LEARNING));
		state.alerts = loadAlerts();
		// The raid tab and region as the player left them: "raid|region".
		final String[] filters = (game.load(KEY_FILTERS) + "|").split("[|]", -1);
		state.raidFilter = filters[0];
		state.regionFilter = filters[1];
		final String saved = game.load(KEY_LAST_LISTING);
		if (saved != null && !saved.isEmpty())
		{
			try
			{
				state.savedListing = api.gson().fromJson(saved, Post.class);
			}
			catch (RuntimeException e)
			{
				game.save(KEY_LAST_LISTING, "");
			}
		}
	}

	public BoardState state()
	{
		return state;
	}

	/** Called after every state change so the panel can redraw. */
	public void onChange(Runnable r)
	{
		this.onChange = r;
	}

	/** Called after the player joins a party through the board. */
	public void onJoined(Runnable r)
	{
		this.onJoined = r;
	}

	public void setOptedIn(boolean optedIn)
	{
		ui.execute(() ->
		{
			state.optedIn = optedIn;
			if (!optedIn)
			{
				state.listings.clear();
				state.message = "";
			}
			lastList = 0;
			changed();
		});
	}

	public void setVisible(boolean visible)
	{
		this.visible = visible;
		if (visible)
		{
			lastList = 0;
		}
	}

	/** Called every few seconds from a background timer. */
	public void tick()
	{
		ui.execute(() -> tickOnUi(System.currentTimeMillis()));
	}

	private void tickOnUi(long now)
	{
		if (!state.optedIn)
		{
			return;
		}
		if (state.catalog == null && !catalogAsked)
		{
			catalogAsked = true;
			// Applications made before a restart are only known to the server.
			refreshStatus();
			api.call(api.action("tags"), Catalog.class,
				c -> ui.execute(() ->
				{
					state.catalog = c;
					changed();
				}),
				e -> ui.execute(() ->
				{
					catalogAsked = false;
					say(e);
				}));
		}
		if (state.myListing != null)
		{
			// Someone joined or left the RuneLite party: tell the board now, so a full
			// party leaves it (and comes back when a place opens) without waiting.
			final int size = game.partySize();
			if (size != lastPartySize)
			{
				lastPartySize = size;
				lastHeartbeat = 0;
			}
		}
		if (!state.alerts.isEmpty() && (!visible || !state.raidFilter.isEmpty()) && now - lastAlertList >= ALERTS_EVERY_MS)
		{
			lastAlertList = now;
			api.call(api.action("list"), ListingsReply.class, r -> ui.execute(() -> checkAlerts(r.listings)), e -> { });
		}
		if (state.myListing != null && now - lastHeartbeat >= (visible ? HEARTBEAT_SEEN_MS : HEARTBEAT_HIDDEN_MS))
		{
			lastHeartbeat = now;
			heartbeat();
		}
		if (hasOpenApplication() && now - lastStatus >= STATUS_EVERY_MS)
		{
			lastStatus = now;
			refreshStatus();
		}
		if (visible && now - lastList >= LIST_EVERY_MS)
		{
			lastList = now;
			refreshMe();
			refreshList();
		}
	}

	private boolean hasOpenApplication()
	{
		for (Application a : state.myApplications.values())
		{
			if ("pending".equals(a.status) || "accepted".equals(a.status) || "joined".equals(a.status))
			{
				return true;
			}
		}
		return false;
	}

	public void setRegionFilter(String region)
	{
		state.regionFilter = region == null ? "" : region;
		saveFilters();
		changed();
	}

	private void saveFilters()
	{
		game.save(KEY_FILTERS, state.raidFilter.isEmpty() && state.regionFilter.isEmpty() ? "" : state.raidFilter + "|" + state.regionFilter);
	}

	public void setRaidFilter(String raid)
	{
		state.raidFilter = raid == null ? "" : raid;
		saveFilters();
		refreshList();
	}

	public void refresh()
	{
		refreshMe();
		refreshList();
		refreshStatus();
	}

	private void refreshMe()
	{
		game.snapshot(s -> ui.execute(() ->
		{
			state.loggedIn = s.loggedIn;
			state.myGear = s.loggedIn ? s.gear : null;
			state.myWorld = s.loggedIn ? s.world : 0;
			// Ask again on another account, or every five minutes while the last lookup came back empty.
			final long now = System.currentTimeMillis();
			if (s.loggedIn && (!s.name.equals(kcName) || (state.myKc.isEmpty() && now - kcAskedAt > 5 * 60_000)))
			{
				if (!s.name.equals(kcName))
				{
					state.myKc = new HashMap<>();
				}
				kcName = s.name;
				kcAskedAt = now;
				final String asked = s.name;
				game.killCounts(asked, kc -> ui.execute(() ->
				{
					if (asked.equals(kcName))
					{
						state.myKc = new HashMap<>(kc);
						changed();
					}
				}));
			}
			changed();
		}));
	}

	private void refreshList()
	{
		final JsonObject body = api.action("list");
		if (!state.raidFilter.isEmpty())
		{
			body.addProperty("raid", state.raidFilter);
		}
		api.call(body, ListingsReply.class, r -> ui.execute(() ->
		{
			// The board is one shared list: it says nothing about the caller, and it
			// leaves out gear (fetched when a party is opened) and full parties.
			if (state.raidFilter.isEmpty())
			{
				checkAlerts(r.listings);
			}
			state.listings = r.listings;
			final String mineId = state.myListing == null ? null : state.myListing.id;
			state.listings.removeIf(l -> l.id.equals(mineId) || state.isHidden(l.leader));
			mergeApplicationListings();
			for (Listing l : state.listings)
			{
				final Gear known = gearCache.get(l.id);
				if (known != null)
				{
					l.gear = known;
				}
			}
			if (BoardApi.UNREACHABLE.equals(state.message) || BoardApi.NO_SERVER.equals(state.message))
			{
				state.message = "";
			}
			changed();
		}), this::sayLater);
	}

	private void refreshStatus()
	{
		api.call(api.action("status"), ApplicationsReply.class, r -> ui.execute(() ->
		{
			final Map<String, Application> next = new HashMap<>();
			for (Application a : r.applications)
			{
				next.put(a.listingId, a);
				final Application before = state.myApplications.get(a.listingId);
				final String was = before == null ? null : before.status;
				final String who = a.listing == null ? "the leader" : a.listing.leader;
				if ("accepted".equals(a.status) && "pending".equals(was))
				{
					notify("notifyAccepted", who + " accepted you into their raid party.");
				}
				final String current = game.partyPassphrase();
				if ("kicked".equals(a.status) && !"kicked".equals(was))
				{
					// Leave if this is the party we are in, whether we joined it this session or before a restart.
					final String theirs = before != null && before.passphrase != null ? before.passphrase : joinedPassphrase(a.listingId);
					if (state.joined.remove(a.listingId) || (theirs != null && theirs.equals(current)))
					{
						game.leaveParty();
					}
					// After a restart every old removal comes back once: only tell the player about new ones.
					if (before != null)
					{
						notify("notifyAccepted", who + " removed you from their raid party.");
					}
				}
				if ("joined".equals(a.status) && a.passphrase != null && a.passphrase.equals(current))
				{
					state.joined.add(a.listingId);
				}
			}
			state.myApplications = next;
			state.joined.retainAll(next.keySet());
			mergeApplicationListings();
			changed();
		}), this::sayLater);
	}

	private void heartbeat()
	{
		final Listing mine = state.myListing;
		if (mine == null)
		{
			return;
		}
		game.snapshot(s ->
		{
			final JsonObject body = api.action("heartbeat");
			body.addProperty("listingId", mine.id);
			body.addProperty("members", game.partySize());
			api.call(body, ListingReply.class, r -> ui.execute(() ->
			{
				if (state.myListing != null && state.myListing.id.equals(mine.id))
				{
					state.myListing = r.listing;
					final java.util.List<Application> shown = new java.util.ArrayList<>();
					for (Application a : r.applications)
					{
						if (state.isHidden(a.name))
						{
							// Someone the leader hid: turn them away without showing them.
							if ("pending".equals(a.status) && seenApplicants.add(a.id))
							{
								decide(a, false);
							}
							continue;
						}
						shown.add(a);
						if ("pending".equals(a.status) && seenApplicants.add(a.id))
						{
							notify("notifyApplied", a.name + " applied to your raid party.");
						}
						lookUpKc(a, mine.raid);
					}
					state.applicants = shown;
					partyFull(r.listing);
					changed();
				}
			}), e -> ui.execute(() ->
			{
				if (e.contains("closed"))
				{
					// The server let it go (the PC slept, say): nothing to put back up later.
					state.myListing = null;
					state.applicants.clear();
					game.save(KEY_LAST_LISTING, "");
					fullTold = false;
				}
				say(e);
			}));
		});
	}

	public void post(Post post)
	{
		// One listing at a time: ignore a second press while the first is on its way.
		if (posting || state.myListing != null)
		{
			return;
		}
		posting = true;
		game.snapshot(s ->
		{
			if (!s.loggedIn)
			{
				ui.execute(() -> posting = false);
				sayLater("Log in to the game before posting.");
				return;
			}
			final String passphrase = game.ensureParty();
			if (passphrase == null || passphrase.isEmpty())
			{
				ui.execute(() -> posting = false);
				sayLater("Could not start a party. Try again.");
				return;
			}
			if (post.world <= 0)
			{
				post.world = s.world;
			}
			final JsonObject body = api.gson().toJsonTree(post).getAsJsonObject();
			body.addProperty("action", "create");
			body.addProperty("leader", s.name);
			body.add("gear", api.gson().toJsonTree(s.gear));
			body.addProperty("passphrase", passphrase);
			api.call(body, ListingReply.class, r -> ui.execute(() ->
			{
				posting = false;
				myPassphrase = passphrase;
				state.myListing = r.listing;
				state.applicants.clear();
				state.applicantKc.clear();
				state.message = "";
				state.savedListing = null;
				game.save(KEY_LAST_LISTING, api.gson().toJson(post));
				rememberLast(post);
				lastHeartbeat = System.currentTimeMillis();
				changed();
			}), e -> ui.execute(() ->
			{
				posting = false;
				say(e);
			}));
		});
	}

	public List<String> scoutedLayout()
	{
		return game.scoutedLayout();
	}

	/** The leader takes the listing down. It is not offered again after a restart. */
	public void closeListing()
	{
		closeListing(false);
	}

	/** started: the raid began, which counts a finished run for everyone who joined. */
	private void closeListing(boolean started)
	{
		game.save(KEY_LAST_LISTING, "");
		final Listing mine = state.myListing;
		if (mine == null)
		{
			return;
		}
		state.myListing = null;
		state.applicants.clear();
		changed();
		final JsonObject body = api.action("close");
		body.addProperty("listingId", mine.id);
		if (started)
		{
			body.addProperty("started", true);
		}
		fullTold = false;
		api.call(body, JsonObject.class, x -> { }, this::sayLater);
	}

	/**
	 * Applies with the player's items and, when the party has roles, the role they picked.
	 * No kill count is sent: the leader looks it up from the hiscores.
	 */
	public void apply(Listing listing, String role)
	{
		game.snapshot(s ->
		{
			if (!s.loggedIn)
			{
				sayLater("Log in to the game before applying.");
				return;
			}
			final JsonObject body = api.action("apply");
			body.addProperty("listingId", listing.id);
			body.addProperty("name", s.name);
			if (role != null)
			{
				body.addProperty("role", role);
			}
			body.add("gear", api.gson().toJsonTree(s.gear));
			if (state.learning)
			{
				body.addProperty("learner", true);
			}
			api.call(body, ApplicationReply.class, r -> ui.execute(() ->
			{
				if (r.application == null)
				{
					say("The board did not answer properly. Try again.");
					return;
				}
				r.application.listing = listing;
				state.myApplications.put(listing.id, r.application);
				state.message = "";
				changed();
			}), this::sayLater);
		});
	}

	/**
	 * Parties the player applied to stay visible even when they are not on the
	 * shared board (full ones are left off it): their details come with the
	 * player's applications.
	 */
	private void mergeApplicationListings()
	{
		final java.util.Set<String> shown = new java.util.HashSet<>();
		for (Listing l : state.listings)
		{
			shown.add(l.id);
		}
		for (Application a : state.myApplications.values())
		{
			if (a.listing != null && a.listing.id != null && !shown.contains(a.listing.id) && !"closed".equals(a.status)
				&& (state.raidFilter.isEmpty() || state.raidFilter.equals(a.listing.raid)))
			{
				state.listings.add(a.listing);
				shown.add(a.listing.id);
			}
		}
	}

	/** Leader gear already fetched, by listing id: the board list leaves gear out. */
	private final Map<String, Gear> gearCache = new HashMap<>();
	private final java.util.Set<String> gearAsked = new java.util.HashSet<>();

	/** Fetches one leader's gear when their party is opened. */
	public void loadGear(Listing listing)
	{
		if (listing == null || gearCache.containsKey(listing.id) || !gearAsked.add(listing.id))
		{
			return;
		}
		final JsonObject body = api.action("listing");
		body.addProperty("listingId", listing.id);
		api.call(body, ListingReply.class, r -> ui.execute(() ->
		{
			if (r.listing != null && r.listing.gear != null)
			{
				gearCache.put(listing.id, r.listing.gear);
				for (Listing l : state.listings)
				{
					if (l.id.equals(listing.id))
					{
						l.gear = r.listing.gear;
					}
				}
				changed();
			}
		}), e -> ui.execute(() -> gearAsked.remove(listing.id)));
	}

	/** The leader's own hiscores lookup of an applicant's kill count for the raid. */
	private void lookUpKc(Application a, String raid)
	{
		if (!kcLookedUp.add(a.id))
		{
			return;
		}
		game.killCounts(a.name, kc -> ui.execute(() ->
		{
			final Integer v = kc.get(raid);
			state.applicantKc.put(a.id, v == null ? -1 : v);
			changed();
		}));
	}

	/** Stops showing a player's parties and applications. Undo it in the plugin's settings. */
	public void hide(String name)
	{
		if (name == null || name.isEmpty())
		{
			return;
		}
		state.hidden.add(BoardState.plain(name).toLowerCase());
		game.save(KEY_HIDDEN, String.join(",", new java.util.TreeSet<>(state.hidden)));
		for (Application a : new java.util.ArrayList<>(state.applicants))
		{
			if (name.equalsIgnoreCase(a.name))
			{
				if ("pending".equals(a.status))
				{
					decide(a, false);
				}
				else
				{
					kick(a);
				}
			}
		}
		state.listings.removeIf(l -> state.isHidden(l.leader));
		changed();
	}

	/** Reads the hidden list again, after the player edits it in the settings. */
	public void reloadHidden()
	{
		final String raw = game.load(KEY_HIDDEN);
		final java.util.Set<String> next = new java.util.HashSet<>();
		if (raw != null)
		{
			for (String n : raw.split(","))
			{
				if (!n.trim().isEmpty())
				{
					next.add(BoardState.plain(n).toLowerCase());
				}
			}
		}
		ui.execute(() ->
		{
			state.hidden = next;
			lastList = 0;
			changed();
		});
	}

	// ---------------------------------------------------------------- presets

	/** Saved presets, in the order they were made. */
	public java.util.List<com.forgebingo.raidfinder.core.Models.Preset> presets()
	{
		final String raw = game.load(KEY_PRESETS);
		if (raw == null || raw.isEmpty())
		{
			return new java.util.ArrayList<>();
		}
		try
		{
			final com.forgebingo.raidfinder.core.Models.Preset[] list = api.gson().fromJson(raw, com.forgebingo.raidfinder.core.Models.Preset[].class);
			final java.util.List<com.forgebingo.raidfinder.core.Models.Preset> out = new java.util.ArrayList<>();
			for (com.forgebingo.raidfinder.core.Models.Preset p : list)
			{
				if (p != null && p.name != null && p.post != null && p.post.raid != null)
				{
					out.add(p);
				}
			}
			return out;
		}
		catch (RuntimeException e)
		{
			return new java.util.ArrayList<>();
		}
	}

	/** Saves the settings under a name. The same name replaces the old one. False when there are too many. */
	public boolean savePreset(String name, Post post)
	{
		final java.util.List<com.forgebingo.raidfinder.core.Models.Preset> list = presets();
		list.removeIf(p -> p.name.equalsIgnoreCase(name));
		if (list.size() >= MAX_PRESETS)
		{
			return false;
		}
		final com.forgebingo.raidfinder.core.Models.Preset p = new com.forgebingo.raidfinder.core.Models.Preset();
		p.name = name;
		p.post = withoutLayout(post);
		list.add(p);
		game.save(KEY_PRESETS, api.gson().toJson(list));
		changed();
		return true;
	}

	public void deletePreset(String name)
	{
		final java.util.List<com.forgebingo.raidfinder.core.Models.Preset> list = presets();
		list.removeIf(p -> p.name.equalsIgnoreCase(name));
		game.save(KEY_PRESETS, list.isEmpty() ? "" : api.gson().toJson(list));
		changed();
	}

	/** The settings last posted for a raid, or null. Used to fill in Make party. */
	public Post lastFor(String raid)
	{
		return lastByRaid().get(raid);
	}

	private Map<String, Post> lastByRaid()
	{
		final String raw = game.load(KEY_LAST_BY_RAID);
		final Map<String, Post> out = new HashMap<>();
		if (raw == null || raw.isEmpty())
		{
			return out;
		}
		try
		{
			final com.google.gson.JsonObject o = api.gson().fromJson(raw, com.google.gson.JsonObject.class);
			for (String raid : o.keySet())
			{
				out.put(raid, api.gson().fromJson(o.get(raid), Post.class));
			}
		}
		catch (RuntimeException e)
		{
			// Unreadable: start fresh.
		}
		return out;
	}

	private void rememberLast(Post post)
	{
		final Map<String, Post> all = lastByRaid();
		all.put(post.raid, withoutLayout(post));
		game.save(KEY_LAST_BY_RAID, api.gson().toJson(all));
	}

	/** A Chambers layout belongs to one scouted raid, so it is never kept for next time. */
	private Post withoutLayout(Post post)
	{
		final Post copy = api.gson().fromJson(api.gson().toJson(post), Post.class);
		copy.layout = new java.util.ArrayList<>();
		return copy;
	}

	/** Puts back up the listing that was taken down when RuneLite closed. */
	public void repostSaved()
	{
		final Post saved = state.savedListing;
		if (saved != null)
		{
			post(saved);
		}
	}

	public void forgetSaved()
	{
		state.savedListing = null;
		game.save(KEY_LAST_LISTING, "");
		changed();
	}

	/**
	 * A raid has begun for this player. A leader's listing for it comes down (and counts
	 * as a finished run), and applications to other parties are withdrawn, so no leader
	 * accepts someone who is already raiding.
	 */
	public void raidStarted(String raid)
	{
		ui.execute(() ->
		{
			final Listing mine = state.myListing;
			if (mine != null && mine.raid.equals(raid))
			{
				closeListing(true);
				notify("notifyListing", "Your raid has started, so your ForgeBingo Raid Finder listing was taken down.");
			}
			int withdrawn = 0;
			for (Application a : new java.util.ArrayList<>(state.myApplications.values()))
			{
				if (!state.joined.contains(a.listingId) && ("pending".equals(a.status) || "accepted".equals(a.status)))
				{
					withdrawQuietly(a.listingId, a);
					withdrawn++;
				}
			}
			if (withdrawn > 0)
			{
				notify("notifyListing", "Your raid has started, so your " + (withdrawn == 1 ? "other application was" : withdrawn + " other applications were")
					+ " withdrawn.");
			}
			changed();
		});
	}

	/**
	 * The board leaves a full party off the list. Tell the leader once, and turn away
	 * anyone still waiting, so they are not left hanging. A place opening resets it.
	 */
	private void partyFull(Listing l)
	{
		if (l == null || !l.full)
		{
			fullTold = false;
			return;
		}
		if (fullTold)
		{
			return;
		}
		fullTold = true;
		int turnedAway = 0;
		for (Application a : new java.util.ArrayList<>(state.applicants))
		{
			if ("pending".equals(a.status))
			{
				decide(a, false);
				turnedAway++;
			}
		}
		notify("notifyListing", "Your raid party is full, so it is off the board" + (turnedAway > 0 ? " and " + turnedAway
			+ (turnedAway == 1 ? " waiting player was" : " waiting players were") + " turned away." : "."));
	}

	// ---------------------------------------------------------------- what's new

	/** Bump with each update worth telling players about. */
	static final String NOTES_VERSION = "2026-12-04";
	static final String KEY_NOTES_SEEN = "notesSeen";
	private static final String[] NOTES = {
		"Alerts: get told when a party",
		"you would join is posted.",
		"Learning: say you are learning,",
		"and see teaching parties first.",
		"Run counts show how many raids",
		"a player finished through the board.",
		"Party cards show raid kill counts",
		"and personal bests.",
	};

	/** The update notes, until the player closes them; null once seen. */
	public String[] whatsNew()
	{
		return NOTES_VERSION.equals(game.load(KEY_NOTES_SEEN)) ? null : NOTES;
	}

	public void whatsNewSeen()
	{
		game.save(KEY_NOTES_SEEN, NOTES_VERSION);
		changed();
	}

	// ---------------------------------------------------------------- learning and alerts

	/** "I'm learning": applications say so, and parties for learners come first. */
	public void setLearning(boolean learning)
	{
		state.learning = learning;
		game.save(KEY_LEARNING, learning ? "true" : "");
		changed();
	}

	private java.util.List<com.forgebingo.raidfinder.core.Models.Alert> loadAlerts()
	{
		final String raw = game.load(KEY_ALERTS);
		final java.util.List<com.forgebingo.raidfinder.core.Models.Alert> out = new java.util.ArrayList<>();
		if (raw == null || raw.isEmpty())
		{
			return out;
		}
		try
		{
			for (com.forgebingo.raidfinder.core.Models.Alert a : api.gson().fromJson(raw, com.forgebingo.raidfinder.core.Models.Alert[].class))
			{
				if (a != null && out.size() < com.forgebingo.raidfinder.core.Alerts.MAX)
				{
					out.add(a);
				}
			}
		}
		catch (RuntimeException e)
		{
			// Unreadable: start with none.
		}
		return out;
	}

	/** Adds an alert. False when there are already too many. */
	public boolean addAlert(com.forgebingo.raidfinder.core.Models.Alert alert)
	{
		if (state.alerts.size() >= com.forgebingo.raidfinder.core.Alerts.MAX)
		{
			return false;
		}
		state.alerts.add(alert);
		saveAlerts();
		return true;
	}

	public void removeAlert(com.forgebingo.raidfinder.core.Models.Alert alert)
	{
		state.alerts.remove(alert);
		saveAlerts();
	}

	private void saveAlerts()
	{
		game.save(KEY_ALERTS, state.alerts.isEmpty() ? "" : api.gson().toJson(state.alerts));
		lastAlertList = 0;
		changed();
	}

	/** Notifies about parties that are new since the last look and match an alert. */
	private void checkAlerts(List<Listing> listings)
	{
		final boolean busy = state.myListing != null || !state.joined.isEmpty();
		for (Listing l : listings)
		{
			if (!alertSeen.add(l.id) || !alertsPrimed || busy || state.isHidden(l.leader) || l.full)
			{
				continue;
			}
			if (com.forgebingo.raidfinder.core.Alerts.any(state.alerts, l))
			{
				if (game.option("quietAlertsInRaid") && game.inRaid())
				{
					continue;
				}
				notify("notifyAlerts", "New " + RAID_NAMES.getOrDefault(l.raid, l.raid) + " party: " + l.leader + ", " + l.members + "/" + l.size
					+ ", world " + l.world + (l.region == null || l.region.isEmpty() ? "" : " (" + l.region + ")") + ".");
			}
		}
		alertsPrimed = true;
	}

	/** Whether the player has a listing up for this raid. Safe to call from any thread. */
	public boolean leadsRaid(String raid)
	{
		final Listing mine = state.myListing;
		return mine != null && raid.equals(mine.raid);
	}

	public int gameRaidLevel()
	{
		return game.toaRaidLevel();
	}

	/** Item ids worth remembering from the bank. Safe to call from any thread. */
	public java.util.Set<Integer> tagItemIds()
	{
		final Catalog c = state.catalog;
		return c == null ? java.util.Collections.emptySet() : TagChecker.itemIds(c.tags);
	}

	public void withdraw(Listing listing)
	{
		final Application a = state.myApplications.remove(listing.id);
		state.joined.remove(listing.id);
		changed();
		if (a == null)
		{
			return;
		}
		// The id is not known yet for an application learned from the listing feed, so say which listing too.
		final JsonObject body = api.action("withdraw");
		if (a.id != null)
		{
			body.addProperty("applicationId", a.id);
		}
		body.addProperty("listingId", listing.id);
		api.call(body, JsonObject.class, x -> { }, this::sayLater);
	}

	public void decide(Application application, boolean accept)
	{
		final JsonObject body = api.action("decide");
		body.addProperty("applicationId", application.id);
		body.addProperty("accept", accept);
		api.call(body, ApplicationReply.class, r -> ui.execute(() ->
		{
			if (accept)
			{
				application.status = "accepted";
			}
			else
			{
				state.applicants.remove(application);
			}
			changed();
		}), e -> ui.execute(() ->
		{
			// Most often: that role was taken meanwhile.
			say(e);
			lastHeartbeat = 0;
		}));
	}

	/** The leader removes someone they accepted. Their plugin leaves the party when it next checks in. */
	public void kick(Application application)
	{
		state.applicants.remove(application);
		changed();
		final JsonObject body = api.action("kick");
		body.addProperty("applicationId", application.id);
		api.call(body, ApplicationReply.class, x -> ui.execute(() -> lastHeartbeat = 0), this::sayLater);
	}

	/** The one click that puts an accepted player into the leader's party. */
	public void joinParty(Listing listing)
	{
		final Application a = state.myApplications.get(listing.id);
		if (a == null || a.passphrase == null || a.passphrase.isEmpty())
		{
			say("Waiting for the party details. Try again in a moment.");
			lastStatus = 0;
			return;
		}
		game.joinParty(a.passphrase);
		// Kept on disk, so a removal that happens while RuneLite is closed still leaves this party.
		game.save(KEY_JOINED, listing.id + "|" + a.passphrase);
		state.joined.add(listing.id);
		a.status = "joined";
		final JsonObject body = api.action("joined");
		body.addProperty("applicationId", a.id);
		api.call(body, ApplicationReply.class, x -> { }, this::sayLater);
		changed();
		onJoined.run();
	}

	public void leaveParty()
	{
		game.leaveParty();
		dropJoined();
		if (state.myListing != null)
		{
			closeListing();
		}
		changed();
	}

	/**
	 * The player moved straight into another party. A listing for the old party is
	 * taken down, and parties joined through the board are left on the board.
	 */
	public void partyMoved(String passphrase)
	{
		ui.execute(() ->
		{
			if (state.myListing != null && myPassphrase != null && !myPassphrase.equals(passphrase))
			{
				closeListing();
			}
			for (String listingId : new java.util.ArrayList<>(state.joined))
			{
				final Application a = state.myApplications.get(listingId);
				if (a == null || a.passphrase == null || !a.passphrase.equals(passphrase))
				{
					state.joined.remove(listingId);
					withdrawQuietly(listingId, a);
				}
			}
			changed();
		});
	}

	private void withdrawQuietly(String listingId, Application a)
	{
		state.myApplications.remove(listingId);
		final JsonObject body = api.action("withdraw");
		if (a != null && a.id != null)
		{
			body.addProperty("applicationId", a.id);
		}
		body.addProperty("listingId", listingId);
		api.call(body, JsonObject.class, x -> { }, x -> { });
	}

	/** The party ended some other way (left from another plugin, or it was closed). */
	public void partyEnded()
	{
		ui.execute(() ->
		{
			dropJoined();
			if (state.myListing != null)
			{
				closeListing();
			}
			changed();
		});
	}

	/** Leaves, on the board, every party joined through it, so its member list stays true. */
	private void dropJoined()
	{
		for (String listingId : new java.util.ArrayList<>(state.joined))
		{
			final Application a = state.myApplications.remove(listingId);
			if (a != null && a.id != null)
			{
				final JsonObject body = api.action("withdraw");
				body.addProperty("applicationId", a.id);
				api.call(body, JsonObject.class, x -> { }, x -> { });
			}
		}
		state.joined.clear();
	}

	/** Takes the listing down without waiting for a reply, for when the plugin stops. */
	public void shutDown()
	{
		final Listing mine = state.myListing;
		if (mine != null)
		{
			final JsonObject body = api.action("close");
			body.addProperty("listingId", mine.id);
			api.call(body, JsonObject.class, x -> { }, x -> { });
		}
	}

	/** The passphrase of the board party last joined, if it was this listing's; else null. */
	private String joinedPassphrase(String listingId)
	{
		final String saved = game.load(KEY_JOINED);
		final int bar = saved == null ? -1 : saved.indexOf('|');
		return bar > 0 && saved.substring(0, bar).equals(listingId) ? saved.substring(bar + 1) : null;
	}

	/** A notification, unless the player turned that kind off in the settings. */
	private void notify(String setting, String message)
	{
		if (game.option(setting))
		{
			game.notifyPlayer(message);
		}
	}

	private void say(String message)
	{
		state.message = message == null ? "" : message;
		changed();
	}

	private void sayLater(String message)
	{
		ui.execute(() -> say(message));
	}

	private void changed()
	{
		onChange.run();
	}

	/** For tests and the preview: run a block against the state on the UI executor. */
	public void edit(Consumer<BoardState> edit)
	{
		ui.execute(() ->
		{
			edit.accept(state);
			changed();
		});
	}

	public static Gear emptyGear()
	{
		return new Gear();
	}
}
