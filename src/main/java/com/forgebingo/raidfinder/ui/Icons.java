package com.forgebingo.raidfinder.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/** Small drawn icons: a crown for the party leader and a badge for each role. */
public final class Icons
{
	private Icons()
	{
	}

	/** A gold crown, 13 by 11. */
	public static Icon crown()
	{
		return new Drawn(13, 11)
		{
			@Override
			void draw(Graphics2D g, int x, int y)
			{
				final int[] xs = {x + 1, x + 1, x + 4, x + 6, x + 8, x + 11, x + 11};
				final int[] ys = {y + 9, y + 3, y + 6, y + 1, y + 6, y + 3, y + 9};
				g.setColor(new Color(0x7A, 0x52, 0x08));
				g.fillPolygon(shift(xs, 1), shift(ys, 1), xs.length);
				g.setColor(new Color(0xF2, 0xC2, 0x33));
				g.fillPolygon(xs, ys, xs.length);
				g.setColor(new Color(0xFF, 0xE8, 0x8A));
				g.drawLine(x + 2, y + 8, x + 10, y + 8);
				g.setColor(new Color(0xD8, 0x3A, 0x3A));
				g.fillRect(x + 5, y + 6, 3, 2);
			}
		};
	}

	/** A coloured disc with a symbol for a role id; null when the role has no badge. */
	public static Icon role(String roleId)
	{
		if (roleId == null)
		{
			return null;
		}
		switch (roleId)
		{
			case "mage":
				return badge(new Color(0x6A, 0x3C, 0xD8), (g, x, y) ->
				{
					// A wizard's hat.
					g.fillPolygon(new int[]{x + 6, x + 9, x + 3}, new int[]{y + 2, y + 8, y + 8}, 3);
					g.drawLine(x + 2, y + 9, x + 10, y + 9);
				});
			case "ranger":
				return badge(new Color(0x2E, 0x9E, 0x45), (g, x, y) ->
				{
					// An arrow.
					g.drawLine(x + 3, y + 9, x + 9, y + 3);
					g.drawLine(x + 9, y + 3, x + 6, y + 3);
					g.drawLine(x + 9, y + 3, x + 9, y + 6);
				});
			case "melee":
				return badge(new Color(0xC8, 0x3A, 0x30), (g, x, y) ->
				{
					// A sword.
					g.drawLine(x + 3, y + 9, x + 9, y + 3);
					g.drawLine(x + 3, y + 6, x + 6, y + 9);
				});
			case "mfrz":
				return badge(new Color(0xB8, 0xE8, 0xF4), (g, x, y) ->
				{
					// A dark snowflake on ice.
					g.setColor(new Color(0x12, 0x5A, 0x78));
					g.drawLine(x + 6, y + 2, x + 6, y + 10);
					g.drawLine(x + 3, y + 4, x + 9, y + 8);
					g.drawLine(x + 9, y + 4, x + 3, y + 8);
				});
			case "prep":
				return badge(new Color(0xC8, 0x9A, 0x20), (g, x, y) ->
				{
					// A potion.
					g.drawLine(x + 5, y + 2, x + 7, y + 2);
					g.drawOval(x + 3, y + 5, 6, 5);
				});
			default:
				return null;
		}
	}

	private interface Symbol
	{
		void draw(Graphics2D g, int x, int y);
	}

	private static Icon badge(Color fill, Symbol symbol)
	{
		return new Drawn(13, 13)
		{
			@Override
			void draw(Graphics2D g, int x, int y)
			{
				g.setColor(Color.BLACK);
				g.fillOval(x + 1, y + 1, 12, 12);
				g.setColor(fill);
				g.fillOval(x, y, 12, 12);
				g.setColor(Color.WHITE);
				g.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
				symbol.draw(g, x, y);
			}
		};
	}

	private static int[] shift(int[] values, int by)
	{
		final int[] out = new int[values.length];
		for (int i = 0; i < values.length; i++)
		{
			out[i] = values[i] + by;
		}
		return out;
	}

	private abstract static class Drawn implements Icon
	{
		private final int w;
		private final int h;

		Drawn(int w, int h)
		{
			this.w = w;
			this.h = h;
		}

		abstract void draw(Graphics2D g, int x, int y);

		@Override
		public void paintIcon(Component c, Graphics g, int x, int y)
		{
			final Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
			draw(g2, x, y);
			g2.dispose();
		}

		@Override
		public int getIconWidth()
		{
			return w;
		}

		@Override
		public int getIconHeight()
		{
			return h;
		}
	}
}
