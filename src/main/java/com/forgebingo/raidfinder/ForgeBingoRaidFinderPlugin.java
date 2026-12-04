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
package com.forgebingo.raidfinder;

import com.google.gson.Gson;
import com.google.inject.Provides;
import com.forgebingo.raidfinder.board.BoardController;
import com.forgebingo.raidfinder.board.GameBridge;
import com.forgebingo.raidfinder.core.BoardApi;
import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.party.PartyCardSettings;
import com.forgebingo.raidfinder.party.data.PartyPlayer;
import com.forgebingo.raidfinder.party.data.PrayerData;
import com.forgebingo.raidfinder.party.data.Prayers;
import com.forgebingo.raidfinder.party.data.events.PartyMiscChange;
import com.forgebingo.raidfinder.party.data.events.RpfBatchedChange;
import com.forgebingo.raidfinder.party.ui.PlayerPanel;
import com.forgebingo.raidfinder.party.ui.prayer.PrayerSprites;
import com.forgebingo.raidfinder.ui.BoardPanel;
import com.forgebingo.raidfinder.ui.FinderPanel;
import com.forgebingo.raidfinder.ui.ItemIcons;
import com.forgebingo.raidfinder.ui.PartyView;
import java.awt.image.BufferedImage;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import javax.inject.Inject;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.Item;
import net.runelite.api.ItemContainer;
import net.runelite.api.Prayer;
import net.runelite.api.Skill;
import net.runelite.api.events.ChatMessage;
import net.runelite.api.events.GameStateChanged;
import net.runelite.api.events.ItemContainerChanged;
import net.runelite.api.events.MenuOptionClicked;
import net.runelite.api.events.GameTick;
import net.runelite.api.events.VarbitChanged;
import net.runelite.api.gameval.InventoryID;
import net.runelite.api.gameval.VarPlayerID;
import net.runelite.api.gameval.VarbitID;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.config.ConfigManager;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.events.ConfigChanged;
import net.runelite.client.events.PartyChanged;
import net.runelite.client.events.PartyMemberAvatar;
import net.runelite.client.game.ItemManager;
import net.runelite.client.game.SpriteManager;
import net.runelite.client.hiscore.HiscoreClient;
import net.runelite.client.hiscore.HiscoreEndpoint;
import net.runelite.client.hiscore.HiscoreResult;
import net.runelite.client.hiscore.HiscoreSkill;
import net.runelite.client.party.PartyDataService;
import net.runelite.client.party.PartyDataType;
import net.runelite.client.party.PartyMember;
import net.runelite.client.party.PartyService;
import net.runelite.client.party.WSClient;
import net.runelite.client.party.events.UserPart;
import net.runelite.client.party.messages.PartyData;
import net.runelite.client.party.messages.UserSync;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.raids.Raid;
import net.runelite.client.plugins.raids.RaidRoom;
import net.runelite.client.plugins.raids.RoomType;
import net.runelite.client.plugins.raids.events.RaidReset;
import net.runelite.client.plugins.raids.events.RaidScouted;
import net.runelite.client.plugins.raids.solver.Room;
import net.runelite.client.task.Schedule;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.util.ImageUtil;
import net.runelite.client.util.Text;
import okhttp3.OkHttpClient;

/**
 * A bulletin board for raid groups, plus live party member cards.
 * The party half (everything from "Party sync" down) is adapted from
 * Hub Party Panel's PartyPanelPlugin.
 */
@Slf4j
@PluginDescriptor(
	name = "ForgeBingo Raid Finder",
	description = "A party panel with tile pings, plus a shared board to find raid groups",
	tags = {"raid", "party", "lfg", "team", "cox", "tob", "toa", "group"}
)
public class ForgeBingoRaidFinderPlugin extends Plugin implements GameBridge
{
	private static final BufferedImage ICON = ImageUtil.loadImageResource(ForgeBingoRaidFinderPlugin.class, "icon.png");

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private ClientToolbar clientToolbar;
	@Inject
	private ForgeBingoRaidFinderConfig config;
	@Inject
	private ConfigManager configManager;
	@Inject
	private PartyService partyService;
	@Inject
	private PartyDataService partyDataService;
	@Inject
	private SpriteManager spriteManager;
	@Inject
	private ItemManager itemManager;
	@Inject
	private WSClient wsClient;
	@Inject
	private OkHttpClient okHttpClient;
	@Inject
	private Gson gson;
	@Inject
	private HiscoreClient hiscoreClient;
	@Inject
	private net.runelite.client.Notifier notifier;
	@Inject
	private net.runelite.client.input.KeyManager keyManager;
	@Inject
	private net.runelite.client.ui.overlay.OverlayManager overlayManager;
	@Inject
	private com.forgebingo.raidfinder.ping.PingOverlay pingOverlay;

	/** Party member colours for pings, picked by member id. */
	private static final java.awt.Color[] PING_COLORS = {
		new java.awt.Color(0xFF, 0x98, 0x1F), new java.awt.Color(0x3F, 0xC8, 0xFF), new java.awt.Color(0x6A, 0xE0, 0x5A),
		new java.awt.Color(0xFF, 0x5A, 0x8A), new java.awt.Color(0xC0, 0x8A, 0xFF), new java.awt.Color(0xFF, 0xE0, 0x4A),
		new java.awt.Color(0x4A, 0xE0, 0xC8), new java.awt.Color(0xFF, 0x6A, 0x4A)};
	private volatile boolean pingKeyDown;
	private final net.runelite.client.util.HotkeyListener pingKey = new net.runelite.client.util.HotkeyListener(() -> config.pingHotkey())
	{
		@Override
		public void hotkeyPressed()
		{
			pingKeyDown = true;
		}

		@Override
		public void hotkeyReleased()
		{
			pingKeyDown = false;
		}
	};
	@Inject
	private ScheduledExecutorService executor;

