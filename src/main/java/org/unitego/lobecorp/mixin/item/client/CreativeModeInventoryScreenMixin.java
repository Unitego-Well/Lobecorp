package org.unitego.lobecorp.mixin.item.client;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.unitego.lobecorp.api.creative.CreativeTabLayout;
import org.unitego.lobecorp.client.item.creative.CreativeTabView;
import org.unitego.lobecorp.registry.translation.CreativeTabTranslationKeys;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin extends AbstractContainerScreen<CreativeModeInventoryScreen.ItemPickerMenu> {

	@Unique private static final int LOBECORP_FILTERS_PER_PAGE = 5;
	@Unique private static final int LOBECORP_BUTTON_HEIGHT = 17;
	@Unique private static final int LOBECORP_BUTTON_WIDTH = 23;

	@Shadow private static CreativeModeTab selectedTab;
	@Shadow private EditBox searchBox;
	@Shadow private float scrollOffs;
	@Shadow private boolean hasClickedOutside;
	@Unique private final Map<CreativeModeTab, CreativeTabView> lobecorp$views = new IdentityHashMap<>();
	@Unique private final List<Button> lobecorp$buttons = new ArrayList<>();

	protected CreativeModeInventoryScreenMixin(CreativeModeInventoryScreen.ItemPickerMenu menu, Inventory inventory, Component title) {
		super(menu, inventory, title);
	}

	@Shadow
	private void refreshSearchResults() {
		throw new AssertionError();
	}

	@Inject(method = "refreshSearchResults", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/client/gui/screens/inventory/CreativeModeInventoryScreen$ItemPickerMenu;scrollTo(F)V"))
	private void lobecorp$applyLayout(CallbackInfo ci) {
		var view = lobecorp$view();
		if (view != null) {
			var display = view.display(selectedTab.getDisplayItems(), menu.items, searchBox.getValue());
			menu.items.clear();
			menu.items.addAll(display);
		}
	}

	@Inject(method = "selectTab", at = @At("TAIL"))
	private void lobecorp$selectTab(CreativeModeTab tab, CallbackInfo ci) {
		lobecorp$refreshButtons();
	}

	@ModifyExpressionValue(method = "preeditUpdated", at = @At(value = "INVOKE",
			target = "Lnet/minecraft/world/item/CreativeModeTab;getType()Lnet/minecraft/world/item/CreativeModeTab$Type;"))
	private CreativeModeTab.Type lobecorp$enableSearchComposition(CreativeModeTab.Type type) {
		return lobecorp$view() == null ? type : CreativeModeTab.Type.SEARCH;
	}

	@Inject(method = "slotClicked", at = @At("HEAD"), cancellable = true)
	private void lobecorp$clickGroup(Slot slot, int slotId, int buttonNum, ContainerInput containerInput, CallbackInfo ci) {
		var view = lobecorp$view();
		if (view == null || slot == null || !view.isHeader(slot.getItem())) {
			return;
		}
		ci.cancel();
		if ((containerInput == ContainerInput.PICKUP || containerInput == ContainerInput.QUICK_MOVE)
				&& buttonNum == 0 && menu.getCarried().isEmpty()) {
			int oldRow = Math.round(scrollOffs * lobecorp$rowCount());
			view.toggle(slot.getItem());
			refreshSearchResults();
			int rows = lobecorp$rowCount();
			scrollOffs = rows == 0 ? 0 : (float) Math.min(oldRow, rows) / rows;
			menu.scrollTo(scrollOffs);
		}
	}

	@Inject(method = "getTooltipFromContainerItem", at = @At("HEAD"), cancellable = true)
	private void lobecorp$groupTooltip(ItemStack itemStack, CallbackInfoReturnable<List<Component>> cir) {
		var view = lobecorp$view();
		if (view != null && view.isHeader(itemStack)) {
			cir.setReturnValue(view.tooltip(itemStack));
		}
	}

	@Inject(method = "extractRenderState", at = @At("TAIL"))
	private void lobecorp$drawGroupMarkers(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
		var view = lobecorp$view();
		if (view == null || !searchBox.getValue().isBlank()) {
			return;
		}
		for (var slot : menu.slots) {
			var stack = slot.getItem();
			if (view.isHeader(stack)) {
				graphics.text(font, view.isExpanded(stack) ? "−" : "+", leftPos + slot.x + 10, topPos + slot.y + 9, -1, true);
			}
		}
	}

	@Inject(method = "hasClickedOutside", at = @At("HEAD"), cancellable = true)
	private void lobecorp$keepCarriedOnSidebar(double mx, double my, int xo, int yo, CallbackInfoReturnable<Boolean> cir) {
		if (lobecorp$buttons.stream().anyMatch(button -> button.isMouseOver(mx, my))) {
			hasClickedOutside = false;
			cir.setReturnValue(false);
		}
	}

	@Unique
	private CreativeTabView lobecorp$view() {
		if (selectedTab == null || !selectedTab.hasSearchBar()) {
			return null;
		}
		var existing = lobecorp$views.get(selectedTab);
		if (existing != null) {
			return existing;
		}
		return CreativeTabLayout.find(selectedTab)
				.map(layout -> lobecorp$views.computeIfAbsent(selectedTab, _ -> new CreativeTabView(layout))).orElse(null);
	}

	@Unique
	private void lobecorp$refreshButtons() {
		lobecorp$buttons.forEach(this::removeWidget);
		lobecorp$buttons.clear();
		var view = lobecorp$view();
		if (view == null || view.filters().isEmpty()) {
			return;
		}
		var filters = view.filters();
		lobecorp$addFilterButton(view, 0, 0, Component.literal("*"), CreativeTabTranslationKeys.ALL);
		int start = view.filterPage() * LOBECORP_FILTERS_PER_PAGE;
		int end = Math.min(start + LOBECORP_FILTERS_PER_PAGE, filters.size());
		for (int index = start; index < end; index++) {
			var filter = filters.get(index);
			lobecorp$addFilterButton(view, index - start + 1, index + 1, filter.label(), filter.title());
		}
		if (start > 0) {
			lobecorp$addPageButton(view, 6, -1, "▲");
		}
		if (end < filters.size()) {
			lobecorp$addPageButton(view, 7, 1, "▼");
		}
	}

	@Unique
	private void lobecorp$addFilterButton(CreativeTabView view, int row, int index, Component label, Component title) {
		var message = view.filterIndex() == index ? Component.literal("[").append(label).append("]") : label;
		var button = Button.builder(message, _ -> {
			view.selectFilter(index);
			refreshSearchResults();
			lobecorp$updateFilterLabels(view);
			searchBox.setFocused(true);
		}).tooltip(Tooltip.create(title));
		lobecorp$addSidebarButton(button, row);
	}

	@Unique
	private void lobecorp$updateFilterLabels(CreativeTabView view) {
		int start = view.filterPage() * LOBECORP_FILTERS_PER_PAGE;
		int count = Math.min(LOBECORP_FILTERS_PER_PAGE, view.filters().size() - start);
		lobecorp$buttons.getFirst().setMessage(view.filterIndex() == 0 ? Component.literal("[*]") : Component.literal("*"));
		for (int index = 0; index < count; index++) {
			var label = view.filters().get(start + index).label();
			var message = view.filterIndex() == start + index + 1 ? Component.literal("[").append(label).append("]") : label;
			lobecorp$buttons.get(index + 1).setMessage(message);
		}
	}

	@Unique
	private void lobecorp$addPageButton(CreativeTabView view, int row, int direction, String text) {
		lobecorp$addSidebarButton(Button.builder(Component.literal(text), _ -> {
			view.setFilterPage(view.filterPage() + direction);
			lobecorp$refreshButtons();
		}), row);
	}

	@Unique
	private void lobecorp$addSidebarButton(Button.Builder button, int row) {
		int left = Math.max(0, leftPos - LOBECORP_BUTTON_WIDTH - 3);
		int top = topPos + row * (LOBECORP_BUTTON_HEIGHT + 1);
		lobecorp$buttons.add(addRenderableWidget(button.bounds(left, top, LOBECORP_BUTTON_WIDTH, LOBECORP_BUTTON_HEIGHT).build()));
	}

	@Unique
	private int lobecorp$rowCount() {
		return Math.max(0, (menu.items.size() + 8) / 9 - 5);
	}
}
