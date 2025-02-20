package it.lorenzocopelli.iiifmc.view_controller;

import it.lorenzocopelli.iiifmc.model.FileProcessor;
import it.lorenzocopelli.iiifmc.view_controller.menu.CustomMenuBar;
import it.lorenzocopelli.iiifmc.view_controller.menu.CustomMenuItem;
import it.lorenzocopelli.iiifmc.view_controller.utils.Dialogs;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.io.File;
import java.io.FilenameFilter;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/**
 * Finestra principale.
 */
public final class HomeFrame extends JFrame {
	private JPanel contentPane;
	private JComboBox<String> protocolComboBox;
	private JTextField domainTextField;
	private JTextField radixTextField;
	private JLabel pathLabel;
	private JButton selectFolderButton;
	private JLabel selectedFolderLabel;
	private JButton generateButton;
	private JProgressBar progressBar;
	private JLabel progressLabel;

	private File sheetsFolder;

	/**
	 * Costruttore.
	 */
	public HomeFrame() {
		super();
		setGraphics();
		setListeners();
	}

	/**
	 * Imposta la grafica della finestra.
	 */
	private void setGraphics() {
		setTitle("IIIF Manifest Creator");
		setContentPane(contentPane);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setResizable(false);
		setMenu();
		pack();
		setLocationRelativeTo(null);
		setVisible(true);
	}

	/**
	 * Imposta il menu principale dell'applicazione.
	 */
	private void setMenu() {
		// Crea la barra dei menu.
		CustomMenuBar menuBar = new CustomMenuBar();
		setJMenuBar(menuBar);

		// Crea il menu 'File'.
		JMenu fileMenu = new JMenu("File");
		menuBar.add(fileMenu);
		// Costruisce il menu 'File'.
		CustomMenuItem infoItem = new CustomMenuItem("Informazioni");
		infoItem.addActionListener(e -> new InformationFrame());
		fileMenu.add(infoItem);
		fileMenu.addSeparator();
		CustomMenuItem exitItem = new CustomMenuItem("Esci");
		exitItem.addActionListener(e -> exitAction());
		fileMenu.add(exitItem);

		// Crea il menu 'Template'.
		JMenu templateMenu = new JMenu("Template");
		menuBar.add(templateMenu);
		// Costruisce il menu 'Template'.
		CustomMenuItem downloadTemplateItem =
			new CustomMenuItem("Scarica template...");
		downloadTemplateItem.addActionListener(e ->
			downloadTemplateAction());
		templateMenu.add(downloadTemplateItem);
	}

