package it.lorenzocopelli.iiifmc.model;

import com.fasterxml.jackson.core.util.DefaultIndenter;
import com.fasterxml.jackson.core.util.DefaultPrettyPrinter;
import com.fasterxml.jackson.databind.SerializationFeature;
import it.lorenzocopelli.iiifmc.view_controller.utils.Dialogs;
import org.apache.commons.lang3.tuple.Pair;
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
public final class AuthorProcessor {
	/**
	 * La cartella di input, con file DOCX e immagini.
	 */
	private final File authorFolder;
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
	 * Flag per l'inclusione delle note di post-produzione dello sfondo.
	 */
	private final boolean postProducedBackground;
	/**
	 * Flag per l'inclusione delle note di rimozione dei supporti temporanei.
	 */
	private final boolean removedSupports;

	/**
	 * Costruttore.
	 * @param authorFolder La cartella dell'autore.
	 * @param outputFolder La cartella di output.
	 * @param progressBar La barra di progresso da aggiornare.
	 * @param progressLabel L'etichetta di progresso da aggiornare.
	 * @param baseUri I metadati dell'immagine.
	 * @param postProducedBackground Flag per avviso di post-produzione sfondo.
	 * @param removedSupports Flag per avviso rimozione supporti temporanei.
	 */
	public AuthorProcessor(final File authorFolder, final File outputFolder,
						   final JProgressBar progressBar,
						   final JLabel progressLabel, final String baseUri,
						   final boolean postProducedBackground,
						   final boolean removedSupports) {
		this.authorFolder = authorFolder;
		this.outputFolder = outputFolder;
		increment = (int) (100 / Arrays.stream(Objects.requireNonNull(
			authorFolder.listFiles())).filter(File::isDirectory).count());
		this.progressBar = progressBar;
		this.progressLabel = progressLabel;
		this.baseUri = baseUri;
		this.postProducedBackground = postProducedBackground;
		this.removedSupports = removedSupports;
	}

	/**
	 * Restituisce il file DOCX associato a una serie di opere.
	 */
	private File getDOCXFile(final File folder) throws Exception {
		File[] docxFiles = folder.listFiles((dir, name) ->
			name.toLowerCase().endsWith(".docx"));
		if (docxFiles == null || docxFiles.length != 1) {
			System.out.println("Impossibile prelevare il file DOCX per la " +
				"serie \"" + authorFolder + "/" + folder.getName() + "\".");
			throw new Exception("Impossibile prelevare il file DOCX per la " +
				"serie \"" + authorFolder + "/" + folder.getName() + "\".");
		}
		return docxFiles[0];
	}

