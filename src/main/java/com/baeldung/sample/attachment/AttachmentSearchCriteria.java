package com.baeldung.sample.attachment;

import com.baeldung.sample.common.Strings;

public record AttachmentSearchCriteria(String text, AttachmentStatus status) {

    public static AttachmentSearchCriteria of(String text, String status) {
        return new AttachmentSearchCriteria(Strings.trimToNull(text), Strings.isBlank(status) ? null : AttachmentStatus.parse(status));
    }

    public static AttachmentSearchCriteria all() {
        return new AttachmentSearchCriteria(null, null);
    }

    public boolean matches(Attachment entity) {
        if (status != null && entity.status() != status) {
            return false;
        }
        if (Strings.isBlank(text)) {
            return true;
        }
        return Strings.containsIgnoreCase(entity.fileName(), text) ||
                Strings.containsIgnoreCase(entity.contentType(), text) ||
                Strings.containsIgnoreCase(entity.checksum(), text);
    }

}
