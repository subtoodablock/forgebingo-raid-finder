package com.forgebingo.raidfinder.ui;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import net.runelite.client.ui.FontManager;

/**
 * Hand-drawn pieces in the style of the game's own party boards: stone frame,
 * orange shadowed text, dark field rows and bevelled stone buttons.
 * Everything is painted here; no game artwork is used.
 */
final class Rs
{
	static final Color FRAME = new Color(0x49, 0x40, 0x34);
	static final Color FRAME_DARK = new Color(0x2B, 0x26, 0x1F);
	static final Color FRAME_LIGHT = new Color(0x63, 0x59, 0x4A);
	static final Color LIST = new Color(0x3C, 0x34, 0x2A);
	static final Color LIST_BAND = new Color(0x43, 0x3B, 0x30);
	static final Color LIST_HOVER = new Color(0x55, 0x4B, 0x3C);
	static final Color FIELD = new Color(0x2F, 0x29, 0x21);
	static final Color BUTTON = new Color(0x5D, 0x55, 0x49);
	static final Color BUTTON_LIGHT = new Color(0x7C, 0x73, 0x64);
	static final Color BUTTON_DARK = new Color(0x33, 0x2E, 0x27);

	static final Color ORANGE = new Color(0xFF, 0x98, 0x1F);
	static final Color YELLOW = new Color(0xFF, 0xFF, 0x00);
	static final Color WHITE = Color.WHITE;
	static final Color RED = new Color(0xFF, 0x30, 0x30);
	static final Color GREEN = new Color(0x1F, 0xD0, 0x3A);
	static final Color GREY = new Color(0x9F, 0x9F, 0x9F);

	private Rs()
	{
	}

	static Font font()
	{
		return FontManager.getRunescapeFont();
	}

	static Font small()
	{
		return FontManager.getRunescapeSmallFont();
	}

	static Font bold()
	{
		return FontManager.getRunescapeBoldFont();
	}

	/** Draws text with the game's one-pixel black shadow. align is a SwingConstants value. */
	static void text(Graphics g, String s, Font font, Color color, int x, int y, int width, int height, int align)
	{
		if (s == null || s.isEmpty())
		{
			return;
		}
		g.setFont(font);
		final FontMetrics fm = g.getFontMetrics();
		String shown = s;
		while (shown.length() > 1 && fm.stringWidth(shown) > width)
		{
			shown = shown.substring(0, shown.length() - 1);
		}
		final int w = fm.stringWidth(shown);
		final int tx = align == SwingConstants.CENTER ? x + (width - w) / 2 : align == SwingConstants.RIGHT ? x + width - w : x;
		final int ty = y + (height - fm.getHeight()) / 2 + fm.getAscent();
		g.setColor(Color.BLACK);
		g.drawString(shown, tx + 1, ty + 1);
		g.setColor(color);
		g.drawString(shown, tx, ty);
	}

	static void bevel(Graphics g, int x, int y, int w, int h, Color light, Color dark)
	{
		g.setColor(light);
		g.drawLine(x, y, x + w - 1, y);
		g.drawLine(x, y, x, y + h - 1);
		g.setColor(dark);
		g.drawLine(x, y + h - 1, x + w - 1, y + h - 1);
		g.drawLine(x + w - 1, y, x + w - 1, y + h - 1);
	}

	/** A single line of shadowed text. */
	static class Text extends JComponent
	{
		private String text;
		private Color color;
		private final Font font;
		private final int align;

		Text(String text, Font font, Color color, int align)
		{
			this.text = text;
			this.font = font;
			this.color = color;
			this.align = align;
		}

		void set(String text, Color color)
		{
			this.text = text;
			this.color = color;
			repaint();
		}

		@Override
		public Dimension getPreferredSize()
		{
			final FontMetrics fm = getFontMetrics(font);
			return new Dimension(fm.stringWidth(text == null ? "" : text) + 2, fm.getHeight() + 1);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			text(g, text, font, color, 0, 0, getWidth(), getHeight(), align);
		}
	}

