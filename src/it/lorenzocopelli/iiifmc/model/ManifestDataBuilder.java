package it.lorenzocopelli.iiifmc.model;

import org.apache.commons.lang3.tuple.Pair;
import org.apache.commons.lang3.tuple.Triple;

import java.util.*;
import java.util.stream.Stream;

/**
 * Questa classe si occupa di generare la struttura che conterrà i dati dei
 * Manifest (e che verranno convertiti in JSON).
 */
public final class ManifestDataBuilder {
	/**
	 * Il dizionario con i dati del Manifest.
	 */
	private final Map<String, Object> data;
	/**
	 * Il nome da assegnare al manifest.
	 */
	private final String manifestName;

	/**
	 * Costruttore.
	 * @param docxFileName Il nome della scheda DOCX.
	 * @param metadata Il dizionario dei metadati.
	 * @param baseUri L'URI base del server.
	 * @param imageInfos Le informazioni sulle immagini associate alla scheda.
	 * @param postProducedBackground Flag per l'inclusione della nota di
	 * 	post-produzione dello sfondo.
	 * @param removedSupports Flag per l'inclusione della nota di rimozione dei
	 * 	supporti temporanei.
	 */
	public ManifestDataBuilder(final String docxFileName,
							   final Map<String, String> metadata,
							   final String baseUri,
							   final Map<String, Triple<Integer, Integer,
								   String>> imageInfos,
							   final boolean postProducedBackground,
							   final boolean removedSupports)
		throws Exception {
		// Crea gli array relativi ai campi multipli.
		System.out.println("Estrazione metadati da campi mutevoli...");
		String[] titoli = sanitizeArray(metadata.get("Titolo")
			.split("\\R"));
		String[] date = sanitizeArray(metadata.get("Data").split("\\R"));
		String[] oggetti = sanitizeArray(metadata.get("Oggetto")
			.split("\\R"));
		String[] materiali = sanitizeArray(metadata.get("Materiale")
			.split("\\R"));
		String[] dimensioni = sanitizeArray(metadata.get("Dimensioni")
			.split("\\R"));
		String[] iscrizioniTimbri = sanitizeArray(metadata
			.get("Iscrizioni e timbri").split("\\R"));
		String[] provenienze = sanitizeArray(metadata.get("Provenienza")
			.split("\\R"));
		String[] numeriInventario = sanitizeArray(metadata
			.get("Numero d'inventario").split("\\R"));
		String[] statiConservazione = sanitizeArray(metadata
			.get("Stato di conservazione").split("\\R"));
		String[] descrizioniBrevi = sanitizeArray(metadata.get("Descrizione")
			.split("\\R"));
		String[] urlsIIIF = sanitizeArray(metadata.get("URL IIIF")
			.split("\\R"));
		System.out.println(Arrays.toString(titoli));
		System.out.println(Arrays.toString(date));
		System.out.println(Arrays.toString(oggetti));
		System.out.println(Arrays.toString(materiali));
		System.out.println(Arrays.toString(dimensioni));
		System.out.println(Arrays.toString(iscrizioniTimbri));
		System.out.println(Arrays.toString(provenienze));
		System.out.println(Arrays.toString(numeriInventario));
		System.out.println(Arrays.toString(statiConservazione));
		System.out.println(Arrays.toString(descrizioniBrevi));
		System.out.println(Arrays.toString(urlsIIIF));
		System.out.println("Estratti dati da campi mutevoli.");

		// Verifica che i campi mutevoli contengano lo stesso numero di dati.
		// 'URL IIIF' è escluso perché il numero di elementi deve essere uguale
		// al numero di immagini nella cartella della serie.
		if (Stream.of(titoli, date, oggetti, materiali, dimensioni,
			iscrizioniTimbri, provenienze, numeriInventario, statiConservazione,
			descrizioniBrevi)
			// Controlla solo gli array non vuoti.
			.filter(arr -> arr.length > 0)
			.mapToInt(arr -> arr.length).distinct().count() > 1) {
			throw new Exception("I campi mutevoli per la scheda \"" +
				docxFileName + "\" non sono uniformi.");
		}

		// Controlla che il numero di URL IIIF coincida con il numero di
		// immagini nella cartella della serie.
		if (urlsIIIF.length != imageInfos.size()) {
			throw new Exception("Il numero di URL IIIF non coincide con il " +
				"numero di immagini della serie\nassociata alla scheda \"" +
				docxFileName + "\".");
		}

		// Estrae il numero di elementi della serie.
		int numItems = titoli.length;
		System.out.println("Numero di dati per campo mutevole: " + numItems +
			".");

		// Estrae numero d'inventario identificativo. Sarà anche quello
		// utilizzato per generare la miniatura.
		System.out.println("Estrazione numero inventario identificativo...");
		String iNID = "";
		for (int i = 0; i < numeriInventario.length; ++i) {
			// Si assicura che non ci siano spazi all'inizio o alla fine, e che
			// il numero di spazi tra una parola e l'altra sia uno. Inoltre,
			// rende la stringa lowercase per considerare anche il caso in cui
			// la x venga scritta in maiuscolo.
			if (numeriInventario[i].strip().replaceAll("\\s+",
				" ").toLowerCase().endsWith(" x")) {
				// Converte in maiuscolo (se la x è minuscola) per evitare di
				// dovere gestire più casi di sostituzione (maiuscolo e
				// minuscolo) e pulire la stringa con una sola operazione.
				String cleanStr = numeriInventario[i].toUpperCase()
					.replace(" X", "");
				numeriInventario[i] = cleanStr;
				iNID = cleanStr;
				break;
			}
		}
		if (iNID.isEmpty()) {
			throw new Exception("Nessun numero d'inventario marcato come " +
				"identificativo per la scheda \"" + docxFileName + "\".");
		}
		manifestName = iNID;
		System.out.println("Estratto numero inventario identificativo: " +
			iNID + ".");

		data = new LinkedHashMap<>();
		// Metadati globali.
		data.put("@context", "http://iiif.io/api/presentation/3/context.json");
		data.put("id", baseUri + iNID + ".json");
		data.put("type", "Manifest");
		data.put("label", Map.of("it", List.of(metadata.get("Serie"))));

		// Metadati globali.
		List<Object> meta = new ArrayList<>();
		for (final Map.Entry<String, String> entry : metadata.entrySet()) {
			// Esclude i campi mutevoli e i non metadati.
			if (entry.getKey().equals("Serie") ||
				entry.getKey().equals("Titolo") ||
				entry.getKey().equals("Data") ||
				entry.getKey().equals("Oggetto") ||
				entry.getKey().equals("Materiale") ||
				entry.getKey().equals("Dimensioni") ||
				entry.getKey().equals("Iscrizioni e timbri") ||
				entry.getKey().equals("Provenienza") ||
				entry.getKey().equals("Numero d'inventario") ||
				entry.getKey().equals("Stato di conservazione") ||
				entry.getKey().equals("Descrizione") ||
				entry.getKey().equals("Crediti") ||
				entry.getKey().equals("Diritti") ||
				entry.getKey().equals("URL IIIF")) {
				continue;
			}
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("label", Map.of("it", List.of(entry.getKey())));
			m.put("value", Map.of("it", List.of(entry.getValue())));
			meta.add(m);
		}

		// Aggiunge la nota di post-produzione, se necessario.
		if (postProducedBackground || removedSupports) {
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("label", Map.of("it", List.of("Note tecniche")));
			m.put("value", Map.of("it", List.of(
				(postProducedBackground ? "Le immagini presentano " +
					"interventi minimi di post-produzione sullo sfondo al " +
					"solo fine di migliorarne la leggibilità visiva. Le " +
					"opere non sono state alterate in alcun modo." : "") +
					(postProducedBackground && removedSupports ? " " : "") +
					(removedSupports ? "Alcuni supporti temporanei " +
						"utilizzati durante la scansione delle opere sono " +
						"stati rimossi digitalmente per garantire una " +
						"fruizione più chiara e fedele dei contenuti." : "")
			)));
			meta.add(m);
		}

		data.put("metadata", meta);

		// Required statement per crediti.
		Map<String, Object> requiredStatement = new LinkedHashMap<>();
		requiredStatement.put("label", Map.of("it", List.of("Crediti")));
		requiredStatement.put("value", Map.of("it",
			List.of(metadata.get("Crediti"))));
		data.put("requiredStatement", requiredStatement);

		// Diritti.
		data.put("rights", metadata.get("Diritti"));

		List<Map<String, Object>> items = new ArrayList<>();
		// Itera su tutti gli items.
		int canvasID = 1;
		for (int i = 0; i < numItems; ++i) {
			// Preleva il numero d'inventario dell'item attuale.
			String iNI = numeriInventario[i];
			// Itera sulla sequenza di immagini relative alla stessa opera.
			int j = 1;
			while (imageInfos.containsKey(iNI + "_" + j)) {
				// Preleva le informazioni sull'immagine.
				Triple<Integer, Integer, String> imgInfo =
					imageInfos.get(iNI + "_" + j);

				Map<String, Object> item = new LinkedHashMap<>();
				item.put("id", baseUri + iNID + "/canvas/" + canvasID);
				item.put("type", "Canvas");
				item.put("width", imgInfo.getLeft());
				item.put("height", imgInfo.getMiddle());
				item.put("label", Map.of("it", List.of(titoli[i])));

				// Metadati relativi al canvas.
				List<Object> iMeta = new ArrayList<>();
				Map<String, Object> mData = new LinkedHashMap<>();
				mData.put("label", Map.of("it", List.of("Data")));
				mData.put("value", Map.of("it", List.of(safeGet(date, i))));
				iMeta.add(mData);
				Map<String, Object> mOggetto = new LinkedHashMap<>();
				mOggetto.put("label", Map.of("it", List.of("Oggetto")));
				mOggetto.put("value", Map.of("it", List.of(safeGet(oggetti,
					i))));
				iMeta.add(mOggetto);
				Map<String, Object> mMateriale = new LinkedHashMap<>();
				mMateriale.put("label", Map.of("it", List.of(
					"Materiale")));
				mMateriale.put("value", Map.of("it", List.of(safeGet(
					materiali, i))));
				iMeta.add(mMateriale);
				Map<String, Object> mDimensioni = new LinkedHashMap<>();
				mDimensioni.put("label", Map.of("it", List.of(
					"Dimensioni")));
				mDimensioni.put("value", Map.of("it", List.of(safeGet(
					dimensioni, i))));
				iMeta.add(mDimensioni);
				Map<String, Object> mIscrTimbri = new LinkedHashMap<>();
				mIscrTimbri.put("label", Map.of("it", List.of(
					"Iscrizioni e timbri")));
				mIscrTimbri.put("value", Map.of("it", List.of(safeGet(
					iscrizioniTimbri, i))));
				iMeta.add(mIscrTimbri);
				Map<String, Object> mProvenienza = new LinkedHashMap<>();
				mProvenienza.put("label", Map.of("it", List.of(
					"Provenienza")));
				mProvenienza.put("value", Map.of("it", List.of(
					safeGet(provenienze, i))));
				iMeta.add(mProvenienza);
				Map<String, Object> mNumInventario = new LinkedHashMap<>();
				mNumInventario.put("label", Map.of("it", List.of(
					"Numero d'inventario")));
				mNumInventario.put("value", Map.of("it", List.of(safeGet(
					numeriInventario, i).replace("_", "/"))));
				iMeta.add(mNumInventario);
				Map<String, Object> mStatiConservazione = new LinkedHashMap<>();
				mStatiConservazione.put("label", Map.of("it", List.of(
					"Stato di conservazione")));
				mStatiConservazione.put("value", Map.of("it", List.of(
					safeGet(statiConservazione, i))));
				iMeta.add(mStatiConservazione);
				item.put("metadata", iMeta);

				// Sommario.
				item.put("summary", Map.of("it", List.of(safeGet(
					descrizioniBrevi, i))));

				// Pagina di annotazione.
				Map<String, Object> canvasItem = new LinkedHashMap<>();
				canvasItem.put("id", baseUri + iNID + "/canvas/" + canvasID +
					"/annotation-page");
				canvasItem.put("type", "AnnotationPage");

				// Annotazione.
				Map<String, Object> annotationPageItem = new LinkedHashMap<>();
				annotationPageItem.put("id", baseUri + iNID + "/canvas/" +
					canvasID + "/annotation/1");
				annotationPageItem.put("type", "Annotation");
				annotationPageItem.put("motivation", "painting");
				annotationPageItem.put("target", baseUri + iNID + "/canvas/" +
					canvasID);

				// Corpo annotazione.
				Map<String, Object> annotationBody = new LinkedHashMap<>();
				String iiifUrl = urlsIIIF[canvasID - 1];
				// Aggiunge un eventuale slash finale all'URL IIIF.
				if (!iiifUrl.endsWith("/")) {
					iiifUrl += "/";
				}
				annotationBody.put("id", iiifUrl + "full/max/0/default.jpg");
				annotationBody.put("type", "Image");
				annotationBody.put("format", imgInfo.getRight());
				annotationBody.put("width", imgInfo.getLeft());
				annotationBody.put("height", imgInfo.getMiddle());

				// Corpo servizio.
				Map<String, Object> bodyService = new LinkedHashMap<>();
				bodyService.put("id", iiifUrl.substring(0, iiifUrl.length() -
					1));
				bodyService.put("type", "ImageService2");
				bodyService.put("profile",
					"http://iiif.io/api/image/2/level1.json");

				// Scale di dimensioni.
				int[] sizeDividends = new int[]{32, 16, 8};
				List<Object> sizes = new ArrayList<>();
				for (final int sizeDividend : sizeDividends) {
					Map<String, Integer> s = new LinkedHashMap<>();
					s.put("width", imgInfo.getLeft() / sizeDividend);
					s.put("height", imgInfo.getMiddle() / sizeDividend);
					sizes.add(s);
				}
				bodyService.put("sizes", sizes);

				// Tiles.
				Map<String, Object> tiles = new LinkedHashMap<>();
				tiles.put("width", 256);
				tiles.put("height", 256);
				tiles.put("scaleFactors", List.of(1, 2, 4, 8, 16, 32));
				bodyService.put("tiles", List.of(tiles));

				annotationBody.put("service", List.of(bodyService));
				annotationPageItem.put("body", annotationBody);
				canvasItem.put("items", List.of(annotationPageItem));
				item.put("items", List.of(canvasItem));
				items.add(item);

				++j;
				++canvasID;
			}
		}

		data.put("items", items);
	}

