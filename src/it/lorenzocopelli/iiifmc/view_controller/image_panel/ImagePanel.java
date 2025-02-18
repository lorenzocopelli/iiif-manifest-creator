package it.lorenzocopelli.iiifmc.view_controller.image_panel;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.net.URL;

/**
 * JPanel personalizzato per la visualizzazione di immagini.
 */
public final class ImagePanel extends JPanel {
	/**
	 * L'immagine da mostrare.
	 */
	private BufferedImage image;

	/**
	 * Costruttore.
	 * Carica un'immagine a partire dal suo URL.
	 * @param imageUrl L'URL dell'immagine da caricare.
	 */
	public void setImage(final URL imageUrl, final int width) {
		try {
			image = ImageIO.read(imageUrl);
			setSize(width);
		} catch (final Exception ignored) {}
	}

	/**
	 * Imposta le dimensioni del pannello in base all'immagine da rappresentare.
	 * @param width La larghezza del pannello desiderata.
	 */
	private void setSize(final int width) {
		int height = (int) (width * ((double) image.getHeight() / image
			.getWidth()));
		setPreferredSize(new Dimension(width, height));
		revalidate();
		repaint();
	}

	@Override
	protected void paintComponent(Graphics g) {
		super.paintComponent(g);

		if (image != null) {
			Graphics2D g2d = (Graphics2D) g;
			g2d.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
				RenderingHints.VALUE_ANTIALIAS_ON);
			// Arrotonda i bordi del pannello.
			float cornerRadius = 10;
			RoundRectangle2D roundedRectangle = new RoundRectangle2D.Float(0,
				0, getWidth(), getHeight(), cornerRadius, cornerRadius);
			g2d.setClip(roundedRectangle);
			// Disegna l'immagine.
			g2d.drawImage(image, 0, 0, getWidth(), getHeight(),
				this);
		}
	}
}
