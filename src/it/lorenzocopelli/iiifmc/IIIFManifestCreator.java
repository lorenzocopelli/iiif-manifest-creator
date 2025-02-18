package it.lorenzocopelli.iiifmc;

import it.lorenzocopelli.iiifmc.view_controller.HomeFrame;

import java.util.Locale;

/**
 * Classe principale.
 */
public class IIIFManifestCreator {
	/**
	 * Metodo main. Avvia l'applicazione.
	 * @param args Gli argomenti da passare all'applicazione.
	 */
	public static void main(final String[] args) {
		// Imposta la località per la lingua.
		Locale.setDefault(Locale.ITALY);
		// Personalizza la lingua dei componenti dei JFileChooser.
		setJFileChooserLocale();
		// Crea e mostra la finestra principale.
		new HomeFrame();
	}

	/**
	 * Personalizza la lingua dei componenti dei JFileChooser.
	 */
	private static void setJFileChooserLocale() {

	}
}