	@Getter
	/** Written on the client and event threads, read on the Swing thread. */
	private final Map<Long, PartyPlayer> partyMembers = new java.util.concurrent.ConcurrentHashMap<>();
	private PartyPlayer myPlayer = null;
	private RpfBatchedChange currentChange = new RpfBatchedChange();
	private Instant lastLogout;

	private NavigationButton navButton;
	/** Whether the sidebar icon is showing; it can be set to show only while in a party. */
	private boolean navShown;
	private com.forgebingo.raidfinder.ui.PartyReminderOverlay reminderOverlay;
	private FinderPanel panel;
	private BoardPanel boardPanel;
	private PartyView partyView;
	private BoardApi api;
	private BoardController board;
	private ScheduledFuture<?> ticker;
	private volatile java.util.List<String> scoutedLayout = Collections.emptyList();
	private volatile int toaRaidLevel;
	private volatile int lastTobStatus;
	/** Inside Chambers of Xeric or Tombs of Amascut, from the game. */
	private volatile boolean inCox;
	private volatile boolean inToa;
	/** Each member's raid kill counts and personal bests, by party member id. */
	private final Map<Long, com.forgebingo.raidfinder.party.data.events.RpfRaidStats> raidStats = new java.util.concurrent.ConcurrentHashMap<>();
	/** What this player last sent; null to send again. Client thread only. */
	private com.forgebingo.raidfinder.party.data.events.RpfRaidStats lastSentStats;

	/** Per-account: requirement items seen in the bank, as comma-separated ids. */
	private static final String KEY_BANK = "bankItems";
	/** The last party joined, for "Rejoin last party". */
	private static final String KEY_LAST_PARTY = "lastParty";
	/** RuneLite's Chambers of Xeric start message. */
	private static final String COX_START = "The raid has begun!";
	/** Theatre of Blood party status: 2 while inside the raid. */
	private static final int TOB_INSIDE = 2;
	/**
	 * Tombs of Amascut: the map regions of the raid itself, from the Nexus to the Tomb
	 * (as the Tombs of Amascut hub plugin lists them). The Nexus is where the party
	 * lands when the raid starts; the outside lobby is not on this list.
	 */
	private static final java.util.Set<Integer> TOA_REGIONS = java.util.Collections.unmodifiableSet(new java.util.HashSet<>(
		java.util.Arrays.asList(14160, 15698, 15700, 14162, 14164, 15186, 15188, 14674, 14676, 15184, 15696, 14672)));

	@Provides
	ForgeBingoRaidFinderConfig provideConfig(ConfigManager configManager)
	{
		return configManager.getConfig(ForgeBingoRaidFinderConfig.class);
	}

