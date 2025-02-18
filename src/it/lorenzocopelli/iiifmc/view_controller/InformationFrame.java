package it.lorenzocopelli.iiifmc.view_controller;

import it.lorenzocopelli.iiifmc.model.application.Application;
import it.lorenzocopelli.iiifmc.view_controller.image_panel.ImagePanel;

import javax.swing.*;
import java.net.URL;

public final class InformationFrame extends JFrame {
	private JPanel contentPane;
	private ImagePanel imagePanel;
	private JLabel copyrightLabel;
	private JLabel versionLabel;

	/**
	 * Costruttore.
	 */
	public InformationFrame() {
		super();
		setGraphics();
		versionLabel.setText("Versione " + Application.version + ".");
		copyrightLabel.setText(Application.copyright + ".");
	}

	/**
	 * Imposta la grafica della finestra.
	 */
	private void setGraphics() {
		setTitle("IIIF Manifest Creator > Informazioni");
		setContentPane(contentPane);
		setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
		setResizable(false);
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
	}

	/**
	 * Crea i componenti grafici personalizzati.
	 */
	private void createUIComponents() {
		imagePanel = new ImagePanel();
		URL imageUrl = getClass().getClassLoader()
			.getResource("icon.png");
		imagePanel.setImage(imageUrl, 50);
	}
}
