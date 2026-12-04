package com.forgebingo.raidfinder.ui;

import com.forgebingo.raidfinder.core.Models.Catalog;
import com.forgebingo.raidfinder.core.Models.Invocation;
import com.forgebingo.raidfinder.core.Models.Room;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.IntConsumer;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** The raid-specific parts of a listing: a Chambers room layout and the Tombs invocation grid. */
final class RaidWidgets
{
	static final Color COMBAT = new Color(0xFF, 0x6A, 0x5A);
	static final Color PUZZLE = new Color(0x5F, 0xC8, 0xFF);
	static final Color GOLD = new Color(0xF2, 0xB2, 0x33);
	static final Color UNLIT = new Color(0x1C, 0x18, 0x13);

	private RaidWidgets()
	{
	}

	static Room room(Catalog catalog, String id)
	{
		if (catalog != null)
		{
			for (Room r : catalog.rooms)
			{
				if (r.id.equals(id))
				{
					return r;
				}
			}
		}
		return null;
	}

	static Color roomColor(Room r)
	{
		return r != null && "puzzle".equals(r.kind) ? PUZZLE : COMBAT;
	}

	/**
	 * The rooms of a Chambers raid in the order they are met, ending at Olm.
	 * With onClick set, clicking a room reports its position (to remove it).
	 */
	static JPanel layoutChain(List<String> roomIds, Catalog catalog, IntConsumer onClick)
	{
		final JPanel p = new JPanel(new WrapLayout(2, 2, Widgets.INNER_WIDTH))
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		p.setOpaque(false);
		p.addComponentListener(new java.awt.event.ComponentAdapter()
		{
			private int lastWidth = -1;

			@Override
			public void componentResized(java.awt.event.ComponentEvent e)
			{
				if (p.getWidth() != lastWidth)
				{
					lastWidth = p.getWidth();
					p.revalidate();
				}
			}
		});
		for (int i = 0; i < roomIds.size(); i++)
		{
			final Room r = room(catalog, roomIds.get(i));
			final int index = i;
			p.add(new RoomTile((i + 1) + ". " + (r == null ? roomIds.get(i) : r.label), roomColor(r),
				onClick == null ? null : () -> onClick.accept(index)));
		}
		p.add(new RoomTile("Olm", Rs.YELLOW, null));
		return p;
	}

	/** One room in a layout chain. */
	private static class RoomTile extends JComponent
	{
		private final String text;
		private final Color color;
		private boolean hover;

