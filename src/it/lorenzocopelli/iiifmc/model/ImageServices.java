package it.lorenzocopelli.iiifmc.model;

import javax.imageio.*;
import javax.imageio.metadata.IIOMetadata;
import javax.imageio.metadata.IIOMetadataNode;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Questa classe si occupa di creare un Thumbnail a partire da un'immagine ad
 * alta risoluzione.
 */
public final class ImageServices {
	/**
	 * Salva un'immagine in formato JPEG a 72 DPI.
	 * @param image L'immagine da salvare.
	 * @param outFile Il percorso di salvataggio dell'immagine.
	 */
	public static void saveJPEG72DPI(final BufferedImage image,
									 final File outFile) throws Exception {
		// Ottiene un ImageWriter per il formato JPEG.
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
		ImageWriteParam writeParam = writer.getDefaultWriteParam();
		// Configura lo stream di output.
		try (ImageOutputStream outStream = ImageIO
			.createImageOutputStream(outFile)) {
			writer.setOutput(outStream);
			// Crea i metadati per i DPI.
			IIOMetadata metadata = writer.getDefaultImageMetadata(
				new ImageTypeSpecifier(image), writeParam);
			// Definisce i DPI (72) in pixel per millimetro.
			double dotsPerMm = 72 / 25.4;
			// Crea i nodi dei metadati.
			IIOMetadataNode root = new IIOMetadataNode(
				"javax_imageio_1.0");
			IIOMetadataNode dimension = new IIOMetadataNode(
				"Dimension");
			root.appendChild(dimension);
			// Imposta la risoluzione orizzontale.
			IIOMetadataNode horizontal = new IIOMetadataNode(
				"HorizontalPixelSize");
			horizontal.setAttribute("value", Double.toString(1.0 /
				dotsPerMm));
			dimension.appendChild(horizontal);
			// Imposta la risoluzione verticale.
			IIOMetadataNode vertical = new IIOMetadataNode(
				"VerticalPixelSize");
			vertical.setAttribute("value", Double.toString(1.0 /
				dotsPerMm));
			dimension.appendChild(vertical);
			metadata.mergeTree("javax_imageio_1.0", root);
			// Salva l'immagine.
			writer.write(metadata, new IIOImage(image, null,
					metadata), writeParam);
			writer.dispose();
		} catch (final Exception ignored) {
			throw new Exception("Impossibile salvare la thumbnail \"" +
				outFile.getName() + "\".");
		}
	}

	/**
	 * Crea e salva la thumbnail relativa a un'immagine ad alta risoluzione.
	 * L'immagine generata ha dimensioni 1000x1000 e 200 DPI di risoluzione.
	 * @param image L'immagine ad alta risoluzione di partenza.
	 * @param fileName Il nome da assegnare all'immagine di output.
	 */
	public static BufferedImage generateThumbnail(final File image,
												  final String fileName)
		throws Exception {
		try {
			BufferedImage originalImage = ImageIO.read(image);
			// Calcola il lato del quadrato massimo.
			int size = Math.min(originalImage.getWidth(),
				originalImage.getHeight());
			// Calcola il punto di partenza per il ritaglio.
			int x = (originalImage.getWidth() - size) / 2;
			int y = (originalImage.getHeight() - size) / 2;
			// Ritaglia l'immagine.
			BufferedImage croppedImage = originalImage.getSubimage(x, y, size,
				size);
			// Crea un'immagine 1000x1000.
			BufferedImage resizedImage = new BufferedImage(1000,
				1000, BufferedImage.TYPE_INT_RGB);
			Graphics2D g2d = resizedImage.createGraphics();
			g2d.setRenderingHint(RenderingHints.KEY_INTERPOLATION,
				RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g2d.drawImage(croppedImage, 0, 0, 1000, 1000,
				null);
			g2d.dispose();
			return resizedImage;
		} catch (final Exception ignored) {
			throw new Exception("Impossibile generare la thumbnail \"" +
				fileName + "\".");
		}
	}
}
