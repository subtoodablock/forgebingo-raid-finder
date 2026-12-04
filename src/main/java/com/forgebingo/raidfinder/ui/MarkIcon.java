package com.forgebingo.raidfinder.ui;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.Icon;

/** A drawn tick or cross, so the mark does not depend on the font having the glyph. */
class MarkIcon implements Icon
{
	private static final int SIZE = 8;
	private final boolean tick;

	MarkIcon(boolean tick)
	{
		this.tick = tick;
	}

	@Override
	public void paintIcon(Component c, Graphics g, int x, int y)
	{
		final Graphics2D g2 = (Graphics2D) g.create();
		g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		g2.setColor(Color.WHITE);
		g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
		if (tick)
		{
			g2.drawLine(x + 1, y + 4, x + 3, y + 7);
			g2.drawLine(x + 3, y + 7, x + 7, y + 1);
		}
		else
		{
			g2.drawLine(x + 1, y + 1, x + 7, y + 7);
			g2.drawLine(x + 7, y + 1, x + 1, y + 7);
		}
		g2.dispose();
	}

	@Override
	public int getIconWidth()
	{
		return SIZE;
	}

	@Override
	public int getIconHeight()
	{
		return SIZE;
	}
}
