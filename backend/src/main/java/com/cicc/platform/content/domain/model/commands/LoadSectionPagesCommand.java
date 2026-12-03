package com.cicc.platform.content.domain.model.commands;

import com.cicc.platform.content.domain.model.valueobjects.PageFile;

import java.util.List;

/**
 * Command to load the theory files of the menu, like {@code load_pages} in Django.
 *
 * @param files the files read
 * @param force true to replace also the pages edited by the Editor
 */
public record LoadSectionPagesCommand(List<PageFile> files, boolean force) {
    public LoadSectionPagesCommand {
        files = files == null ? List.of() : List.copyOf(files);
    }
}
