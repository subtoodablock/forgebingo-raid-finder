package com.forgebingo.raidfinder.ui;

import javax.swing.JLabel;

/** Puts an item's picture and name on a label. The plugin backs this with the game's item sprites. */
public interface ItemIcons
{
	void apply(JLabel label, int itemId);
}
