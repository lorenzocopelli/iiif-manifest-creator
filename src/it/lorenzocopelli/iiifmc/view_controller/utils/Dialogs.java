package it.lorenzocopelli.iiifmc.view_controller.utils;

import javax.swing.*;
import java.awt.*;

/**
 * Classe di utilità per mostrare messaggi all'utente.
 */
public final class Dialogs {
	/**
	 * Mostra un messaggio informativo personalizzato.
	 * @param message Il messaggio dell'avviso.
	 */
	public static void showInformation(final String message,
	   final Component parent) {
		JOptionPane.showMessageDialog(parent, message, "Informazione",
			JOptionPane.INFORMATION_MESSAGE);
	}

	/**
	 * Mostra un messaggio di errore personalizzato.
	 * @param message Il messaggio dell'avviso.
	 */
	public static void showError(final String message, final Component parent) {
		JOptionPane.showMessageDialog(parent, message, "Errore",
			JOptionPane.ERROR_MESSAGE);
	}
}
