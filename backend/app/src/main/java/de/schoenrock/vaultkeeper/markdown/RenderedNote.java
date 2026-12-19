package de.schoenrock.vaultkeeper.markdown;

import java.util.List;

public record RenderedNote(String html, List<TocEntry> toc) {}
