package com.forgebingo.raidfinder;

import com.google.gson.Gson;
import com.forgebingo.raidfinder.board.BoardController;
import com.forgebingo.raidfinder.board.GameBridge;
import com.forgebingo.raidfinder.core.BoardApi;
import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.ui.BoardPanel;
import com.forgebingo.raidfinder.ui.FinderPanel;
import com.forgebingo.raidfinder.ui.ItemIcons;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import net.runelite.client.ui.laf.RuneLiteLAF;
import okhttp3.OkHttpClient;

/**
 * Opens the side panel on its own, talking to the test server with a made-up
 * player, so the board can be tried without the game client.
 *
 *   gradlew preview --args="Leader"            a window for a player called Leader
 *   gradlew preview --args="Alice shot.png 12" same, but save a picture after 12 seconds and exit
 *
 * Run two at once (different names) to play both sides. The Party tab is empty
 * here because member cards need the game client.
 */
public class PanelPreview
{
	public static void main(String[] args) throws Exception
	{
		final String name = args.length > 0 ? args[0] : "Leader";
		final String shot = args.length > 1 ? args[1] : null;
		final int shotAfter = args.length > 2 ? Integer.parseInt(args[2]) : 8;
		final String script = args.length > 3 ? args[3] : "";

		RuneLiteLAF.setup();
		final boolean maxed = !name.equals("Bob");
		final Gear gear = maxed
			? new Gear(new int[]{26382, 21295, 19553, 22325, 26384, 22322, -1, 26386, -1, 22981, 13239, -1, 28307, -1},
				new int[]{20997, 26374, 27275, 12695, 12695, 3024, 3024, 6685, 6685, 6685, 13441, 13441})
			: new Gear(new int[]{10828, 6570, 6585, 4151, 10551, 12954, -1, 1079, -1, 7462, 3105, -1, 6737, -1},
				new int[]{12926, 3024, 6685, 385, 385, 385});
		if (!maxed)
		{
			gear.bank = new int[]{22325};
		}

		final BoardApi api = new BoardApi(new OkHttpClient(), new Gson());
		api.configure(System.getProperty("rpf.server", "http://127.0.0.1:8787/"), "preview-token-for-" + name.toLowerCase() + "-0000");
		final String[] party = {null};
		final Map<String, String> saved = new HashMap<>();
		final GameBridge game = new GameBridge()
		{
			@Override
			public void snapshot(Consumer<Snapshot> out)
			{
				final Snapshot s = new Snapshot();
				s.loggedIn = true;
				s.name = name;
				s.world = 416;
				s.gear = gear;
				out.accept(s);
			}

			@Override
			public void killCounts(String who, Consumer<Map<String, Integer>> out)
			{
				final Map<String, Integer> kc = new HashMap<>();
				kc.put("COX", !who.equals("Bob") ? 310 : 12);
				kc.put("TOB", !who.equals("Bob") ? 64 : 3);
				kc.put("TOA", !who.equals("Bob") ? 140 : 30);
				kc.put("TFA", !who.equals("Bob") ? 9 : 0);
				out.accept(kc);
			}

			@Override
			public String ensureParty()
			{
				if (party[0] == null)
				{
					party[0] = "preview-party-" + name.toLowerCase();
				}
				return party[0];
			}

			@Override
			public void joinParty(String passphrase)
			{
				party[0] = passphrase;
				System.out.println(name + " joined party " + passphrase);
			}

			@Override
			public void leaveParty()
			{
				party[0] = null;
			}

			@Override
			public java.util.List<String> scoutedLayout()
			{
				return java.util.Arrays.asList("vasa", "tekton", "vespula", "crabs", "tightrope", "muttadiles");
			}

			@Override
			public int toaRaidLevel()
			{
				return 250;
			}

			@Override
			public String load(String key)
			{
				if (name.equals("Rex") && key.equals("lastListing") && !saved.containsKey(key))
				{
					// A listing left over from before a restart.
					return "{\"raid\":\"TOB\",\"mode\":\"Hard Mode\",\"size\":4,\"world\":303,\"tags\":[\"scythe\",\"experienced\"],"
						+ "\"layout\":[],\"invocations\":[],\"roles\":[\"mage\",\"mfrz\"]}";
				}
				if (name.equals("Hal") && key.equals("lastByRaid") && !saved.containsKey(key))
				{
					// Hal last posted an Expert Tombs raid.
					return "{\"TOA\":{\"raid\":\"TOA\",\"mode\":\"Expert\",\"size\":3,\"world\":303,\"tags\":[\"shadow\",\"ffa\"],"
						+ "\"layout\":[],\"roles\":[],\"invocations\":[\"hardcore_run\",\"sprint_for_it\",\"no_help_needed\",\"walk_the_path\","
						+ "\"pathmaster\",\"quiet_prayers\",\"deadly_prayers\",\"on_a_diet\",\"overly_draining\",\"double_trouble\"]}}";
				}
				return saved.getOrDefault(key, "");
			}

			@Override
			public void save(String key, String value)
			{
				saved.put(key, value == null ? "" : value);
			}

			@Override
			public void notifyPlayer(String message)
			{
				System.out.println("NOTIFY " + name + ": " + message);
			}

			@Override
			public String partyPassphrase()
			{
				return party[0] == null ? "" : party[0];
			}

			@Override
			public int partySize()
			{
				return 1;
			}
		};

		final ItemIcons icons = (label, id) ->
		{
			final BufferedImage img = new BufferedImage(30, 28, BufferedImage.TYPE_INT_ARGB);
			final Graphics2D g = img.createGraphics();
			g.setColor(Color.getHSBColor((id % 97) / 97f, 0.55f, 0.75f));
			g.fillRoundRect(2, 2, 26, 24, 6, 6);
			g.dispose();
			label.setIcon(new ImageIcon(img));
			label.setToolTipText("Item " + id);
		};

		SwingUtilities.invokeAndWait(() ->
		{
			final BoardController board = new BoardController(api, game, SwingUtilities::invokeLater);
			final BoardPanel boardPanel = new BoardPanel(board, icons, () -> board.setOptedIn(true));
			final com.forgebingo.raidfinder.ui.PartyView[] pvRef = new com.forgebingo.raidfinder.ui.PartyView[1];
			final com.forgebingo.raidfinder.ui.PartyControls controls = new com.forgebingo.raidfinder.ui.PartyControls()
			{
				public boolean inParty()
				{
					return party[0] != null;
				}

				public String passphrase()
				{
					return party[0] == null ? "" : party[0];
				}

				public String lastPassphrase()
				{
					return name.equals("Gus") ? "olm-bane-quiet-tide" : "";
				}

				public void create()
				{
					party[0] = "brave-xeric-silver-moon";
					pvRef[0].updateParty();
				}

				public void join(String passphrase)
				{
					party[0] = passphrase;
					pvRef[0].updateParty();
				}

				public void leave()
				{
					board.leaveParty();
					pvRef[0].updateParty();
				}

				public String pingHint()
				{
					return "Ping a tile: hold Alt and click it";
				}
			};
			final com.forgebingo.raidfinder.ui.PartyView partyView = new com.forgebingo.raidfinder.ui.PartyView(HashMap::new, controls, board::state, new com.forgebingo.raidfinder.party.PartyCardSettings()
			{
				public boolean autoExpandMembers()
				{
					return false;
				}

				public boolean displayVirtualLevels()
				{
					return true;
				}

				public boolean displayPlayerWorlds()
				{
					return true;
				}
			}, null, null);
			pvRef[0] = partyView;
			final FinderPanel panel = new FinderPanel(boardPanel, partyView, () -> { }, () -> { });
			board.onChange(boardPanel::render);
			board.onJoined(() ->
			{
				partyView.updateParty();
				panel.showParty();
			});
			board.setVisible(true);
			if (!script.contains("optin"))
			{
				board.setOptedIn(true);
			}

			final JFrame frame = new JFrame("ForgeBingo Raid Finder - " + name);
			frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
			panel.setPreferredSize(new Dimension(225, 640));
			final javax.swing.JPanel holder = new javax.swing.JPanel(new java.awt.BorderLayout());
			holder.add(panel, java.awt.BorderLayout.WEST);
			frame.setContentPane(holder);
			frame.pack();
			frame.setLocationByPlatform(true);
			frame.setVisible(true);

			new Timer(2000, e -> board.tick()).start();
			board.tick();

			// Scripted steps for automatic pictures: "post", "apply", "accept", "join", "gear".
			if (script.contains("post"))
			{
				final java.util.List<String> none = java.util.Collections.emptyList();
				if (script.contains("postcox"))
				{
					once(1500, () -> post(board, "COX", "Normal", 3, 420, java.util.Arrays.asList("tbow", "kc100", "splits"), java.util.Arrays.asList("vasa", "tekton", "vespula", "crabs", "tightrope", "muttadiles"), none, none));
				}
				else if (script.contains("posttoa"))
				{
					once(1500, () -> post(board, "TOA", "", 4, 303, java.util.Arrays.asList("shadow", "fang", "kc50", "ffa"), none,
						java.util.Arrays.asList("hardcore_run", "sprint_for_it", "no_help_needed", "walk_the_path", "pathmaster",
							"quiet_prayers", "deadly_prayers", "on_a_diet", "overly_draining", "lively_larvae", "more_overlords",
							"blowing_mud", "medic", "aerial_assault", "not_just_a_head", "arterial_spray", "blood_thinners",
							"upset_stomach", "double_trouble", "keep_back", "stay_vigilant", "mind_the_gap", "jungle_japes",
							"ancient_haste", "acceleration", "penetration", "overclocked"), none));
				}
				else
				{
					once(1500, () -> post(board, "TOB", "Normal", 5, 0, java.util.Arrays.asList("scythe", "bandos", "ayak", "kc50", "ffa", "learners"), none, none, java.util.Arrays.asList("mage", "ranger", "mfrz")));
				}
			}
			if (script.contains("apply"))
			{
				once(3000, () -> board.state().listings.forEach(l ->
				{
					// Bob asks for Mage; everyone else takes the first open role.
					final String role = l.roles.isEmpty() ? null : name.equals("Bob") ? "mage" : l.roles.get(l.roles.size() - 1);
					board.apply(l, role);
				}));
			}
			if (script.contains("accept"))
			{
				once(18000, () -> new java.util.ArrayList<>(board.state().applicants).stream()
					.filter(a -> !a.name.equals("Bob")).forEach(a -> board.decide(a, true)));
			}
			if (script.contains("form"))
			{
				once(3000, () -> click(panel, "Make party"));
			}
			if (script.contains("formcox"))
			{
				once(3500, () ->
				{
					for (int i = 0; i < 3; i++)
					{
						press(panel, "raid");
					}
					click(panel, "Use scouted");
				});
			}
			if (script.contains("formtoa"))
			{
				once(3500, () ->
				{
					press(panel, "raid");
					click(panel, "tab:invocations");
					for (String id : new String[]{"softcore_run", "hardcore_run", "jog_for_it", "need_less_help", "walk_the_path", "pathfinder", "insanity", "deadly_prayers"})
					{
						press(panel, "inv:" + id);
					}
				});
			}
			if (script.contains("mine"))
			{
				once(4000, () -> click(panel, "My party"));
			}
			if (script.contains("open"))
			{
				once(6000, () -> press(panel, "row:Leader"));
			}
			if (script.contains("appl"))
			{
				once((shotAfter - 1) * 1000, () -> press(panel, "applicant:Bob"));
			}
			if (script.contains("join"))
			{
				once(30000, () -> click(panel, "Join party"));
			}
			if (script.contains("presets"))
			{
				once(2500, () ->
				{
					final java.util.List<String> none = java.util.Collections.emptyList();
					final com.forgebingo.raidfinder.core.Models.Post a = new com.forgebingo.raidfinder.core.Models.Post();
					a.raid = "TOA"; a.mode = "Expert"; a.size = 4; a.world = 303; a.tags = java.util.Arrays.asList("shadow", "fang");
					a.invocations = java.util.Arrays.asList("hardcore_run", "sprint_for_it", "no_help_needed", "walk_the_path", "pathmaster",
						"quiet_prayers", "deadly_prayers", "on_a_diet", "overly_draining", "double_trouble", "keep_back", "stay_vigilant");
					board.savePreset("Expert trio", a);
					final com.forgebingo.raidfinder.core.Models.Post b = new com.forgebingo.raidfinder.core.Models.Post();
					b.raid = "TOB"; b.mode = "Hard Mode"; b.size = 4; b.world = 416; b.tags = java.util.Arrays.asList("scythe", "experienced");
					b.roles = java.util.Arrays.asList("mage", "ranger", "mfrz");
					board.savePreset("HM 4s", b);
					final com.forgebingo.raidfinder.core.Models.Post c = new com.forgebingo.raidfinder.core.Models.Post();
					c.raid = "TOA"; c.mode = "Normal"; c.size = 5; c.world = 416; c.tags = java.util.Arrays.asList("learners");
					c.invocations = java.util.Arrays.asList("walk_the_path", "pathseeker", "need_some_help", "try_again", "walk_for_it", "lively_larvae", "jungle_japes", "blood_thinners", "not_just_a_head");
					board.savePreset("Learner 150", c);
					click(panel, "Make party");
					click(panel, "presets");
				});
			}
			if (script.contains("loadpreset"))
			{
				once(4000, () ->
				{
					press(panel, "preset:Expert trio");
					click(panel, "tab:invocations");
				});
			}
			if (script.contains("lasttoa"))
			{
				once(4000, () ->
				{
					press(panel, "raid");
					click(panel, "tab:invocations");
				});
			}
			if (script.contains("hideleader"))
			{
				once(7000, () -> press(panel, "hide-leader"));
			}
			if (script.contains("regionus"))
			{
				once(5000, () -> press(panel, "region"));
			}
			if (script.contains("partytab"))
			{
				once(4000, panel::showParty);
			}
			if (script.contains("makeparty"))
			{
				once(4500, () -> click(panel, "party-create"));
			}
			if (script.contains("members"))
			{
				once(5000, () -> click(panel, "tab:members"));
			}
			if (script.contains("invtab"))
			{
				once(7000, () -> click(panel, "tab:invocations"));
			}
			if (script.contains("needstab"))
			{
				once(4500, () -> click(panel, "tab:needs"));
			}
			if (script.contains("kick"))
			{
				once(48000, () -> click(panel, "remove:Alice"));
			}
			if (script.contains("midshot") && shot != null)
			{
				once(46000, () -> save(panel, shot.replace(".png", "-mid.png")));
			}
			if (script.contains("seen"))
			{
				once(1000, () -> click(panel, "whats-new-ok"));
			}
			if (script.contains("learning"))
			{
				once(3000, () -> press(panel, "learning"));
			}
			if (script.contains("alerts"))
			{
				once(4000, () -> press(panel, "alerts"));
				once(4500, () -> press(panel, "alert-raid"));
				once(5000, () -> press(panel, "alert-raid"));
				once(5500, () -> press(panel, "alert-role"));
			}
			if (script.contains("addalert"))
			{
				once(6000, () -> click(panel, "alert-add"));
			}
			if (script.contains("gear"))
			{
				once((shotAfter - 1) * 1000, () -> press(panel, "gear"));
			}

			if (shot != null)
			{
				once(shotAfter * 1000, () ->
				{
					save(panel, shot);
					System.exit(0);
				});
			}
		});
	}

