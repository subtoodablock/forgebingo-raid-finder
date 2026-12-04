package com.forgebingo.raidfinder.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridLayout;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.PluginPanel;

/** The side panel: a Board tab and a Party tab. */
public class FinderPanel extends PluginPanel
{
	private final CardLayout cards = new CardLayout();
	private final JPanel body = new JPanel(cards);
	private final Rs.Button boardTab = new Rs.Button("Board");
	private final Rs.Button partyTab = new Rs.Button("Party");
	private final Runnable onShown;
	private final Runnable onHidden;

	public FinderPanel(JComponent board, JComponent party, Runnable onShown, Runnable onHidden)
	{
		super(false);
		this.onShown = onShown;
		this.onHidden = onHidden;
		setLayout(new BorderLayout());

		final JPanel tabs = new JPanel(new GridLayout(1, 2, 2, 0));
		tabs.setBorder(new EmptyBorder(6, 6, 0, 6));
		tabs.add(boardTab);
		tabs.add(partyTab);
		boardTab.addActionListener(e -> showBoard());
		partyTab.addActionListener(e -> showParty());
		add(tabs, BorderLayout.NORTH);

		boardTab.setActive(true);
		body.add(board, "board");
		body.add(party, "party");
		add(body, BorderLayout.CENTER);
	}

	public void showBoard()
	{
		boardTab.setActive(true);
		partyTab.setActive(false);
		cards.show(body, "board");
	}

	public void showParty()
	{
		boardTab.setActive(false);
		partyTab.setActive(true);
		cards.show(body, "party");
	}

	@Override
	public void onActivate()
	{
		onShown.run();
	}

	@Override
	public void onDeactivate()
	{
		onHidden.run();
	}
}