	/**
	 * Imposta i listener per i componenti grafici.
	 */
	private void setListeners() {
		protocolComboBox.addActionListener(e ->
			displayServerPathString());
		domainTextField.getDocument().addDocumentListener(
			new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) { changedUpdate(e); }
			@Override
			public void removeUpdate(DocumentEvent e) { changedUpdate(e); }
			@Override
			public void changedUpdate(DocumentEvent e)
			{ displayServerPathString(); }
		});
		radixTextField.getDocument().addDocumentListener(
			new DocumentListener() {
			@Override
			public void insertUpdate(DocumentEvent e) { changedUpdate(e); }
			@Override
			public void removeUpdate(DocumentEvent e) { changedUpdate(e); }
			@Override
			public void changedUpdate(DocumentEvent e)
			{ displayServerPathString(); }
		});
		selectFolderButton.addActionListener(e ->
			selectFolderAction());
		generateButton.addActionListener(e -> generateAction());
	}

	/**
	 * Costruisce la stringa completa del percorso URI base.
	 */
	private String getServerBaseURI() {
		String baseUri = protocolComboBox.getSelectedItem() + "://" +
			domainTextField.getText() + radixTextField.getText();
		if (!baseUri.endsWith("/")) {
			baseUri += "/";
		}
		return baseUri;
	}

	/**
	 * Mostra la stringa completa del percorso URI base.
	 */
	private void displayServerPathString() {
		setLabelWithLimit(pathLabel, "URI base: " + getServerBaseURI(),
			80);
	}

	/**
	 * Imposta il testo di un'etichetta.
	 * @param text Il testo da impostare.
	 * @param maxChars Il numero massimo di caratteri da mostrare.
	 */
	private void setLabelWithLimit(final JLabel label, final String text,
								   final int maxChars) {
		if (text.length() > maxChars) {
			label.setText(text.substring(0, maxChars) + "...");
			return;
		}
		label.setText(text);
	}

	/**
	 * Restituisce i file relativi alle schede DOCX nella cartella selezionata.
	 */
	private File[] getDOCXFiles() {
		FilenameFilter filter = (dir, name) -> name.toLowerCase()
			.endsWith(".docx");
		return sheetsFolder.listFiles(filter);
	}

	/**
	 * Permette all'utente di selezionare la cartella delle schede.
	 */
	private void selectFolderAction() {
		JFileChooser fileChooser = new JFileChooser();
		fileChooser.setDialogTitle("Scegli la cartella delle schede DOCX");
		fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

		int result = fileChooser.showOpenDialog(this);
		if (result != JFileChooser.APPROVE_OPTION) { return; }

		sheetsFolder = fileChooser.getSelectedFile();
		setLabelWithLimit(selectedFolderLabel,
			sheetsFolder.getAbsolutePath(), 47);
		selectedFolderLabel.setVisible(true);
		progressBar.setValue(0);
		progressLabel.setText("0/" + getDOCXFiles().length);
		generateButton.setEnabled(true);
	}

	/**
	 * Esce dall'applicazione.
	 * Il metodo è invocato alla selezione della relativa voce di menu.
	 */
	private void exitAction() {
		System.exit(0);
	}

	/**
	 * Salva il file del template nella directory passata come parametro.
	 * @param destination Il file di destinazione.
	 */
	private void saveFile(final File destination) {
		try (InputStream inputStream = getClass()
			.getResourceAsStream("/Template.docx")) {
			if (inputStream == null) {
				throw new Exception();
			}

			Files.copy(inputStream, destination.toPath(),
				StandardCopyOption.REPLACE_EXISTING);
			System.out.println("File salvato correttamente in: " +
				destination.getAbsolutePath());
		} catch (final Exception e) {
			Dialogs.showError("Errore durante il salvataggio del " +
				"template.", this);
		}
	}

	/**
	 * Scarica il template nella directory scelta dall'utente.
	 * Il metodo è invocato alla selezione della relativa voce di menu.
	 */
	private void downloadTemplateAction() {
		JFileChooser fileChooser = new JFileChooser();
		fileChooser.setDialogTitle("Scegli dove salvare il template");
		fileChooser.setSelectedFile(new File("Template.docx"));

		int result = fileChooser.showSaveDialog(this);
		if (result == JFileChooser.APPROVE_OPTION) {
			File destination = fileChooser.getSelectedFile();
			saveFile(destination);
			Dialogs.showInformation("Template salvato correttamente.",
				this);
		}
	}

	/**
	 * Genera i Manifest relativi alle schede DOCX.
	 */
	private void generateAction() {
		generateButton.setEnabled(false);

		JFileChooser fileChooser = new JFileChooser();
		fileChooser.setDialogTitle("Scegli la cartella di salvataggio");
		fileChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);

		int result = fileChooser.showOpenDialog(this);
		if (result != JFileChooser.APPROVE_OPTION) {
			generateButton.setEnabled(true);
			return;
		}

		File outputFolder = fileChooser.getSelectedFile();
		File[] docxFiles = getDOCXFiles();

		try {
			new FileProcessor(sheetsFolder, docxFiles, outputFolder,
				progressBar, progressLabel, getServerBaseURI()).execute();
			Dialogs.showInformation("Manifest generati con successo.",
				this);
		} catch (final Exception e) {
			Dialogs.showError(e.getMessage(), this);
		}

		generateButton.setEnabled(true);
		progressBar.setValue(0);
		progressLabel.setText("0/" + getDOCXFiles().length);
	}
}