	@Override
	protected void startUp() throws Exception
	{
		if (config.token().isEmpty())
		{
			config.setToken(UUID.randomUUID().toString());
		}
		api = new BoardApi(okHttpClient, gson);
		api.configure(config.serverUrl(), config.token());
		board = new BoardController(api, this, SwingUtilities::invokeLater);

		final PartyCardSettings settings = new PartyCardSettings()
		{
			@Override
			public boolean autoExpandMembers()
			{
				return config.autoExpandMembers();
			}

			@Override
			public boolean displayVirtualLevels()
			{
				return config.displayVirtualLevels();
			}

			@Override
			public boolean displayPlayerWorlds()
			{
				return config.displayPlayerWorlds();
			}

			@Override
			public boolean showPartyControls()
			{
				return config.showPartyControls();
			}

			@Override
			public boolean showPartyPassphrase()
			{
				return config.showPartyPassphrase();
			}

			@Override
			public boolean showRequirementTicks()
			{
				return config.showRequirementTicks();
			}

			@Override
			public boolean showRaidStats()
			{
				return config.showRaidStats();
			}
		};
		final ItemIcons icons = this::applyItemIcon;

		final com.forgebingo.raidfinder.ui.PartyControls controls = new com.forgebingo.raidfinder.ui.PartyControls()
		{
			@Override
			public boolean inParty()
			{
				return isInParty();
			}

			@Override
			public String passphrase()
			{
				final String p = partyService.getPartyPassphrase();
				return p == null ? "" : p;
			}

			@Override
			public String lastPassphrase()
			{
				return load(KEY_LAST_PARTY);
			}

			@Override
			public void create()
			{
				clientThread.invokeLater(() -> partyService.changeParty(partyService.generatePassphrase()));
			}

			@Override
			public void join(String passphrase)
			{
				joinParty(passphrase);
			}

			@Override
			public void leave()
			{
				board.leaveParty();
			}

			@Override
			public String pingHint()
			{
				final net.runelite.client.config.Keybind key = config.pingHotkey();
				return !config.pings() || key == null || net.runelite.client.config.Keybind.NOT_SET.equals(key) ? ""
					: "Ping a tile: hold " + key + " and click it";
			}
		};
		partyView = new PartyView(() -> partyMembers, controls, board::state, settings, spriteManager, itemManager);
		partyView.setRaidStats(raidStats::get);
		boardPanel = new BoardPanel(board, icons, () -> config.setUseBoard(true));
		panel = new FinderPanel(boardPanel, partyView, () -> board.setVisible(true), () -> board.setVisible(false));
		board.onChange(() ->
		{
			boardPanel.render();
			partyView.refreshTags();
		});
		board.onJoined(panel::showParty);
		board.setOptedIn(config.useBoard());
		if (!config.useBoard() || config.openOn() == ForgeBingoRaidFinderConfig.OpenTab.PARTY)
		{
			// Without the board, or when the player chose it, open on the party tab.
			panel.showParty();
		}

		navButton = NavigationButton.builder()
			.tooltip("ForgeBingo Raid Finder")
			.icon(ICON)
			.priority(7)
			.panel(panel)
			.build();
		updateNavButton();
		reminderOverlay = new com.forgebingo.raidfinder.ui.PartyReminderOverlay(
			() -> config.partyReminder() && !isInParty() && client.getGameState() == GameState.LOGGED_IN);
		overlayManager.add(reminderOverlay);
		pingOverlay.setSeconds(config.pingSeconds());

		wsClient.registerMessage(RpfBatchedChange.class);
		wsClient.registerMessage(com.forgebingo.raidfinder.ping.RpfTilePing.class);
		wsClient.registerMessage(com.forgebingo.raidfinder.party.data.events.RpfRaidStats.class);
		keyManager.registerKeyListener(pingKey);
		overlayManager.add(pingOverlay);
		partyDataService.subscribe(this,
			PartyDataType.CHARACTER_NAME,
			PartyDataType.ENERGY,
			PartyDataType.SPEC,
			PartyDataType.INV,
			PartyDataType.WORN,
			PartyDataType.ACTIVE_PRAYERS,
			PartyDataType.RUNE_POUCH,
			PartyDataType.QUIVER
		);
		partyDataService.subscribe(this, Skill.values());

		if (isInParty())
		{
			clientThread.invokeLater(() ->
			{
				myPlayer = new PartyPlayer(partyService.getLocalMember(), client, itemManager, clientThread);
				partyService.send(new UserSync());
				partyService.send(partyPlayerAsBatchedChange());
			});
		}

		lastLogout = Instant.now();
		ticker = executor.scheduleWithFixedDelay(board::tick, 1, 5, TimeUnit.SECONDS);
		log.info("ForgeBingo Raid Finder started (board {})", config.useBoard() ? "on" : "off");
	}

	@Override
	protected void shutDown() throws Exception
	{
		if (ticker != null)
		{
			ticker.cancel(false);
			ticker = null;
		}
		board.shutDown();

		if (isInParty() && myPlayer != null)
		{
			final RpfBatchedChange cleanUserInfo = partyPlayerAsBatchedChange();
			cleanUserInfo.setM(Collections.emptySet());
			partyService.send(cleanUserInfo);
		}

		clientToolbar.removeNavigation(navButton);
		navShown = false;
		overlayManager.remove(reminderOverlay);
		partyMembers.clear();
		wsClient.unregisterMessage(RpfBatchedChange.class);
		wsClient.unregisterMessage(com.forgebingo.raidfinder.ping.RpfTilePing.class);
		wsClient.unregisterMessage(com.forgebingo.raidfinder.party.data.events.RpfRaidStats.class);
		raidStats.clear();
		lastSentStats = null;
		keyManager.unregisterKeyListener(pingKey);
		overlayManager.remove(pingOverlay);
		pingOverlay.clear();
		pingKeyDown = false;
		partyDataService.unsubscribe(this, PartyDataType.values());
		partyDataService.unsubscribe(this, Skill.values());
		currentChange = new RpfBatchedChange();
		partyView.getPlayerPanelMap().clear();
		myPlayer = null;
		lastLogout = null;
	}

	@Subscribe
	protected void onConfigChanged(final ConfigChanged c)
	{
		if (!c.getGroup().equals(ForgeBingoRaidFinderConfig.GROUP))
		{
			return;
		}
		switch (c.getKey())
		{
			case "useBoard":
				board.setOptedIn(config.useBoard());
				SwingUtilities.invokeLater(() ->
				{
					if (config.useBoard())
					{
						panel.showBoard();
					}
				});
				break;
			case "pings":
			case "pingHotkey":
				SwingUtilities.invokeLater(partyView::updateParty);
				break;
			case "hiddenPlayers":
				board.reloadHidden();
				break;
			case "serverUrl":
				api.configure(config.serverUrl(), config.token());
				break;
			case "autoExpandMembers":
				SwingUtilities.invokeLater(() -> partyView.updatePartyMembersExpand(config.autoExpandMembers()));
				break;
			case "displayVirtualLevels":
				SwingUtilities.invokeLater(partyView::updateDisplayVirtualLevels);
				break;
			case "displayPlayerWorlds":
				SwingUtilities.invokeLater(partyView::updateDisplayPlayerWorlds);
				break;
			case "showPartyControls":
			case "showPartyPassphrase":
				SwingUtilities.invokeLater(partyView::updateParty);
				break;
			case "showRequirementTicks":
			case "showRaidStats":
				SwingUtilities.invokeLater(partyView::refreshTags);
				break;
			case "shareRaidStats":
				clientThread.invoke(() -> lastSentStats = null);
				break;
			case "alwaysShowIcon":
				updateNavButton();
				break;
			case "pingSeconds":
				pingOverlay.setSeconds(config.pingSeconds());
				break;
			case "rememberBankItems":
				if (!config.rememberBankItems())
				{
					configManager.unsetRSProfileConfiguration(ForgeBingoRaidFinderConfig.GROUP, KEY_BANK);
				}
				break;
			default:
				break;
		}
	}

