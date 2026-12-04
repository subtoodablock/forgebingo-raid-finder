package com.forgebingo.raidfinder.ui;

import com.forgebingo.raidfinder.core.Models.Gear;
import com.forgebingo.raidfinder.core.Models.Tag;
import com.forgebingo.raidfinder.core.TagChecker;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.util.List;
import java.util.function.Function;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

/** Small shared pieces of the board screen: tag chips and item grids. */
final class Widgets
{
	static final int INNER_WIDTH = 195;
	static final Color MET = new Color(0x2E, 0x8B, 0x57);
	static final Color MISSING = new Color(0xA3, 0x3A, 0x3A);
	static final Color NEUTRAL = ColorScheme.MEDIUM_GRAY_COLOR;

	private Widgets()
	{
	}

	/**
	 * A wrapping row of tag chips. When gear is given each chip is coloured by
	 * whether that gear meets the tag; with no gear every chip is neutral.
	 */
	static JPanel chips(List<String> tagIds, Function<String, Tag> lookup, Gear gear, int kc)
	{
		final JPanel p = new JPanel(new WrapLayout(3, 3, INNER_WIDTH))
		{
			@Override
			public Dimension getMaximumSize()
			{
				return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
			}
		};
		p.setOpaque(false);
		// The number of rows depends on the width, which is only known after the first layout.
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
		for (String id : tagIds)
		{
			final Tag tag = lookup.apply(id);
			final String label = tag == null ? id : tag.label;
			final TagChecker.Result r = gear == null ? TagChecker.Result.UNCHECKED : TagChecker.check(tag, gear, kc);
			p.add(chip(label, r));
		}
		return p;
	}

	static JLabel chip(String label, TagChecker.Result result)
	{
		final JLabel chip = new JLabel(label);
		if (result != TagChecker.Result.UNCHECKED)
		{
			chip.setIcon(new MarkIcon(TagChecker.isMet(result)));
			chip.setIconTextGap(3);
		}
		chip.setFont(FontManager.getRunescapeSmallFont());
		chip.setForeground(Color.WHITE);
		chip.setOpaque(true);
		chip.setBackground(TagChecker.isMet(result) ? MET : result == TagChecker.Result.MISSING ? MISSING : NEUTRAL);
		chip.setBorder(new EmptyBorder(1, 5, 2, 5));
		chip.setToolTipText(result == TagChecker.Result.BANKED ? "In the bank" : result == TagChecker.Result.MET ? "Has it"
			: result == TagChecker.Result.MISSING ? "Not worn or carried" : null);
		chip.setName("chip:" + label);
		return chip;
	}

	/** Worn items then inventory, as two small picture grids. */
	static JPanel gear(Gear gear, ItemIcons icons)
	{
		final JPanel p = new JPanel();
		p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
		p.setOpaque(false);
		if (gear == null)
		{
			return p;
		}
		addGrid(p, "Worn", gear.worn, icons);
		addGrid(p, "Inventory", gear.inv, icons);
		return p;
	}

	private static void addGrid(JPanel parent, String title, int[] ids, ItemIcons icons)
	{
		final JPanel grid = new JPanel(new GridLayout(0, 5, 1, 1));
		grid.setOpaque(false);
		int shown = 0;
		if (ids != null)
		{
			for (int id : ids)
			{
				if (id <= 0)
				{
					continue;
				}
				final JLabel cell = new JLabel();
				cell.setHorizontalAlignment(SwingConstants.CENTER);
				cell.setPreferredSize(new Dimension(36, 32));
				cell.setOpaque(true);
				cell.setBackground(Rs.FIELD);
				icons.apply(cell, id);
				grid.add(cell);
				shown++;
			}
		}
		if (shown == 0)
		{
			return;
		}
		final JLabel head = small(title, Rs.ORANGE);
		head.setBorder(BorderFactory.createEmptyBorder(4, 0, 2, 0));
		head.setAlignmentX(0f);
		grid.setAlignmentX(0f);
		parent.add(head);
		parent.add(grid);
	}

	static JLabel small(String text, Color color)
	{
		final JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeSmallFont());
		l.setForeground(color);
		return l;
	}

	static JLabel bold(String text)
	{
		final JLabel l = new JLabel(text);
		l.setFont(FontManager.getRunescapeBoldFont());
		l.setForeground(Color.WHITE);
		return l;
	}

	static String raidName(String raid)
	{
		if (raid == null)
		{
			return "";
		}
		switch (raid)
		{
			case "COX":
				return "CoX";
			case "TOB":
				return "ToB";
			case "TOA":
				return "ToA";
			default:
				return raid;
		}
	}
}