	/**
	 * Avvia il processo di creazione dei Manifest.
	 */
	public void executeAsync(final Runnable onComplete) {
		SwingWorker<Void, Integer> worker = new SwingWorker<>() {
			@Override
			protected Void doInBackground() {
				// Itera su tutte le cartelle dell'autore.
				File[] folders = authorFolder.listFiles(File::isDirectory);
				if (folders == null) { return null; }
				for (int i = 0; i < folders.length; ++i) {
					System.out.println("Elaborando cartella serie: " +
						folders[i].getAbsolutePath() + ".");

					try {
						System.out.println("Creando cartella di output per " +
							"la serie.");
						// Crea la cartella di output per la serie.
						if (!(new File(outputFolder + "/" + authorFolder
							.getName(), folders[i].getName()).mkdir())) {
							throw new Exception("Impossibile creare la " +
								"cartella di output per la serie \"" +
								authorFolder.getName() + "/" +
								folders[i].getName() + "\".\nControllare che " +
								"la cartella non sia già esistente.");
						}
						System.out.println("Creata cartella di output per " +
							"la serie: " + outputFolder.getAbsolutePath() +
							"/" + authorFolder.getName() + "/" +
							folders[i].getName() + ".");

						// Preleva la scheda associata alla serie.
						System.out.println("Prelevando scheda DOCX...");
						File docxFile = getDOCXFile(folders[i]);
						System.out.println("Prelevata scheda DOCX: " +
							docxFile.getName() + ".");

						System.out.println("Avvio estrazione metadati...");
						// Preleva i metadati dalla scheda e li verifica.
						Map<String, String> rawMetadata =
							getMetadataFromSheet(docxFile);
						checkMetadata(rawMetadata, docxFile);
						System.out.println("Metadati estratti e verificati.");

						// Estrae i dati delle immagini nella cartella.
						System.out.println("Estrazione dati immagini...");
						Map<String, Triple<Integer, Integer, String>>
							imageInfos = new HashMap<>();
						Arrays.stream(Objects.requireNonNull(folders[i]
							.listFiles())).filter(file -> file.isFile() && (
								// Considera solo i file TIF.
								file.getName().toLowerCase().endsWith(".tif") ||
								file.getName().toLowerCase().endsWith(".tiff")))
							.forEach(imageFile -> {
								try {
									// Rimuove l'estensione dal nome.
									int dotPos = imageFile.getName()
										.lastIndexOf(".");
									String cleanedName = (dotPos == -1) ?
										imageFile.getName() : imageFile
										.getName().substring(0, dotPos);
									imageInfos.put(cleanedName,
										getImageInfo(imageFile));
								} catch (final Exception e) {
									// Propaga l'eccezione fuori dallo stream.
									throw new RuntimeException(e);
								}
							});
						System.out.println("Dati immagini estratti.");

						// Costruisce i dati per il Manifest.
						System.out.println("Preparazione dati Manifest...");
						Pair<Map<String, Object>, String> manifestData =
							new ManifestDataBuilder(docxFile.getName(),
								rawMetadata, baseUri, imageInfos,
								postProducedBackground, removedSupports)
								.getData();
						System.out.println("Dati Manifest preparati.");

						ObjectMapper objectMapper = new ObjectMapper();
						objectMapper.enable(SerializationFeature.INDENT_OUTPUT);
						DefaultPrettyPrinter.Indenter indenter =
							new DefaultIndenter("    ", DefaultIndenter
								.SYSTEM_LINEFEED_INSTANCE.getEol());
						DefaultPrettyPrinter printer =
							new DefaultPrettyPrinter();
						printer.indentArraysWith(indenter);
						printer.indentObjectsWith(indenter);

						try {
							objectMapper.writer(printer).writeValue(new File(
								outputFolder + "/" +
									authorFolder.getName() + "/" +
									folders[i].getName(),
								manifestData.getRight() + ".json"),
								manifestData.getLeft());
						} catch (final Exception ignored) {
							throw new Exception("Impossibile salvare il " +
								"Manifest per la scheda \"" +
								docxFile.getName() + "\".");
						}

						System.out.println("Avvio generazione thumbnail...");
						// Compone il nome dell'immagine da cercare
						// aggiungendo il suffisso "_1" dopo il numero
						// d'inventario.
						File image = findImageByName(manifestData
							.getRight() + "_1.tif", folders[i]);
						// Genera la thumbnail.
						BufferedImage thumbnail = ImageServices
							.generateThumbnail(image, "/thumbnail_" +
								manifestData.getRight() + ".jpg");
						// Salva la thumbnail.
						ImageServices.saveJPEG72DPI(thumbnail, new File(
							outputFolder + "/" +
								authorFolder.getName() + "/" +
								folders[i].getName() + "/thumbnail_" +
								manifestData.getRight() + ".jpg"));
						System.out.println("Thumbnail generata.");
					} catch (final Exception e) {
						System.out.println(e.getMessage());
						Dialogs.showError(e.getMessage(), null);
						return null;
					}

					publish(i + 1);

					System.out.println("Termine elaborazione cartella serie: " +
						folders[i].getAbsolutePath() + ".");
				}

				return null;
			}

			@Override
			protected void process(List<Integer> chunks) {
				int i = chunks.get(chunks.size() - 1);
				progressBar.setValue(i * increment);
				progressLabel.setText(i + "/" + Arrays.stream(Objects
					.requireNonNull(authorFolder.listFiles())).filter(
						File::isDirectory).count());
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
			.trim()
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
			throw new Exception("Numero di tabelle non valido per la scheda " +
				"\"" + sheet.getName() + "\".");
		}

		Map<String, String> metadata = new LinkedHashMap<>();

		XWPFTable table = document.getTables().get(0);
		for (final XWPFTableRow row: table.getRows()) {
			String key = sanitize(row.getCell(0).getText());
			String value = sanitize(getCellText(row.getCell(1)));
			// Inserisce anche i valori eventualmente vuoti.
			// Il controllo può eventualmente essere fatto più avanti durante la
			// creazione dei dati per la composizione del Manifest.
			metadata.put(key, value);
		}

		// Estrae il nome della serie.
		if (!document.getParagraphs().isEmpty()) {
			XWPFParagraph paragraph = document.getParagraphs().get(0);
			String firstLine = paragraph.getText().trim()
				.replace("\\s+", "");
			String nomeSerie = firstLine.replace("Serie: ",
				"");
			metadata.put("Serie", nomeSerie);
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
		// Non possono mancare le chiavi fondamentali (campi fondamentali per la
		// generazione dei Manifest e tutti i campi multipli).
		List<String> requestedMetadata = Arrays.asList("Serie", "Titolo",
			"Data", "Oggetto", "Materiale", "Dimensioni", "Iscrizioni e timbri",
			"Provenienza", "Numero d'inventario", "Stato di conservazione",
			"Descrizione", "Crediti", "Diritti", "URL IIIF");
		for (final String m : requestedMetadata) {
			if (!metadata.containsKey(m)) {
				throw new Exception("Chiave metadato \"" + m + "\" non " +
					"trovata nella scheda \"" + sheet.getName() + "\".");
			}
		}

		// Non possono mancare i dati fondamentali (campi fondamentali per la
		// generazione dei Manifest e solo i campi multipli fondamentali).
		requestedMetadata = Arrays.asList("Serie", "Titolo",
			"Numero d'inventario", "Descrizione", "Crediti", "Diritti",
			"URL IIIF");
		for (final String m : requestedMetadata) {
			if (metadata.get(m).isEmpty()) {
				throw new Exception("Metadato \"" + m + "\" non trovato " +
					"nella scheda \"" + sheet.getName() + "\".");
			}
		}
	}

	/**
	 * Cerca per nome un'immagine nella cartella di input e la restituisce.
	 * Serve a selezionare un'immagine indistintamente dalla sua estensione.
	 * @param name Il nome dell'immagine da cercare.
	 * @param inputFolder La cartella in cui cercare.
	 * @return L'immagine corrispondente al nome.
	 * @throws Exception L'eccezione generata in caso di errore.
	 */
	private File findImageByName(final String name, final File inputFolder)
		throws Exception {
		try (Stream<Path> paths = Files.walk(inputFolder.toPath())) {
			List<File> files = paths.filter(Files::isRegularFile)
				.map(Path::toFile)
				.filter(f -> f.getName().toLowerCase()
					.startsWith(name.toLowerCase())).toList();

			if (files.isEmpty()) {
				throw new Exception("Immagine non trovata per il nome \"" +
					name + "\".");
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
			throw new Exception("Impossibile ottenere i dettagli per " +
				"l'immagine \"" + image.getName() + "\".");
		}
	}
}