	// ---------------------------------------------------------------- Board bridge

	@Override
	public boolean inRaid()
	{
		return inCox || inToa || lastTobStatus == TOB_INSIDE;
	}

	@Override
	public boolean option(String key)
	{
		return !"false".equals(configManager.getConfiguration(ForgeBingoRaidFinderConfig.GROUP, key));
	}

	/** Shows the sidebar icon always, or only while in a party, as the settings say. */
	private void updateNavButton()
	{
		SwingUtilities.invokeLater(() ->
		{
			final boolean show = config.alwaysShowIcon() || isInParty();
			if (show && !navShown)
			{
				clientToolbar.addNavigation(navButton);
			}
			else if (!show && navShown)
			{
				clientToolbar.removeNavigation(navButton);
			}
			navShown = show;
		});
	}

	@Override
	public void snapshot(Consumer<Snapshot> out)
	{
		clientThread.invoke(() ->
		{
			final Snapshot s = new Snapshot();
			s.loggedIn = client.getGameState() == GameState.LOGGED_IN && client.getLocalPlayer() != null
				&& client.getLocalPlayer().getName() != null;
			if (s.loggedIn)
			{
				// The game can put non-breaking spaces in names; the board and the hiscores want plain ones.
			s.name = Text.sanitize(client.getLocalPlayer().getName());
				s.world = client.getWorld();
				s.gear = new Gear(ids(client.getItemContainer(InventoryID.WORN), 14), ids(client.getItemContainer(InventoryID.INV), 28));
				s.gear.bank = bankItems();
			}
			out.accept(s);
		});
	}

	private static int[] ids(ItemContainer container, int size)
	{
		final int[] out = new int[size];
		java.util.Arrays.fill(out, -1);
		if (container != null)
		{
			final Item[] items = container.getItems();
			for (int i = 0; i < items.length && i < size; i++)
			{
				out[i] = items[i] == null || items[i].getQuantity() <= 0 ? -1 : items[i].getId();
			}
		}
		return out;
	}

	@Override
	public void killCounts(String name, Consumer<Map<String, Integer>> out)
	{
		hiscoreClient.lookupAsync(name, HiscoreEndpoint.NORMAL).whenComplete((result, error) ->
		{
			final Map<String, Integer> kc = new HashMap<>();
			if (result != null)
			{
				kc.put("COX", sumKc(kc(result, HiscoreSkill.CHAMBERS_OF_XERIC), kc(result, HiscoreSkill.CHAMBERS_OF_XERIC_CHALLENGE_MODE)));
				kc.put("TOB", sumKc(kc(result, HiscoreSkill.THEATRE_OF_BLOOD), kc(result, HiscoreSkill.THEATRE_OF_BLOOD_HARD_MODE)));
				kc.put("TOA", sumKc(kc(result, HiscoreSkill.TOMBS_OF_AMASCUT), kc(result, HiscoreSkill.TOMBS_OF_AMASCUT_EXPERT)));
				kc.put("TFA", kc(result, HiscoreSkill.THE_FRACTURED_ARCHIVE));
			}
			out.accept(kc);
		});
	}

	private static int kc(HiscoreResult result, HiscoreSkill skill)
	{
		final net.runelite.client.hiscore.Skill s = result.getSkill(skill);
		// The hiscores give -1 when a player is not ranked: that is unknown, not zero.
		return s == null || s.getLevel() < 0 ? -1 : s.getLevel();
	}

	/** Adds the ranked counts; -1 when neither is ranked. */
	static int sumKc(int a, int b)
	{
		if (a < 0 && b < 0)
		{
			return -1;
		}
		return Math.max(0, a) + Math.max(0, b);
	}

	@Override
	public String ensureParty()
	{
		if (partyService.isInParty())
		{
			return partyService.getPartyPassphrase();
		}
		final String passphrase = partyService.generatePassphrase();
		partyService.changeParty(passphrase);
		return passphrase;
	}

	@Override
	public void joinParty(String passphrase)
	{
		clientThread.invokeLater(() -> partyService.changeParty(passphrase));
	}

	@Override
	public void leaveParty()
	{
		clientThread.invokeLater(() -> partyService.changeParty(null));
	}

	@Override
	public int toaRaidLevel()
	{
		return toaRaidLevel;
	}

	@Override
	public String load(String key)
	{
		final String v = configManager.getConfiguration(ForgeBingoRaidFinderConfig.GROUP, key);
		return v == null ? "" : v;
	}

	@Override
	public void save(String key, String value)
	{
		if (value == null || value.isEmpty())
		{
			configManager.unsetConfiguration(ForgeBingoRaidFinderConfig.GROUP, key);
		}
		else
		{
			configManager.setConfiguration(ForgeBingoRaidFinderConfig.GROUP, key, value);
		}
	}

