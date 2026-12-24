package com.rassini.poliza.contrato.storage;

/**
 * Puerto de almacenamiento documental real para expediente electrónico TR-03.
 * En LOCAL/Sprint 3 usa almacenamiento físico configurado en app.storage.documents-path;
 * reemplazable por SharePoint/Azure Blob en fases posteriores sin cambiar servicios de negocio.
 */
public interface DocumentStoragePort {

    String store(String relativeSubdir, String originalFilename, byte[] content);

    byte[] load(String storedPath);

    boolean exists(String storedPath);
}
