package it.lorenzocopelli.iiifmc.view_controller.menu;

import javax.swing.*;
import java.awt.*;

/**
 * Questa classe personalizza gli elementi della barra dei menu standard.
 */
public final class CustomMenuItem extends JMenuItem {
	/**
	 * Costruttore.
	 * @param text Il testo dell'elemento del menu.
	 */
	public CustomMenuItem(final String text) {
		super(text);
	}

	@Override
	public Dimension getPreferredSize() {
		// Aumenta l'altezza dell'elemento.
		return new Dimension(super.getPreferredSize().width, 25);
	}
}
