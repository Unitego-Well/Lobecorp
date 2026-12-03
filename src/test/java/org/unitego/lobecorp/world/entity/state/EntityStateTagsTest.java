package org.unitego.lobecorp.world.entity.state;

import net.minecraft.world.entity.Entity;
import org.junit.jupiter.api.Test;
import org.unitego.lobecorp.registry.world.LcAttachmentTypes;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;

public class EntityStateTagsTest {
	@Test
	public void overlappingLeasesCanCloseOutOfOrderAndOnlyReleaseOnce() {
		var attachment = new EntityStateAttachment();
		var key = EntityStateTags.key("damage.color.red");
		var first = new EntityStateTags.Lease(attachment, key);
		var second = new EntityStateTags.Lease(attachment, key);
		var third = new EntityStateTags.Lease(attachment, key);

		assertTrue(attachment.hasTag(key));
		assertFalse(attachment.hasTag(EntityStateTags.key("damage.color")));
		second.close();
		second.close();
		first.close();
		assertTrue(attachment.hasTag(key));
		third.close();
		assertFalse(attachment.hasTag(key));
		assertEquals(0, attachment.revision());
		assertTrue(attachment.stacks().isEmpty());
		assertFalse(attachment.takeDirty());
	}

	@Test
	public void queryingEntityWithoutAttachmentOnlyReadsExistingData() {
		var entity = mock(Entity.class);
		assertFalse(EntityStateTags.has(entity, EntityStateTags.key("state.test")));
		verify(entity).getExistingDataOrNull(LcAttachmentTypes.ENTITY_STATES);
		verifyNoMoreInteractions(entity);
	}
}
