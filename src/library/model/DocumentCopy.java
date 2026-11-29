package library.model;

import java.io.Serializable;

/** Bản sao của một tài liệu (phía "N" trong quan hệ 1 - N). */
public class DocumentCopy implements Serializable {

    private static final long serialVersionUID = 1L;

    private String id;
    private String documentId;
    private CopyStatus status;

    public DocumentCopy() {
    }

    public DocumentCopy(String id, String documentId, CopyStatus status) {
        this.id = id;
        this.documentId = documentId;
        this.status = status;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getDocumentId() {
        return documentId;
    }

    public void setDocumentId(String documentId) {
        this.documentId = documentId;
    }

    public CopyStatus getStatus() {
        return status;
    }

    public void setStatus(CopyStatus status) {
        this.status = status;
    }

    @Override
    public String toString() {
        return String.format("%-12s | %-8s | %s", id, documentId, status.getLabel());
    }
}
