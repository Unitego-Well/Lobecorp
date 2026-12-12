package org.unitego.lobecorp.client.item.creative;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Unit;
import net.minecraft.world.item.ItemStack;
import org.unitego.lobecorp.api.creative.CreativeTabLayout;
import org.unitego.lobecorp.registry.translation.CreativeTabTranslationKeys;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class CreativeTabView {

	private final CreativeTabLayout layout;
	private final Set<Object> expanded = new HashSet<>();
	private final Map<ItemStack, GroupRows> headers = new IdentityHashMap<>();
	private int filterIndex;
	private int filterPage;

	public CreativeTabView(CreativeTabLayout layout) {
		this.layout = layout;
	}

	public List<CreativeTabLayout.Filter> filters() {
		return layout.filters();
	}

	public int filterIndex() {
		return filterIndex;
	}

	public void selectFilter(int index) {
		filterIndex = index;
	}

	public int filterPage() {
		return filterPage;
	}

	public void setFilterPage(int page) {
		filterPage = page;
	}

	public boolean isHeader(ItemStack stack) {
		return headers.containsKey(stack);
	}

	public boolean isExpanded(ItemStack header) {
		return expanded.contains(headers.get(header).group.key());
	}

	public void toggle(ItemStack header) {
		var key = headers.get(header).group.key();
		if (!expanded.remove(key)) {
			expanded.add(key);
		}
	}

	public List<Component> tooltip(ItemStack header) {
		var rows = headers.get(header);
		var hint = CreativeTabTranslationKeys.groupHint(isExpanded(header), rows.members.size());
		return List.of(rows.group.title(), hint);
	}

	public List<ItemStack> display(Collection<ItemStack> source, Collection<ItemStack> nativeResults, String query) {
		headers.clear();
		var term = query.strip().toLowerCase(Locale.ROOT);
		if (!term.isEmpty()) {
			return search(source, nativeResults, term);
		}

		var result = new ArrayList<ItemStack>();
		var groups = new LinkedHashMap<Object, GroupRows>();
		for (var stack : source) {
			if (!matchesFilter(stack)) {
				continue;
			}
			var group = layout.group(stack);
			if (group.isEmpty()) {
				result.add(stack);
				continue;
			}
			var bucket = groups.computeIfAbsent(group.get().key(), _ -> new GroupRows(group.get(), result.size()));
			if (bucket.members.isEmpty()) {
				var header = stack.copyWithCount(1);
				header.set(DataComponents.CREATIVE_SLOT_LOCK, Unit.INSTANCE);
				headers.put(header, bucket);
				result.add(header);
			}
			bucket.members.add(stack);
		}
		for (var group : groups.sequencedValues().reversed()) {
			if (expanded.contains(group.group.key())) {
				result.addAll(group.index + 1, group.members);
			}
		}
		return result;
	}

	private List<ItemStack> search(Collection<ItemStack> source, Collection<ItemStack> nativeResults, String term) {
		var result = new ArrayList<ItemStack>();
		var seen = new IdentityHashMap<ItemStack, Boolean>();
		for (var stack : nativeResults) {
			if (matchesFilter(stack) && seen.put(stack, true) == null) {
				result.add(stack);
			}
		}
		if (!term.startsWith("#")) {
			for (var stack : source) {
				if (!seen.containsKey(stack) && matchesFilter(stack) && matchesExtraTerms(stack, term)) {
					seen.put(stack, true);
					result.add(stack);
				}
			}
		}
		return result;
	}

	private boolean matchesExtraTerms(ItemStack stack, String term) {
		int colon = term.indexOf(':');
		if (colon >= 0) {
			var namespace = term.substring(0, colon).strip();
			if (!BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().contains(namespace)) {
				return false;
			}
			term = term.substring(colon + 1).strip();
		}
		var keyword = term;
		return layout.searchTerms(stack).stream().anyMatch(text -> text.toLowerCase(Locale.ROOT).contains(keyword))
				|| layout.group(stack).map(group -> group.title().getString().toLowerCase(Locale.ROOT).contains(keyword)).orElse(false);
	}

	private boolean matchesFilter(ItemStack stack) {
		return filterIndex == 0 || layout.filters().get(filterIndex - 1).matches().test(stack);
	}

	private static final class GroupRows {
		private final CreativeTabLayout.Group group;
		private final int index;
		private final List<ItemStack> members = new ArrayList<>();

		private GroupRows(CreativeTabLayout.Group group, int index) {
			this.group = group;
			this.index = index;
		}
	}
}
