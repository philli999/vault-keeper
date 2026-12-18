package de.schoenrock.vaultkeeper.api;

import de.schoenrock.vaultkeeper.vault.AttachmentStore;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.Duration;

@RestController
@RequestMapping("/api/attachments")
class AttachmentController {

    private final AttachmentStore attachments;

    AttachmentController(AttachmentStore attachments) {
        this.attachments = attachments;
    }

    @GetMapping("/{*name}")
    ResponseEntity<Resource> get(@PathVariable String name) {
        return attachments.find(name.substring(1))
                .map(path -> ResponseEntity.ok()
                        .contentType(MediaTypeFactory.getMediaType(path.getFileName().toString())
                                .orElse(MediaType.APPLICATION_OCTET_STREAM))
                        .cacheControl(CacheControl.maxAge(Duration.ofHours(1)).cachePrivate())
                        .body((Resource) new FileSystemResource(path)))
                .orElse(ResponseEntity.notFound().build());
    }
}