	private int[] bankItems()
	{
		if (!config.rememberBankItems())
		{
			return new int[0];
		}
		final String raw = configManager.getRSProfileConfiguration(ForgeBingoRaidFinderConfig.GROUP, KEY_BANK);
		if (raw == null || raw.isEmpty())
		{
			return new int[0];
		}
		return java.util.Arrays.stream(raw.split(",")).filter(x -> x.matches("[0-9]{1,6}")).mapToInt(Integer::parseInt).toArray();
	}

	/**
	 * When the bank is open, remember which requirement items are in it, for this
	 * account only. Nothing else from the bank is kept or sent.
	 */
	@Subscribe
	public void onItemContainerChanged(ItemContainerChanged event)
	{
		if (event.getContainerId() != InventoryID.BANK || !config.rememberBankItems())
		{
			return;
		}
		final java.util.Set<Integer> wanted = board.tagItemIds();
		if (wanted.isEmpty())
		{
			return;
		}
		final java.util.TreeSet<Integer> found = new java.util.TreeSet<>();
		for (Item item : event.getItemContainer().getItems())
		{
			if (item == null || item.getQuantity() <= 0)
			{
				continue;
			}
			final int id = itemManager.canonicalize(item.getId());
			if (wanted.contains(id))
			{
				found.add(id);
			}
		}
		final StringBuilder csv = new StringBuilder();
		for (int id : found)
		{
			csv.append(csv.length() == 0 ? "" : ",").append(id);
		}
		configManager.setRSProfileConfiguration(ForgeBingoRaidFinderConfig.GROUP, KEY_BANK, csv.toString());
	}

	// ---------------------------------------------------------------- Tile pings

	/** Hold the ping key and click a tile: everyone in the party sees it. */
	@Subscribe
	public void onMenuOptionClicked(MenuOptionClicked event)
	{
		if (!pingKeyDown || !config.pings() || !isInParty() || client.isMenuOpen() || partyService.getLocalMember() == null)
		{
			return;
		}
		final net.runelite.api.Tile tile = client.getTopLevelWorldView().getSelectedSceneTile();
		if (tile == null)
		{
			return;
		}
		event.consume();
		final com.forgebingo.raidfinder.ping.RpfTilePing ping = new com.forgebingo.raidfinder.ping.RpfTilePing(tile.getWorldLocation(),
			config.ownPingColor() && config.pingColor() != null ? config.pingColor().getRGB() | 0xFF000000 : 0);
		final long me = partyService.getLocalMember().getMemberId();
		ping.setMemberId(me);
		// Shown at once here; the copy the party server sends back is skipped.
		showPing(me, ping.getPoint(), ping.getRgb());
		partyService.send(ping);
	}

	/** When each member last pinged, and when a ping sound last played: guards against ping spam. */
	private final Map<Long, Long> lastPingAt = new java.util.concurrent.ConcurrentHashMap<>();
	private volatile long lastPingSoundAt;

	@Subscribe
	public void onRpfTilePing(com.forgebingo.raidfinder.ping.RpfTilePing event)
	{
		if (!config.pings() || isLocalPlayer(event.getMemberId()) || event.getPoint() == null)
		{
			return;
		}
		final long now = System.currentTimeMillis();
		final Long last = lastPingAt.put(event.getMemberId(), now);
		if (last != null && now - last < 250)
		{
			return;
		}
		clientThread.invoke(() ->
		{
			showPing(event.getMemberId(), event.getPoint(), event.getRgb());
			if (config.pingSound() && now - lastPingSoundAt > 400)
			{
				lastPingSoundAt = now;
				client.playSoundEffect(net.runelite.api.SoundEffectID.SMITH_ANVIL_TINK);
			}
		});
	}

	/** Shares this player's raid kill counts and personal bests with the party, when they change. */
	private void sendRaidStats()
	{
		final int size = Math.max(1, partyService.getMembers().size());
		// Not sharing: send nothing, which clears this player's line on everyone's cards.
		final boolean share = config.shareRaidStats();
		final Map<String, Integer> kc = !share ? new HashMap<>() : com.forgebingo.raidfinder.party.RaidStatKeys.killCounts(
			name -> configManager.getRSProfileConfiguration("killcount", name, Integer.class));
		final Map<String, Double> pb = !share ? new HashMap<>() : com.forgebingo.raidfinder.party.RaidStatKeys.personalBests(size,
			name -> configManager.getRSProfileConfiguration("personalbest", name, Double.class));
		final com.forgebingo.raidfinder.party.data.events.RpfRaidStats stats = new com.forgebingo.raidfinder.party.data.events.RpfRaidStats(kc, pb, size);
		if (lastSentStats != null && lastSentStats.getKc().equals(kc) && lastSentStats.getPb().equals(pb) && lastSentStats.getSize() == size)
		{
			return;
		}
		lastSentStats = stats;
		partyService.send(stats);
		if (partyService.getLocalMember() != null)
		{
			raidStats.put(partyService.getLocalMember().getMemberId(), stats);
			SwingUtilities.invokeLater(partyView::refreshTags);
		}
	}

	@Subscribe
	public void onRpfRaidStats(com.forgebingo.raidfinder.party.data.events.RpfRaidStats event)
	{
		raidStats.put(event.getMemberId(), event);
		SwingUtilities.invokeLater(partyView::refreshTags);
	}

