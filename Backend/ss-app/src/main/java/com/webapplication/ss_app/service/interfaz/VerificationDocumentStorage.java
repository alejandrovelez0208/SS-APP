package com.webapplication.ss_app.service.interfaz;

import org.springframework.web.multipart.MultipartFile;

/**
 * Almacenamiento privado de documentos de verificación.
 *
 * <p>
 * Es una pieza separada del almacenamiento público de fotos: un documento de
 * identidad nunca debe compartir bucket ni URL con el catálogo.
 */
public interface VerificationDocumentStorage {

	String store(MultipartFile file, String prefix);

	byte[] read(String storageKey);

	void delete(String storageKey);
}
