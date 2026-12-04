package com.forgebingo.raidfinder.ui;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.function.BooleanSupplier;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;

/** A small reminder on screen while the player is not in a party, when turned on in the settings. */
public class PartyReminderOverlay extends OverlayPanel
{
	private final BooleanSupplier show;

	public PartyReminderOverlay(BooleanSupplier show)
	{
		this.show = show;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!show.getAsBoolean())
		{
			return null;
		}
		panelComponent.getChildren().add(LineComponent.builder()
			.left("You are not in a party")
			.leftColor(new Color(255, 152, 31))
			.build());
		return super.render(graphics);
	}
}
