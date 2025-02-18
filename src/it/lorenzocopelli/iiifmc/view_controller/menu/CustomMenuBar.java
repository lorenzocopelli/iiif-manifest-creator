package it.lorenzocopelli.iiifmc.view_controller.menu;

import javax.swing.*;
import java.awt.*;

/**
 * Questa classe personalizza la barra dei menu standard.
 */
public final class CustomMenuBar extends JMenuBar {
	@Override
	public Dimension getPreferredSize() {
		// Aumenta l'altezza della barra dei menu.
		return new Dimension(super.getPreferredSize().width, 25);
	}
}
