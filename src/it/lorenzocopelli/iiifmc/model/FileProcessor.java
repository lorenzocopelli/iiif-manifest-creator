package it.lorenzocopelli.iiifmc.model;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.SerializationFeature;
import it.lorenzocopelli.iiifmc.view_controller.utils.Dialogs;
import org.apache.commons.lang3.tuple.Triple;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.tika.Tika;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileInputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.stream.Stream;

/**
 * Questa classe si occupa di processare i file DOCX per produrre i Manifest.
 */
public final class FileProcessor {
	/**
	 * La cartella di input, con file DOCX e immagini.
	 */
	private final File inputFolder;
	/**
	 * La lista dei file DOCX.
	 */
	private final File[] docxFiles;
	/**
	 * La cartella di output, dove salvare i Manifest generati.
	 */
	private final File outputFolder;
	/**
	 * L'unità di incremento per la barra di progresso.
	 */
	private final int increment;
	/**
	 * La barra di progresso da aggiornare.
	 */
	private final JProgressBar progressBar;
	/**
	 * L'etichetta di progresso da aggiornare.
	 */
	private final JLabel progressLabel;
	/**
	 * L'URI base del server.
	 */
	private final String baseUri;

	/**
	 * Costruttore.
	 * @param inputFolder La cartella di input.
	 * @param docxFiles I file DOCX.
	 * @param outputFolder La cartella di output.
	 * @param progressBar La barra di progresso da aggiornare.
	 * @param progressLabel L'etichetta di progresso da aggiornare.
	 * @param baseUri I metadati dell'immagine
	 */
	public FileProcessor(final File inputFolder, final File[] docxFiles,
						 final File outputFolder,
						 final JProgressBar progressBar,
						 final JLabel progressLabel, final String baseUri) {
		this.inputFolder = inputFolder;
		this.docxFiles = docxFiles;
		this.outputFolder = outputFolder;
		increment = 100 / docxFiles.length;
		this.progressBar = progressBar;
		this.progressLabel = progressLabel;
		this.baseUri = baseUri;
	}

	/**
	 * Avvia il processo di creazione dei Manifest.
	 */
	public void executeAsync(Runnable onComplete) {
		SwingWorker<Void, Integer> worker = new SwingWorker<>() {
			@Override
			protected Void doInBackground() throws Exception {
				for (int i = 0; i < docxFiles.length; ++i) {
					Map<String, String> metadata = getMetadataFromSheet(
						docxFiles[i]);
					checkMetadata(metadata, docxFiles[i]);

					File image = findImageByName(metadata
							.get("Numero d'inventario"), docxFiles[i]);
					Triple<Integer, Integer, String> imageInfo =
						getImageInfo(image);
					Map<String, Object> manifestData = new ManifestDataBuilder(
						metadata, baseUri, imageInfo).getData();

					ObjectMapper objectMapper = new ObjectMapper();
					objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
					DefaultPrettyPrinter.Indenter indenter =
						new DefaultIndenter("    ",
							DefaultIndenter.SYSTEM_LINEFEED_INSTANCE.getEol());
					DefaultPrettyPrinter printer = new DefaultPrettyPrinter();
					printer.indentArraysWith(indenter);
					printer.indentObjectsWith(indenter);

					try {
						objectMapper.writer(printer).writeValue(
							new File(outputFolder,
								metadata.get("Numero d'inventario") +
									".json"), manifestData);
					} catch (final Exception ignored) {
						Dialogs.showError("Impossibile salvare il " +
							"Manifest per la scheda \"" + docxFiles[i].getName()
							+ "\".", null);
						throw new Exception("Impossibile salvare il Manifest" +
							"per la scheda \"" + docxFiles[i].getName() +
							"\".");
					}

					try {
						ThumbnailCreator.generate(image, new File(
							outputFolder.getPath() + "/thumbnail_" +
								image.getName()));
					} catch (final Exception ignored) {
						Dialogs.showError("Impossibile generare la " +
							"thumbnail per la scheda \"" +
							docxFiles[i].getName() + "\".", null);
					}
					publish(i + 1);
				}
				return null;
			}

			@Override
			protected void process(List<Integer> chunks) {
				int i = chunks.get(chunks.size() - 1);
				progressBar.setValue(i * increment);
				progressLabel.setText(i + "/" + docxFiles.length);
			}

			@Override
			protected void done() {
				onComplete.run();
			}
		};

		worker.execute();
	}

	/**
	 * Corregge eventuali caratteri speciali di un testo.
	 * @param text Il testo da correggere.
	 * @return Il testo corretto.
	 */
	private String sanitize(final String text) {
		return text
			.replace("’", "'")
			.replace("“", "\"")
			.replace("”", "\"");
	}

