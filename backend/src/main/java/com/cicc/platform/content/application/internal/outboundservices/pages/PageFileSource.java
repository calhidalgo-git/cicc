package com.cicc.platform.content.application.internal.outboundservices.pages;

import com.cicc.platform.content.domain.model.valueobjects.PageFile;

import java.util.List;

/**
 * Where the theory files of the menu come from.
 */
public interface PageFileSource {
    /**
     * @return the files, one per section; empty when there are none
     * @throws IllegalArgumentException when two files are for the same section or a block has no title
     */
    List<PageFile> files();
}
