package it.lorenzocopelli.iiifmc.model;

import org.apache.commons.lang3.tuple.Triple;

import java.util.*;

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
	 * Costruttore.
	 * @param metadata Il dizionario dei metadati.
	 * @param baseUri L'URI base del server.
	 * @param imageInfo Le informazioni sull'immagine associata alla scheda.
	 */
	public ManifestDataBuilder(final Map<String, String> metadata,
							   final String baseUri,
							   final Triple<Integer, Integer,
								   String>imageInfo) {
		data = new LinkedHashMap<>();
		data.put("@context", "http://iiif.io/api/presentation/3/context.json");
		data.put("id", baseUri + metadata.get("Numero d'inventario") + ".json");
		data.put("type", "Manifest");
		data.put("labels", Map.of("it", List.of(metadata.get("Titolo"))));
		data.put("summary", Map.of("it", List.of(metadata
			.getOrDefault("Descrizione breve per VT", ""))));

		Map<String, Object> requiredStatement = new LinkedHashMap<>();
		requiredStatement.put("label", Map.of("it", List.of("Crediti")));
		requiredStatement.put("value", Map.of("it",
			List.of(metadata.get("Crediti"))));
		data.put("requiredStatement", requiredStatement);

		data.put("rights", metadata.getOrDefault("Diritti",
			""));

		Map<String, Object> item = new LinkedHashMap<>();
		item.put("id", baseUri + metadata.get("Numero d'inventario") +
			"/canvas/1");
		item.put("type", "Canvas");
		item.put("width", imageInfo.getLeft());
		item.put("height", imageInfo.getMiddle());
		item.put("label", Map.of("it", List.of(metadata.get("Titolo"))));

		List<Object> meta = new ArrayList<>();
		// Aggiunge tutti i metadati.
		for (final Map.Entry<String, String> entry : metadata.entrySet()) {
			// Esclude i non-metadati.
			if (entry.getKey().equals("Titolo") ||
				entry.getKey().equals("Descrizione breve per VT") ||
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
		item.put("metadata", meta);

		item.put("summary", Map.of("it", List.of(metadata
			.getOrDefault("Descrizione breve per VT", ""))));
		item.put("requiredStatement", requiredStatement);
		item.put("rights", metadata.getOrDefault("Diritti",
			""));

		data.put("items", List.of(item));

		Map<String, Object> canvasItem = new LinkedHashMap<>();
		canvasItem.put("id", baseUri + metadata.get("Numero d'inventario") +
			"/canvas/1/annotation-page");
		canvasItem.put("type", "AnnotationPage");

		Map<String, Object> annotationPageItem = new LinkedHashMap<>();
		annotationPageItem.put("id", baseUri +
			metadata.get("Numero d'inventario") + "/canvas/1/annotation/1");
		annotationPageItem.put("type", "Annotation");
		annotationPageItem.put("motivation", "painting");
		annotationPageItem.put("target", baseUri +
			metadata.get("Numero d'inventario") + "/canvas/1");

		Map<String, Object> annotationBody = new LinkedHashMap<>();
		String iiifUrl = metadata.get("URL IIIF");
		if (!iiifUrl.endsWith("/")) {
			iiifUrl += "/";
		}
		annotationBody.put("id", iiifUrl + "full/max/0/default.jpg");
		annotationBody.put("type", "Image");
		annotationBody.put("format", imageInfo.getRight());
		annotationBody.put("width", imageInfo.getLeft());
		annotationBody.put("height", imageInfo.getMiddle());

		Map<String, Object> bodyService = new LinkedHashMap<>();
		bodyService.put("id", iiifUrl.substring(0, iiifUrl.length() - 1));
		bodyService.put("type", "ImageService2");
		bodyService.put("profile", "http://iiif.io/api/image/2/level1.json");

		int[] sizeDividends = new int[]{32, 16, 8};
		List<Object> sizes = new ArrayList<>();
		for (final int sizeDividend : sizeDividends) {
			Map<String, Integer> s = new LinkedHashMap<>();
			s.put("width", imageInfo.getLeft() / sizeDividend);
			s.put("height", imageInfo.getMiddle() / sizeDividend);
			sizes.add(s);
		}
		bodyService.put("sizes", sizes);

		Map<String, Object> tiles = new LinkedHashMap<>();
		tiles.put("width", 256);
		tiles.put("height", 256);
		tiles.put("scaleFactors", List.of(1, 2, 4, 8, 16, 32));
		bodyService.put("tiles", List.of(tiles));

		annotationBody.put("service", List.of(bodyService));

		annotationPageItem.put("body", annotationBody);

		canvasItem.put("items", List.of(annotationPageItem));

		item.put("items", List.of(canvasItem));
	}

	/**
	 * Restituisce i dati del Manifest.
	 * @return Il dizionario con i dati del Manifest.
	 */
	public Map<String, Object> getData() {
		return data;
	}
}
