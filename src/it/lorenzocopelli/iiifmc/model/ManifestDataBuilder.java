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
							   final Triple<Integer, Integer, String>imageInfo,
							   final String imageName) {
		data = new LinkedHashMap<>();
		data.put("@context", "http://iiif.io/api/presentation/3/context.json");
		data.put("id", baseUri + "manifest/" +
			metadata.get("Numero d'inventario"));
		data.put("type", "Manifest");
		data.put("labels", Map.of("it", List.of(metadata.get("Titolo"))));

		List<Object> meta = new ArrayList<>();
		// Aggiunge tutti i metadati.
		for (final Map.Entry<String, String> entry : metadata.entrySet()) {
			// Esclude titolo e descrizione breve dai metadati.
			if (entry.getKey().equals("Titolo") ||
				entry.getKey().equals("Descrizione breve per VT")) {
				continue;
			}
			Map<String, Object> m = new LinkedHashMap<>();
			m.put("label", Map.of("it", List.of(entry.getKey())));
			m.put("value", Map.of("it", List.of(entry.getValue())));
			meta.add(m);
		}
		data.put("metadata", meta);

		data.put("summary", Map.of("it", List.of(metadata
			.getOrDefault("Descrizione breve per VT", ""))));
		data.put("rights", metadata.getOrDefault("Diritti", ""));

		Map<String, Object> item = new LinkedHashMap<>();
		item.put("id", baseUri + "manifest/" +
			metadata.get("Numero d'inventario") + "/canvas/1");
		item.put("type", "Canvas");
		item.put("label", Map.of("it", List.of(metadata.get("Titolo"))));
		item.put("width", imageInfo.getLeft());
		item.put("height", imageInfo.getMiddle());

		Map<String, Object> canvasItem = new LinkedHashMap<>();
		canvasItem.put("id", baseUri + "manifest/" +
			metadata.get("Numero d'inventario") + "/canvas/1/annotation-page");
		canvasItem.put("type", "AnnotationPage");

		Map<String, Object> annotationPageItem = new LinkedHashMap<>();
		annotationPageItem.put("id", baseUri + "manifest/" +
			metadata.get("Numero d'inventario") + "/canvas/1/annotation/1");
		annotationPageItem.put("type", "Annotation");
		annotationPageItem.put("motivation", "painting");
		annotationPageItem.put("target", baseUri + "manifest/" +
			metadata.get("Numero d'inventario") + "/canvas/1");

		Map<String, Object> body = new LinkedHashMap<>();
		body.put("id", baseUri + imageName);
		body.put("type", "Image");
		body.put("format", imageInfo.getRight());
		body.put("width", imageInfo.getLeft());
		body.put("height", imageInfo.getMiddle());
		annotationPageItem.put("body", body);

		canvasItem.put("items", List.of(annotationPageItem));

		item.put("items", List.of(canvasItem));

		data.put("items", List.of(item));
	}

	/**
	 * Restituisce i dati del Manifest.
	 * @return Il dizionario con i dati del Manifest.
	 */
	public Map<String, Object> getData() {
		return data;
	}
}