	private void showPing(long memberId, net.runelite.api.coords.WorldPoint point, int rgb)
	{
		pingOverlay.add(point, rgb != 0 ? new java.awt.Color(rgb, false)
			: PING_COLORS[(int) Math.floorMod(memberId, (long) PING_COLORS.length)]);
	}

	/**
	 * Chambers of Xeric: the raid has started once the game says so. Only the game's own
	 * line counts, never a player typing the same words in chat.
	 */
	@Subscribe
	public void onChatMessage(ChatMessage event)
	{
		final net.runelite.api.ChatMessageType type = event.getType();
		if ((type == net.runelite.api.ChatMessageType.FRIENDSCHATNOTIFICATION || type == net.runelite.api.ChatMessageType.GAMEMESSAGE)
			&& COX_START.equals(Text.removeTags(event.getMessage())))
		{
			board.raidStarted("COX");
		}
	}

	/**
	 * Tombs of Amascut has no start message, so it has started once the player is in
	 * one of its rooms. Checked after every map load, in or out of a RuneLite party.
	 */
	@Subscribe
	public void onMapLoaded(GameStateChanged event)
	{
		if (event.getGameState() != GameState.LOGGED_IN || client.getLocalPlayer() == null)
		{
			return;
		}
		final boolean instance = client.getTopLevelWorldView().isInstance();
		final int region = instance
			? net.runelite.api.coords.WorldPoint.fromLocalInstance(client, client.getLocalPlayer().getLocalLocation()).getRegionID()
			: client.getLocalPlayer().getWorldLocation().getRegionID();
		inToa = TOA_REGIONS.contains(region);
		if (inToa)
		{
			board.raidStarted("TOA");
		}
		else if (instance && board.leadsRaid("TFA"))
		{
			// The Fractured Archive is too new to have a known start signal. Record where
			// its leaders go, so the in-game test can find the raid's map region.
			log.info("Raid Finder: TFA leader entered an instance, template region {}", region);
		}
	}

	@Override
	public void notifyPlayer(String message)
	{
		notifier.notify(message);
	}

	@Override
	public String partyPassphrase()
	{
		final String p = partyService.isInParty() ? partyService.getPartyPassphrase() : null;
		return p == null ? "" : p;
	}

	@Override
	public int partySize()
	{
		return Math.max(1, partyService.getMembers().size());
	}

	@Override
	public java.util.List<String> scoutedLayout()
	{
		return scoutedLayout;
	}

	/**
	 * RuneLite's own Chambers of Xeric plugin announces the layout when the player
	 * scouts a raid. Keep its combat and puzzle rooms, in the order they are met.
	 */
	@Subscribe
	public void onRaidScouted(RaidScouted event)
	{
		final Raid raid = event.getRaid();
		if (raid == null || raid.getLayout() == null)
		{
			return;
		}
		final java.util.List<String> rooms = new ArrayList<>();
		for (Room r : raid.getLayout().getRooms())
		{
			final RaidRoom room = raid.getRoom(r.getPosition());
			if (room != null && (room.getType() == RoomType.COMBAT || room.getType() == RoomType.PUZZLE)
				&& room != RaidRoom.UNKNOWN_COMBAT && room != RaidRoom.UNKNOWN_PUZZLE)
			{
				rooms.add(room.name().toLowerCase());
			}
		}
		scoutedLayout = Collections.unmodifiableList(rooms);
	}

	@Subscribe
	public void onRaidReset(RaidReset event)
	{
		scoutedLayout = Collections.emptyList();
	}

	private void applyItemIcon(JLabel label, int itemId)
	{
		itemManager.getImage(itemId).addTo(label);
		clientThread.invoke(() ->
		{
			final String name = itemManager.getItemComposition(itemId).getMembersName();
			SwingUtilities.invokeLater(() -> label.setToolTipText(name));
		});
	}

	// ---------------------------------------------------------------- Party sync

	public boolean isInParty()
	{
		return partyService.isInParty();
	}

	public boolean isLocalPlayer(long id)
	{
		return partyService.getLocalMember() != null && partyService.getLocalMember().getMemberId() == id;
	}

	@Subscribe
	public void onGameStateChanged(GameStateChanged c)
	{
		if (!isInParty())
		{
			return;
		}

		if (c.getGameState() == GameState.LOGIN_SCREEN)
		{
			lastLogout = Instant.now();
		}

		if (myPlayer == null)
		{
			myPlayer = new PartyPlayer(partyService.getLocalMember(), client, itemManager, clientThread);
			partyService.send(partyPlayerAsBatchedChange());
			return;
		}

		if (c.getGameState() == GameState.LOGGED_IN)
		{
			PartyMiscChange e = new PartyMiscChange(PartyMiscChange.PartyMisc.W, client.getWorld());
			if (myPlayer.getWorld() == e.getV())
			{
				return;
			}

			myPlayer.setWorld(e.getV());
			currentChange.getM().add(e);
		}

		if (c.getGameState() == GameState.LOGIN_SCREEN)
		{
			if (myPlayer.getWorld() == 0)
			{
				return;
			}

			myPlayer.setWorld(0);
			currentChange.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.W, 0));

