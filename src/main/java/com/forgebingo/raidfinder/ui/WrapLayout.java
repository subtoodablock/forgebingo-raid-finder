package com.forgebingo.raidfinder.ui;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Insets;
import java.awt.LayoutManager;

/** Lays children out left to right and wraps to a new row at the container's width. */
class WrapLayout implements LayoutManager
{
	private final int hgap;
	private final int vgap;
	private final int fallbackWidth;

	WrapLayout(int hgap, int vgap, int fallbackWidth)
	{
		this.hgap = hgap;
		this.vgap = vgap;
		this.fallbackWidth = fallbackWidth;
	}

	@Override
	public void addLayoutComponent(String name, Component comp)
	{
	}

	@Override
	public void removeLayoutComponent(Component comp)
	{
	}

	@Override
	public Dimension preferredLayoutSize(Container parent)
	{
		return arrange(parent, false);
	}

	@Override
	public Dimension minimumLayoutSize(Container parent)
	{
		return arrange(parent, false);
	}

	@Override
	public void layoutContainer(Container parent)
	{
		arrange(parent, true);
	}

	private Dimension arrange(Container parent, boolean place)
	{
		final Insets in = parent.getInsets();
		final int width = (parent.getWidth() > 0 ? parent.getWidth() : fallbackWidth) - in.left - in.right;
		int x = 0;
		int y = 0;
		int rowHeight = 0;
		for (Component c : parent.getComponents())
		{
			if (!c.isVisible())
			{
				continue;
			}
			final Dimension d = c.getPreferredSize();
			if (x > 0 && x + d.width > width)
			{
				x = 0;
				y += rowHeight + vgap;
				rowHeight = 0;
			}
			if (place)
			{
				c.setBounds(in.left + x, in.top + y, d.width, d.height);
			}
			x += d.width + hgap;
			rowHeight = Math.max(rowHeight, d.height);
		}
		return new Dimension(width + in.left + in.right, y + rowHeight + in.top + in.bottom);
	}
}