	/** The orange title across the top of a screen, with a ruled line under it. */
	static class Title extends JComponent
	{
		private String text;

		Title(String text)
		{
			this.text = text;
		}

		void set(String text)
		{
			this.text = text;
			repaint();
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(10, 24);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, 24);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			text(g, text, bold(), ORANGE, 2, 0, getWidth() - 4, getHeight() - 3, SwingConstants.CENTER);
			g.setColor(FRAME_DARK);
			g.drawLine(0, getHeight() - 3, getWidth(), getHeight() - 3);
			g.setColor(FRAME_LIGHT);
			g.drawLine(0, getHeight() - 2, getWidth(), getHeight() - 2);
		}
	}

	/** A bevelled stone button with orange text. */
	static class Button extends JButton
	{
		private Color textColor = ORANGE;
		private boolean active;
		private Boolean mark;
		private Font face = Rs.font();

		Button(String text)
		{
			super(text);
			setContentAreaFilled(false);
			setBorderPainted(false);
			setFocusPainted(false);
			setRolloverEnabled(true);
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		}

		Button font(Font f)
		{
			this.face = f;
			return this;
		}

		Button color(Color c)
		{
			this.textColor = c;
			return this;
		}

		/** Draws a tick (true) or cross (false) instead of the text. */
		Button mark(boolean tick)
		{
			this.mark = tick;
			return this;
		}

		/** Marks this button as the chosen one in a row of choices. */
		void setActive(boolean active)
		{
			this.active = active;
			repaint();
		}

		@Override
		public Dimension getPreferredSize()
		{
			final FontMetrics fm = getFontMetrics(face);
			return new Dimension(mark != null ? 24 : fm.stringWidth(getText()) + 14, 22);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, 22);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			final int w = getWidth();
			final int h = getHeight();
			final boolean down = getModel().isPressed() || active;
			g.setColor(FRAME_DARK);
			g.drawRect(0, 0, w - 1, h - 1);
			g.setColor(down ? FRAME : BUTTON);
			g.fillRect(1, 1, w - 2, h - 2);
			bevel(g, 1, 1, w - 2, h - 2, down ? BUTTON_DARK : BUTTON_LIGHT, down ? BUTTON_LIGHT : BUTTON_DARK);
			final Color c = !isEnabled() ? GREY : active ? YELLOW : getModel().isRollover() ? WHITE : textColor;
			if (mark == null)
			{
				text(g, getText(), face, c, 3, down ? 1 : 0, w - 6, h, SwingConstants.CENTER);
				return;
			}
			final Graphics2D g2 = (Graphics2D) g.create();
			g2.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
			g2.setStroke(new java.awt.BasicStroke(2.2f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
			final int cx = w / 2;
			final int cy = h / 2 + (down ? 1 : 0);
			for (int pass = 0; pass < 2; pass++)
			{
				final int o = pass == 0 ? 1 : 0;
				g2.setColor(pass == 0 ? Color.BLACK : c);
				if (mark)
				{
					g2.drawLine(cx - 5 + o, cy + o, cx - 2 + o, cy + 4 + o);
					g2.drawLine(cx - 2 + o, cy + 4 + o, cx + 5 + o, cy - 4 + o);
				}
				else
				{
					g2.drawLine(cx - 4 + o, cy - 4 + o, cx + 4 + o, cy + 4 + o);
					g2.drawLine(cx + 4 + o, cy - 4 + o, cx - 4 + o, cy + 4 + o);
				}
			}
			g2.dispose();
		}
	}

	/** A dark boxed line reading "Label: value", like the settings on a party's page. */
	static class Field extends JComponent
	{
		/** null for no box, TRUE for a green tick, FALSE for a red cross. */
		private final Boolean mark;
		private final boolean box;
		private final String label;
		private final String value;
		private boolean hover;
		private Color labelColor = ORANGE;
		private Color valueColor = WHITE;
		private javax.swing.Icon icon;

		/** An icon before the text, such as a crown or a role badge. */
		Field icon(javax.swing.Icon icon)
		{
			this.icon = icon;
			return this;
		}

		Field colors(Color label, Color value)
		{
			this.labelColor = label;
			this.valueColor = value;
			return this;
		}

		Field(String label, String value)
		{
			this(label, value, false, null);
		}

		Field(String label, String value, boolean box, Boolean mark)
		{
			this.label = label;
			this.value = value;
			this.box = box;
			this.mark = mark;
		}

		Field named(String name)
		{
			setName(name);
			return this;
		}

		/** Makes the row clickable. */
		Field onClick(Runnable r)
		{
			setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			addMouseListener(new MouseAdapter()
			{
				@Override
				public void mousePressed(MouseEvent e)
				{
					r.run();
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
			return this;
		}

		@Override
		public Dimension getPreferredSize()
		{
			return new Dimension(10, 19);
		}

		@Override
		public Dimension getMaximumSize()
		{
			return new Dimension(Integer.MAX_VALUE, 19);
		}

		@Override
		protected void paintComponent(Graphics g)
		{
			final int w = getWidth();
			final int h = getHeight() - 2;
			g.setColor(hover ? LIST_HOVER : FIELD);
			g.fillRect(0, 0, w, h);
			bevel(g, 0, 0, w, h, FRAME_DARK, FRAME_LIGHT);
			int left = 4;
			if (box)
			{
				final int s = 11;
				final int by = (h - s) / 2;
				g.setColor(FRAME_DARK);
				g.fillRect(5, by, s, s);
				bevel(g, 5, by, s, s, BUTTON_DARK, BUTTON_LIGHT);
				if (mark != null)
				{
					final Graphics2D g2 = (Graphics2D) g.create();
					g2.setColor(mark ? GREEN : RED);
					g2.setStroke(new java.awt.BasicStroke(2f));
					if (mark)
					{
						g2.drawLine(7, by + 5, 9, by + 8);
						g2.drawLine(9, by + 8, 13, by + 2);
					}
					else
					{
						g2.drawLine(7, by + 2, 13, by + 8);
						g2.drawLine(13, by + 2, 7, by + 8);
					}
					g2.dispose();
				}
				left = 20;
			}
			if (icon != null)
			{
				final int iy = (h - icon.getIconHeight()) / 2;
				icon.paintIcon(this, g, left, Math.max(0, iy));
				left += icon.getIconWidth() + 3;
			}
			final FontMetrics fm = g.getFontMetrics(small());
			final String l = value == null || value.isEmpty() ? label : label + ": ";
			final String v = value == null ? "" : value;
			final int total = fm.stringWidth(l) + fm.stringWidth(v);
			final int x = Math.max(left, left + (w - left - 4 - total) / 2);
			text(g, l, small(), labelColor, x, 0, w - x - 2, h, SwingConstants.LEFT);
			text(g, v, small(), valueColor, x + fm.stringWidth(l), 0, Math.max(1, w - x - fm.stringWidth(l) - 2), h, SwingConstants.LEFT);
		}
	}

	/** The stone background behind a whole screen. */
	static JPanel frame()
	{
		final JPanel p = new JPanel()
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				g.setColor(FRAME);
				g.fillRect(0, 0, getWidth(), getHeight());
				bevel(g, 0, 0, getWidth(), getHeight(), FRAME_LIGHT, FRAME_DARK);
			}
		};
		p.setOpaque(true);
		return p;
	}

	/** The inset, darker box that holds a list. */
	static JPanel listBox()
	{
		final JPanel p = new JPanel()
		{
			@Override
			protected void paintComponent(Graphics g)
			{
				g.setColor(LIST);
				g.fillRect(0, 0, getWidth(), getHeight());
			}
		};
		p.setOpaque(true);
		return p;
	}
}
