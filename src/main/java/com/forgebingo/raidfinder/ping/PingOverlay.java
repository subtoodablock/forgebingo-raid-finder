package com.forgebingo.raidfinder.ping;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Polygon;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.coords.LocalPoint;
import net.runelite.api.coords.WorldPoint;
import net.runelite.api.Perspective;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayPosition;

/** Draws pinged tiles in the pinging member's colour, fading out (two seconds unless set otherwise). */
public class PingOverlay extends Overlay
{
	private volatile long showMs = 2000;
	private static final int MAX_PINGS = 20;

	private static final class Ping
	{
		final WorldPoint point;
		final Color color;
		final long at;

		Ping(WorldPoint point, Color color, long at)
		{
			this.point = point;
			this.color = color;
			this.at = at;
		}
	}

	private final Client client;
	private final List<Ping> pings = new ArrayList<>();

	@Inject
	PingOverlay(Client client)
	{
		this.client = client;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	/** How long a ping stays, from the settings. */
	public void setSeconds(int seconds)
	{
		showMs = Math.max(1, Math.min(10, seconds)) * 1000L;
	}

	/** Adds a ping. Called on the client thread. */
	public void add(WorldPoint point, Color color)
	{
		final long now = System.currentTimeMillis();
		// Pings only expire while drawn, so tidy up here too and keep the list short.
		pings.removeIf(p -> now - p.at > showMs);
		while (pings.size() >= MAX_PINGS)
		{
			pings.remove(0);
		}
		pings.add(new Ping(point, color, now));
	}

	public void clear()
	{
		pings.clear();
	}

	@Override
	public Dimension render(Graphics2D g)
	{
		final long now = System.currentTimeMillis();
		final Iterator<Ping> it = pings.iterator();
		while (it.hasNext())
		{
			final Ping p = it.next();
			final long age = now - p.at;
			if (age > showMs)
			{
				it.remove();
				continue;
			}
			final LocalPoint lp = LocalPoint.fromWorld(client.getTopLevelWorldView(), p.point);
			if (lp == null)
			{
				continue;
			}
			final Polygon poly = Perspective.getCanvasTilePoly(client, lp);
			if (poly == null)
			{
				continue;
			}
			final float left = 1f - (float) age / showMs;
			final int alpha = Math.max(0, Math.min(255, Math.round(255 * left)));
			g.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), alpha));
			g.setStroke(new BasicStroke(2.5f));
			g.draw(poly);
			g.setColor(new Color(p.color.getRed(), p.color.getGreen(), p.color.getBlue(), alpha / 3));
			g.fill(poly);
		}
		return null;
	}
}
