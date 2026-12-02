package com.cicc.platform.content.domain.model.aggregates;

import com.cicc.platform.content.domain.model.commands.UpdateSectionPageCommand;
import com.cicc.platform.content.domain.model.entities.SectionBlock;
import com.cicc.platform.content.domain.model.valueobjects.PageOrigin;
import com.cicc.platform.shared.domain.model.aggregates.AbstractDomainAggregateRoot;
import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Section page aggregate root: the theory of one entry of the menu (decision of T12).
 * <p>
 *     There is one page for each slug of the menu. It has an introduction and ordered blocks, all
 *     in safe HTML, and keeps the plain text for the search. Its stable key is the slug.
 * </p>
 */
@Getter
public class SectionPage extends AbstractDomainAggregateRoot<SectionPage> {
    private Long id;
    private String slug;
    private String title;
    private SafeHtml introHtml;
    private String intro;
    private PageOrigin origin;
    private String sourceHash;
    private Long updatedByUserId;
    private Date updatedAt;
    private List<SectionBlock> blocks;

    protected SectionPage() {
        this.blocks = new ArrayList<>();
    }

    /**
     * An empty page for a section of the menu.
     */
    public static SectionPage empty(String slug, String title) {
        var page = new SectionPage();
        page.slug = slug;
        page.title = title;
        page.introHtml = SafeHtml.empty();
        page.intro = "";
        page.origin = PageOrigin.EMPTY;
        page.sourceHash = "";
        return page;
    }

    public static SectionPage reconstitute(Long id, String slug, String title, SafeHtml introHtml, String intro,
                                           PageOrigin origin, String sourceHash, Long updatedByUserId, Date updatedAt,
                                           List<SectionBlock> blocks) {
        var page = new SectionPage();
        page.id = id;
        page.slug = slug;
        page.title = title;
        page.introHtml = introHtml;
        page.intro = intro;
        page.origin = origin;
        page.sourceHash = sourceHash == null ? "" : sourceHash;
        page.updatedByUserId = updatedByUserId;
        page.updatedAt = updatedAt;
        page.blocks = new ArrayList<>(blocks);
        return page;
    }

    /**
     * Replaces title, introduction and blocks with what an editor wrote.
     *
     * @param command the update
     * @param userId who edited it
     * @return the updated page
     */
    public SectionPage edit(UpdateSectionPageCommand command, Long userId) {
        this.title = command.title().strip();
        this.introHtml = new SafeHtml(command.introHtml());
        this.intro = this.introHtml.text();
        this.origin = PageOrigin.ADMIN;
        this.updatedByUserId = userId;
        var newBlocks = new ArrayList<SectionBlock>();
        for (int i = 0; i < command.blocks().size(); i++) {
            var block = command.blocks().get(i);
            newBlocks.add(new SectionBlock(null, block.title(), block.bodyHtml(), i + 1));
        }
        this.blocks = newBlocks;
        return this;
    }

    /**
     * Whether there is no theory to show.
     */
    /**
     * Whether a file of theory should be loaded on this page, like load_pages in Django: a page
     * edited by the Editor is kept unless {@code force}, and a file that did not change since the
     * last load is not written again.
     *
     * @param hash SHA-256 of the file
     * @param force true to replace also the edited pages
     * @return true when the file should be loaded
     */
    public boolean acceptsFile(String hash, boolean force) {
        if (force) {
            return true;
        }
        if (origin == PageOrigin.ADMIN) {
            return false;
        }
        return !(origin == PageOrigin.FILE && hash.equals(sourceHash));
    }

    /**
     * Replaces the theory with the content of a file. The origin becomes FILE.
     *
     * @param title the title, or the name in the menu when the file has none
     * @param introHtml the introduction
     * @param blocks title and HTML of each block, in order
     * @param hash SHA-256 of the file
     * @return the page
     */
    public SectionPage loadFromFile(String title, String introHtml, List<String[]> blocks, String hash) {
        this.title = title;
        this.introHtml = new SafeHtml(introHtml);
        this.intro = this.introHtml.text();
        this.origin = PageOrigin.FILE;
        this.sourceHash = hash;
        this.updatedByUserId = null;
        var newBlocks = new ArrayList<SectionBlock>();
        for (int i = 0; i < blocks.size(); i++) {
            newBlocks.add(new SectionBlock(null, blocks.get(i)[0], blocks.get(i)[1], i + 1));
        }
        this.blocks = newBlocks;
        return this;
    }

    public boolean isEmpty() {
        return introHtml.isEmpty() && blocks.isEmpty();
    }

    /**
     * Whether the text appears in the title, the introduction or a block, ignoring case.
     */
    public boolean contains(String text) {
        var needle = text.toLowerCase();
        return title.toLowerCase().contains(needle)
                || intro.toLowerCase().contains(needle)
                || blocks.stream().anyMatch(block -> block.getTitle().toLowerCase().contains(needle)
                        || block.getBody().toLowerCase().contains(needle));
    }
}