	/**
	 * Restituisce il testo nelle celle valore delle tabelle DOCX preservandone
	 * la formattazione con i ritorni a capo.
	 * @param cell La cella da cui recuperare il testo.
	 * @return Il testo della cella.
	 */
	private String getCellText(final XWPFTableCell cell) {
		return cell.getParagraphs().stream()
			.map(XWPFParagraph::getText)
			.map(String::trim)
			.filter(text -> !text.isEmpty())
			.reduce((p1, p2) -> p1 + "\n" + p2)
			.orElse("");
	}

	/**
	 * Crea un dizionario contenente i metadati di una scheda DOCX.
	 * @param sheet Il file della scheda DOCX da cui estrarre i dati.
	 * @return Il dizionario dei metadati.
	 * @throws Exception L'eccezione lanciata in caso di errore.
	 */
	private Map<String, String> getMetadataFromSheet(final File sheet)
		throws Exception {
		FileInputStream fis = new FileInputStream(sheet);
		XWPFDocument document = new XWPFDocument(fis);

		if (document.getTables().size() != 1) {
			Dialogs.showError("Numero di tabelle non valido per la " +
				"scheda \"" + sheet.getName() + "\".", null);
			throw new Exception("Numero di tabelle non valido per la scheda " +
				"\"" + sheet.getName() + "\".");
		}

		Map<String, String> metadata = new LinkedHashMap<>();

		XWPFTable table = document.getTables().get(0);
		for (final XWPFTableRow row: table.getRows()) {
			String key = sanitize(row.getCell(0).getText());
			String value = sanitize(getCellText(row.getCell(1)));
			if (!value.isEmpty()) {
				metadata.put(key, value);
			}
		}

		return metadata;
	}

	/**
	 * Esegue controlli di integrità sui metadati.
	 * @param metadata Il dizionario dei metadati.
	 * @param sheet Il file della scheda DOCX relativo ai metadati.
	 * @throws Exception L'eccezione lanciata in caso di errore.
	 */
	private void checkMetadata(final Map<String, String> metadata,
							   final File sheet) throws Exception {
		// Non possono mancare i dati fondamentali.
		List<String> requestedMetadata = Arrays.asList("Titolo",
			"Numero d'inventario", "URL IIIF", "Crediti");
		for (final String m : requestedMetadata) {
			if (!metadata.containsKey(m) || metadata.get(m).isEmpty()) {
				Dialogs.showError("Metadato \"" + m + "\" non " +
					"trovato nella scheda \"" + sheet.getName() + "\".",
					null);
				throw new Exception("Metadato \"" + m + "\" non trovato " +
					"nella scheda \"" + sheet.getName() + "\".");
			}
		}
	}

	/**
	 * Cerca per nome un'immagine nella cartella di input e la restituisce.
	 * @param name Il nome dell'immagine da cercare.
	 * @return L'immagine corrispondente al nome.
	 * @throws Exception L'eccezione generata in caso di errore.
	 */
	private File findImageByName(final String name, final File sheet)
		throws Exception {
		try (Stream<Path> paths = Files.walk(inputFolder.toPath())) {
			List<File> files = paths.filter(Files::isRegularFile)
				.map(Path::toFile)
				.filter(f -> f.getName().toLowerCase()
					.startsWith(name.toLowerCase()))
				.toList();

			if (files.isEmpty()) {
				Dialogs.showError("Immagine \"" + name + "\" non " +
					"trovata per la scheda \"" + sheet.getName() + "\"",
					null);
				throw new Exception("Immagine \"" + name + "\" non trovata " +
					"per la scheda \"" + sheet.getName() + "\"");
			}

			return files.get(0);
		}
	}

	/**
	 * Restituisce i dettagli di un'immagine (width, height, MIME type).
	 * @param image Il file relativo all'immagine.
	 * @return Una tripla con i dettagli dell'immagine.
	 * @throws Exception L'eccezione generata in caso di errore.
	 */
	private Triple<Integer, Integer, String> getImageInfo(final File image)
		throws Exception {
		try {
			BufferedImage bi = ImageIO.read(image);
			String mimeType = new Tika().detect(image);

			return new Triple<>() {
				@Override
				public Integer getLeft() { return bi.getWidth(); }
				@Override
				public Integer getMiddle() { return bi.getHeight(); }
				@Override
				public String getRight() { return mimeType; }
			};
		} catch (final Exception ignored) {
			Dialogs.showError("Impossibile ottenere i dettagli per " +
				"l'immagine \"" + image.getName() + "\".", null);
			throw new Exception("Impossibile ottenere i dettagli per " +
				"l'immagine \"" + image.getName() + "\".");
		}
	}
}