	/**
	 * Sostituisce eventuali trattini con stringhe vuote. Successivamente, se
	 * l'array contiene solo stringhe vuote, le rimuove tutte
	 * @param array L'array di input.
	 * @return L'array pulito.
	 */
	private String[] sanitizeArray(String[] array) {
		array = Arrays.stream(array).map(s -> s.equals("-") ? "" : s)
			.toArray(String[]::new);
		boolean allEmpty = Arrays.stream(array).allMatch(String::isEmpty);
		if (!allEmpty) { return array; }
		return Arrays.stream(array).filter(s -> !s.isEmpty())
			.toArray(String[]::new);
	}

	/**
	 * Helper per accedere in modo sicuro agli elementi di un array di stringhe.
	 * Se l'elemento indicato da index non esiste, viene restituita la stringa
	 * vuota.
	 * @param arr L'array di stringhe in cui cercare.
	 * @param index L'indice dell'elemento desiderato.
	 * @return L'elemento in posizione index se presente, altrimenti la stringa
	 * vuota.
	 */
	private String safeGet(final String[] arr, final int index) {
		return (index >= 0 && index < arr.length) ? arr[index] : "";
	}

	/**
	 * Restituisce i dati del Manifest.
	 * @return Il dizionario con i dati del Manifest.
	 */
	public Pair<Map<String, Object>, String> getData() {
		return new Pair<>() {
			@Override
			public Map<String, Object> getLeft() { return data; }
			@Override
			public String getRight() { return manifestName; }
			@Override
			public String setValue(String value) { return ""; }
		};
	}
}