			partyService.send(currentChange);
			currentChange = new RpfBatchedChange();
		}
	}

	@Subscribe
	public void onUserPart(final UserPart event)
	{
		raidStats.remove(event.getMemberId());
		final PartyPlayer removed = partyMembers.remove(event.getMemberId());
		if (removed != null)
		{
			SwingUtilities.invokeLater(() -> partyView.removePartyPlayer(removed));
		}
	}

	@Subscribe
	public void onUserSync(final UserSync event)
	{
		// Someone new: send the raid stats again on the next tick.
		clientThread.invoke(() -> lastSentStats = null);
		if (myPlayer != null)
		{
			final RpfBatchedChange c = partyPlayerAsBatchedChange();
			if (c.isValid())
			{
				partyService.send(c);
			}
			return;
		}

		clientThread.invoke(() ->
		{
			myPlayer = new PartyPlayer(partyService.getLocalMember(), client, itemManager, clientThread);
			final RpfBatchedChange c = partyPlayerAsBatchedChange();
			if (c.isValid())
			{
				partyService.send(c);
			}
		});
	}

	@Subscribe
	public void onPartyChanged(final PartyChanged event)
	{
		if (event.getPassphrase() != null && !event.getPassphrase().isEmpty())
		{
			save(KEY_LAST_PARTY, event.getPassphrase());
		}
		partyMembers.clear();
		raidStats.clear();
		clientThread.invoke(() -> lastSentStats = null);
		myPlayer = null;
		SwingUtilities.invokeLater(() ->
		{
			partyView.clearSidebar();
			partyView.renderSidebar();
		});

		updateNavButton();
		if (!isInParty())
		{
			board.partyEnded();
		}
		else
		{
			board.partyMoved(event.getPassphrase());
		}
	}

	@Subscribe
	public void onGameTick(final GameTick tick)
	{
		if (!isInParty() || client.getLocalPlayer() == null || partyService.getLocalMember() == null)
		{
			return;
		}

		// Raid kill counts and personal bests: checked every 30 seconds, sent when they change.
		if (lastSentStats == null || client.getTickCount() % 50 == 0)
		{
			sendRaidStats();
		}

		// To reduce server load we should only process changes every X ticks
		if (client.getTickCount() % messageFreq(partyService.getMembers().size()) != 0)
		{
			return;
		}

		// First time logging in, or they changed accounts so resend the entire player object
		if (myPlayer == null || !Objects.equals(client.getLocalPlayer().getName(), myPlayer.getUsername()))
		{
			myPlayer = new PartyPlayer(partyService.getLocalMember(), client, itemManager, clientThread);
			partyService.send(partyPlayerAsBatchedChange());
			return;
		}

		if (myPlayer.getPrayers() == null)
		{
			myPlayer.setPrayers(new Prayers(client));
			includeAvailableAndUnlockedPrayersInBatchedChange(currentChange);
		}
		else
		{
			final Collection<Prayer> available = new ArrayList<>();
			final Collection<Prayer> unlocked = new ArrayList<>();
			boolean change = false;
			for (final PrayerSprites p : PrayerSprites.values())
			{
				change = myPlayer.getPrayers().updatePrayerState(p, client) || change;

				// Store the data for this prayer regardless of if it changes since any update
				// will assume all prayers are not available & disabled
				final PrayerData data = myPlayer.getPrayers().getPrayerData().get(p.getPrayer());
				if (data.isAvailable())
				{
					available.add(p.getPrayer());
				}

				if (data.isUnlocked())
				{
					unlocked.add(p.getPrayer());
				}
			}

			// Send both arrays as bit-packed ints whenever any prayer has changed.
			if (change)
			{
				currentChange.setAp(RpfBatchedChange.pack(available));
				currentChange.setUp(RpfBatchedChange.pack(unlocked));
			}
		}

		if (myPlayer.getSpellbook() == -1)
		{
			updateSpellbook();
		}

		if (currentChange.isValid())
		{
			currentChange.setMemberId(partyService.getLocalMember().getMemberId()); // Add member ID before sending
			currentChange.removeDefaults();
			partyService.send(currentChange);

			currentChange = new RpfBatchedChange();
		}
	}

	@Subscribe
	public void onPartyData(final PartyData event)
	{
		final PartyPlayer partyPlayer = partyMembers.computeIfAbsent(event.getMemberId(), k -> new PartyPlayer());
		final PartyMember newData = partyService.getMemberById(event.getMemberId());
		if (newData == null)
		{
			return;
		}

		clientThread.invoke(() ->
		{
			final boolean breakingChange = partyPlayer.updateMemberInfo(newData, itemManager);
			handlePlayerDataUpdate(event.getMemberId(), breakingChange);
		});
	}

	private void handlePlayerDataUpdate(long memberId, boolean breakingBannerChange)
	{
		if (isLocalPlayer(memberId))
		{
			return;
		}

		final PartyPlayer player = partyMembers.get(memberId);
		if (player == null)
		{
			return;
		}

		SwingUtilities.invokeLater(() -> partyView.drawPlayerPanel(player, breakingBannerChange));
	}

	@Subscribe
	public void onVarbitChanged(final VarbitChanged event)
	{
		if (event.getVarbitId() == VarbitID.TOA_CLIENT_RAID_LEVEL)
		{
			toaRaidLevel = event.getValue();
		}
		if (event.getVarbitId() == VarbitID.RAIDS_CLIENT_INDUNGEON)
		{
			inCox = event.getValue() == 1;
		}
		if (event.getVarbitId() == VarbitID.TOB_CLIENT_PARTYSTATUS)
		{
			// Theatre of Blood: the raid has started once the party is inside.
			if (event.getValue() == TOB_INSIDE && lastTobStatus != TOB_INSIDE)
			{
				board.raidStarted("TOB");
			}
			lastTobStatus = event.getValue();
		}
		partySync(event);
	}

	private void partySync(final VarbitChanged event)
	{
		if (myPlayer == null || myPlayer.getStats() == null || !isInParty())
		{
			return;
		}

		// Cap at 1 so we only transmit when stamina changes states (active vs expires)
		final boolean staminaActive = client.getVarbitValue(VarbitID.STAMINA_DURATION) > 0;
		if (staminaActive != myPlayer.isStaminaActive())
		{
			myPlayer.setStaminaActive(staminaActive);
			currentChange.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.ST, staminaActive));
		}

		final int poison = client.getVarpValue(VarPlayerID.POISON);
		if (poison != myPlayer.getPoison())
		{
			myPlayer.setPoison(poison);
			currentChange.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.P, poison));
		}

		final int disease = client.getVarpValue(VarPlayerID.DISEASE);
		if (disease != myPlayer.getDisease())
		{
			myPlayer.setDisease(disease);
			currentChange.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.D, disease));
		}

		if (event.getVarbitId() == VarbitID.SPELLBOOK)
		{
			updateSpellbook();
		}
	}

	@Subscribe
	public void onRpfBatchedChange(RpfBatchedChange e)
	{
		if (isLocalPlayer(e.getMemberId()))
		{
			return;
		}
		final PartyMember member = partyService.getMemberById(e.getMemberId());
		if (member == null)
		{
			return;
		}

		// create new PartyPlayer for this member if they don't already exist
		final PartyPlayer player = partyMembers.computeIfAbsent(e.getMemberId(), k -> new PartyPlayer(member, itemManager));

		// Create placeholder prayer object
		if (player.getPrayers() == null && (e.getAp() != null || e.getUp() != null))
		{
			player.setPrayers(new Prayers());
		}

		clientThread.invoke(() ->
		{
			e.process(player, itemManager);
			SwingUtilities.invokeLater(() -> partyView.drawPlayerPanel(player, e.hasBreakingBannerChange()));
		});
	}

	@Subscribe
	public void onPartyMemberAvatar(PartyMemberAvatar e)
	{
		if (isLocalPlayer(e.getMemberId()) || partyMembers.get(e.getMemberId()) == null)
		{
			return;
		}

		final PartyPlayer player = partyMembers.get(e.getMemberId());
		player.setMember(partyService.getMemberById(e.getMemberId()));
		SwingUtilities.invokeLater(() ->
		{
			final PlayerPanel p = partyView.getPlayerPanelMap().get(e.getMemberId());
			if (p != null)
			{
				p.getBanner().refreshStats();
			}
		});
	}

	private void includeAvailableAndUnlockedPrayersInBatchedChange(final RpfBatchedChange change)
	{
		final Collection<Prayer> available = new ArrayList<>();
		final Collection<Prayer> unlocked = new ArrayList<>();
		for (final PrayerSprites p : PrayerSprites.values())
		{
			final PrayerData data = myPlayer.getPrayers().getPrayerData().get(p.getPrayer());
			if (data.isAvailable())
			{
				available.add(p.getPrayer());
			}

			if (data.isUnlocked())
			{
				unlocked.add(p.getPrayer());
			}
		}

		change.setAp(RpfBatchedChange.pack(available));
		change.setUp(RpfBatchedChange.pack(unlocked));
	}

	private RpfBatchedChange partyPlayerAsBatchedChange()
	{
		final RpfBatchedChange c = new RpfBatchedChange();
		if (myPlayer == null || partyService.getLocalMember() == null)
		{
			return c;
		}

		c.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.ST, myPlayer.isStaminaActive()));
		c.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.P, myPlayer.getPoison()));
		c.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.D, myPlayer.getDisease()));
		c.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.W, myPlayer.getWorld()));
		c.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.SP, myPlayer.getSpellbook()));

		if (myPlayer.getPrayers() != null)
		{
			includeAvailableAndUnlockedPrayersInBatchedChange(c);
		}

		c.setMemberId(partyService.getLocalMember().getMemberId()); // Add member ID before sending
		c.removeDefaults();

		return c;
	}

	@Schedule(period = 10, unit = ChronoUnit.SECONDS)
	public void checkIdle()
	{
		if (client.getGameState() != GameState.LOGIN_SCREEN)
		{
			return;
		}

		if (lastLogout != null && lastLogout.isBefore(Instant.now().minus(30, ChronoUnit.MINUTES))
			&& partyService.isInParty())
		{
			log.info("Leaving party due to inactivity");
			partyService.changeParty(null);
		}
	}

	private static int messageFreq(int partySize)
	{
		// introduce a tick delay for each member >6
		// Default the message frequency to every 2 ticks since this plugin sends a lot of data
		return Math.max(2, partySize - 6);
	}

	private void updateSpellbook()
	{
		int spellbook = client.getVarbitValue(VarbitID.SPELLBOOK);
		myPlayer.setSpellbook(spellbook);
		currentChange.getM().add(new PartyMiscChange(PartyMiscChange.PartyMisc.SP, spellbook));
	}
}