	/** Presses the first component with this name, the way a mouse click would. */
	private static void post(BoardController board, String raid, String mode, int size, int world, java.util.List<String> tags,
		java.util.List<String> layout, java.util.List<String> invocations, java.util.List<String> roles)
	{
		final com.forgebingo.raidfinder.core.Models.Post p = new com.forgebingo.raidfinder.core.Models.Post();
		p.raid = raid;
		p.mode = mode;
		p.size = size;
		p.world = world;
		p.tags = tags;
		p.layout = layout;
		p.invocations = invocations;
		p.roles = roles;
		board.post(p);
	}

	private static boolean press(java.awt.Container root, String text)
	{
		for (java.awt.Component c : root.getComponents())
		{
			if (text.equals(c.getName()))
			{
				final java.awt.event.MouseEvent e = new java.awt.event.MouseEvent(c, java.awt.event.MouseEvent.MOUSE_PRESSED,
					System.currentTimeMillis(), 0, 1, 1, 1, false, java.awt.event.MouseEvent.BUTTON1);
				for (java.awt.event.MouseListener l : c.getMouseListeners())
				{
					l.mousePressed(e);
				}
				return true;
			}
			if (c instanceof java.awt.Container && press((java.awt.Container) c, text))
			{
				return true;
			}
		}
		return false;
	}

	private static boolean click(java.awt.Container root, String text)
	{
		for (java.awt.Component c : root.getComponents())
		{
			if (c instanceof javax.swing.JButton && (text.equals(((javax.swing.JButton) c).getText()) || text.equals(c.getName())))
			{
				((javax.swing.JButton) c).doClick();
				return true;
			}
			if (c instanceof java.awt.Container && click((java.awt.Container) c, text))
			{
				return true;
			}
		}
		return false;
	}

	private static void save(javax.swing.JComponent panel, String file)
	{
		try
		{
			final BufferedImage img = new BufferedImage(panel.getWidth(), panel.getHeight(), BufferedImage.TYPE_INT_RGB);
			final Graphics2D g = img.createGraphics();
			panel.paint(g);
			g.dispose();
			ImageIO.write(img, "png", new File(file));
			System.out.println("saved " + file);
		}
		catch (Exception ex)
		{
			ex.printStackTrace();
		}
	}

	private static void once(int delayMs, Runnable r)
	{
		final Timer t = new Timer(delayMs, e -> r.run());
		t.setRepeats(false);
		t.start();
	}
}
