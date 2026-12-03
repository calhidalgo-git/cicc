package com.cicc.platform.content.infrastructure.persistence.jpa.assemblers;

import com.cicc.platform.content.domain.model.aggregates.SectionPage;
import com.cicc.platform.content.domain.model.entities.SectionBlock;
import com.cicc.platform.content.infrastructure.persistence.jpa.entities.SectionBlockPersistenceEntity;
import com.cicc.platform.content.infrastructure.persistence.jpa.entities.SectionPagePersistenceEntity;
import com.cicc.platform.shared.domain.model.valueobjects.SafeHtml;

public final class SectionPagePersistenceAssembler {
    private SectionPagePersistenceAssembler() {
    }

    public static SectionPage toDomainFromPersistence(SectionPagePersistenceEntity entity) {
        if (entity == null) return null;
        var blocks = entity.getBlocks().stream()
                .map(block -> new SectionBlock(block.getId(), block.getTitle(), block.getBodyHtml(), block.getPosition()))
                .toList();
        return SectionPage.reconstitute(entity.getId(), entity.getSlug(), entity.getTitle(), new SafeHtml(entity.getIntroHtml()),
                entity.getIntro(), entity.getOrigin(), entity.getSourceHash(), entity.getUpdatedByUserId(), entity.getUpdatedAt(), blocks);
    }

    /**
     * Copies the page onto the managed entity, replacing its blocks.
     */
    public static SectionPagePersistenceEntity toPersistenceFromDomain(SectionPage page, SectionPagePersistenceEntity entity) {
        entity.setSlug(page.getSlug());
        entity.setTitle(page.getTitle());
        entity.setIntroHtml(page.getIntroHtml().html());
        entity.setIntro(page.getIntro());
        entity.setOrigin(page.getOrigin());
        entity.setSourceHash(page.getSourceHash());
        entity.setUpdatedByUserId(page.getUpdatedByUserId());
        entity.getBlocks().clear();
        for (var block : page.getBlocks()) {
            var blockEntity = new SectionBlockPersistenceEntity();
            blockEntity.setPage(entity);
            blockEntity.setTitle(block.getTitle());
            blockEntity.setBodyHtml(block.getBodyHtml().html());
            blockEntity.setBody(block.getBody());
            blockEntity.setPosition(block.getPosition());
            entity.getBlocks().add(blockEntity);
        }
        return entity;
    }
}