		RoomTile(String text, Color color, Runnable onClick)
		{
			this.text = text;
			this.color = color;
			if (onClick != null)
			{
				setToolTipText("Click to remove");
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				addMouseListener(new MouseAdapter()
				{
					@Override
					public void mousePressed(MouseEvent e)
					{
						onClick.run();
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
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(getFontMetrics(Rs.small()).stringWidth(text) + 9, 17);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			g.setColor(hover ? Rs.LIST_HOVER : Rs.FIELD);
			g.fillRect(0, 0, getWidth(), getHeight());
			Rs.bevel(g, 0, 0, getWidth(), getHeight(), Rs.FRAME_DARK, Rs.FRAME_LIGHT);
			Rs.text(g, text, Rs.small(), hover ? Rs.WHITE : color, 4, 0, getWidth() - 6, getHeight() - 1, SwingConstants.LEFT);
		}
	}

	/** A button per room, for building a layout. */
	static JPanel roomPalette(Catalog catalog, Consumer<String> onPick)
	{
		final JPanel p = new JPanel(new GridLayout(0, 3, 2, 2));
		p.setOpaque(false);
		for (Room r : catalog.rooms)
		{
			final Rs.Button b = new Rs.Button(r.label).color(roomColor(r)).font(Rs.small());
			b.setToolTipText("Add " + r.label + ("puzzle".equals(r.kind) ? " (puzzle)" : " (combat)"));
			b.addActionListener(e -> onPick.accept(r.id));
			p.add(b);
		}
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
		return p;
	}

	/** The raid level as a bar, marked where Normal (150) and Expert (300) begin. */
	static class LevelBar extends JComponent
	{
		private final int level;

		LevelBar(int level)
		{
			this.level = level;
			setToolTipText("Entry below 150, Normal from 150, Expert from 300");
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(10, 12);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, 12);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			final int w = getWidth();
			final int h = getHeight() - 3;
			g.setColor(Rs.FRAME_DARK);
			g.fillRect(0, 0, w, h);
			final int fill = Math.min(w - 2, Math.round((w - 2) * Math.min(level, 600) / 600f));
			g.setColor(new Color(0xC8, 0x2A, 0x2A));
			g.fillRect(1, 1, fill, h - 2);
			g.setColor(new Color(0xE8, 0x5A, 0x4A));
			g.fillRect(1, 1, fill, 2);
			g.setColor(Rs.FRAME_DARK);
			g.drawLine(1 + (w - 2) / 4, 0, 1 + (w - 2) / 4, h);
			g.drawLine(1 + (w - 2) / 2, 0, 1 + (w - 2) / 2, h);
			Rs.bevel(g, 0, 0, w, h, Rs.FRAME_DARK, Rs.FRAME_LIGHT);
		}
	}

	/**
	 * Every invocation as a tile with its symbol and name, lit gold when on, the
	 * way the game's own invocation screen shows them. With onClick set the tiles
	 * can be clicked.
	 */
	static JPanel invocationGrid(Catalog catalog, Collection<String> on, Consumer<Invocation> onClick)
	{
		final JPanel p = new JPanel(new GridLayout(0, 2, 0, 0));
		p.setOpaque(false);
		for (Invocation i : catalog.invocations)
		{
			p.add(new InvocationTile(i, on.contains(i.id), onClick));
		}
		p.setMaximumSize(new Dimension(Integer.MAX_VALUE, p.getPreferredSize().height));
		return p;
	}

	private static class InvocationTile extends JComponent
	{
		private final Invocation inv;
		private final boolean on;
		private boolean hover;

		InvocationTile(Invocation inv, boolean on, Consumer<Invocation> onClick)
		{
			this.inv = inv;
			this.on = on;
			setName("inv:" + inv.id);
			setToolTipText(inv.label + " (+" + inv.level + " raid level) - " + (on ? "on" : "off"));
			if (onClick != null)
			{
				setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				addMouseListener(new MouseAdapter()
				{
					@Override
					public void mousePressed(MouseEvent e)
					{
						onClick.accept(inv);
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
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(90, 42);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			final int w = getWidth();
			if (hover)
			{
				g.setColor(Rs.LIST_HOVER);
				g.fillRect(1, 1, w - 2, getHeight() - 2);
			}
			final Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
			g2.setColor(on ? GOLD : UNLIT);
			icon(g2, inv.group, w / 2, 14);
			g2.dispose();
			final FontMetrics fm = g.getFontMetrics(Rs.small());
			Rs.text(g, inv.label, Rs.small(), on ? GOLD : Rs.GREY, 1, 26, w - 2, fm.getHeight(), SwingConstants.CENTER);
		}
	}

	/** A simple line symbol for each family of invocations, drawn around (cx, cy). */
	private static void icon(Graphics2D g, String group, int cx, int cy)
	{
		switch (group == null ? "" : group)
		{
			case "attempts": // skull
				g.drawOval(cx - 8, cy - 10, 16, 14);
				g.drawRect(cx - 4, cy + 4, 8, 5);
				g.fillOval(cx - 5, cy - 5, 4, 4);
				g.fillOval(cx + 1, cy - 5, 4, 4);
				g.drawLine(cx, cy + 5, cx, cy + 8);
				break;
			case "time": // clock
				g.drawOval(cx - 10, cy - 10, 20, 20);
				g.drawLine(cx, cy, cx, cy - 6);
				g.drawLine(cx, cy, cx + 5, cy + 2);
				break;
			case "help": // offering bowl
				g.drawArc(cx - 10, cy - 8, 20, 16, 180, 180);
				g.drawLine(cx - 10, cy, cx + 10, cy);
				g.drawLine(cx - 4, cy + 9, cx + 4, cy + 9);
				g.drawLine(cx, cy - 9, cx - 3, cy - 5);
				g.drawLine(cx, cy - 9, cx + 3, cy - 5);
				g.drawLine(cx - 3, cy - 5, cx + 3, cy - 5);
				break;
			case "walk": // pillar with a mark
				pillar(g, cx, cy);
				g.drawLine(cx, cy - 4, cx, cy + 1);
				g.fillOval(cx - 1, cy + 3, 3, 3);
				break;
			case "paths": // crossed pillar
				pillar(g, cx, cy);
				g.drawLine(cx - 3, cy - 3, cx + 3, cy + 3);
				g.drawLine(cx + 3, cy - 3, cx - 3, cy + 3);
				break;
			case "prayer": // four-pointed star
				g.drawPolygon(new int[]{cx, cx + 3, cx + 10, cx + 3, cx, cx - 3, cx - 10, cx - 3},
					new int[]{cy - 10, cy - 3, cy, cy + 3, cy + 10, cy + 3, cy, cy - 3}, 8);
				break;
			case "restoration": // flask
				g.drawLine(cx - 3, cy - 10, cx + 3, cy - 10);
				g.drawLine(cx - 2, cy - 10, cx - 2, cy - 4);
				g.drawLine(cx + 2, cy - 10, cx + 2, cy - 4);
				g.drawLine(cx - 2, cy - 4, cx - 8, cy + 9);
				g.drawLine(cx + 2, cy - 4, cx + 8, cy + 9);
				g.drawLine(cx - 8, cy + 9, cx + 8, cy + 9);
				g.drawLine(cx - 5, cy + 3, cx + 5, cy + 3);
				break;
			case "kephri": // scarab
				g.drawOval(cx - 6, cy - 8, 12, 17);
				g.drawLine(cx, cy - 4, cx, cy + 9);
				g.drawLine(cx - 6, cy - 3, cx - 10, cy - 7);
				g.drawLine(cx + 6, cy - 3, cx + 10, cy - 7);
				g.drawLine(cx - 6, cy + 3, cx - 10, cy + 6);
				g.drawLine(cx + 6, cy + 3, cx + 10, cy + 6);
				break;
			case "zebak": // jaws
				g.drawPolyline(new int[]{cx - 10, cx - 6, cx - 2, cx + 2, cx + 6, cx + 10},
					new int[]{cy - 6, cy - 1, cy - 6, cy - 1, cy - 6, cy - 1}, 6);
				g.drawPolyline(new int[]{cx - 10, cx - 6, cx - 2, cx + 2, cx + 6, cx + 10},
					new int[]{cy + 2, cy + 7, cy + 2, cy + 7, cy + 2, cy + 7}, 6);
				break;
			case "akkha": // diamond with a core
				g.drawPolygon(new int[]{cx, cx + 9, cx, cx - 9}, new int[]{cy - 10, cy, cy + 10, cy}, 4);
				g.fillOval(cx - 2, cy - 2, 5, 5);
				break;
			case "baba": // boulder
				g.drawOval(cx - 10, cy - 9, 20, 19);
				g.drawLine(cx - 4, cy - 4, cx - 1, cy - 1);
				g.drawLine(cx + 2, cy + 3, cx + 5, cy + 1);
				g.drawLine(cx - 5, cy + 4, cx - 3, cy + 5);
				break;
			default: // obelisk
				g.drawPolygon(new int[]{cx, cx + 5, cx + 7, cx - 7, cx - 5}, new int[]{cy - 11, cy - 6, cy + 9, cy + 9, cy - 6}, 5);
				g.drawLine(cx - 3, cy, cx + 3, cy);
				break;
		}
	}

	private static void pillar(Graphics2D g, int cx, int cy)
	{
		g.drawLine(cx - 9, cy - 10, cx + 9, cy - 10);
		g.drawLine(cx - 9, cy + 9, cx + 9, cy + 9);
		g.drawLine(cx - 6, cy - 10, cx - 6, cy + 9);
		g.drawLine(cx + 6, cy - 10, cx + 6, cy + 9);
	}
}
