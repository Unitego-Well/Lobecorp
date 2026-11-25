package org.unitego.lobecorp.api.creative;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.function.Predicate;

/// 为创造标签页声明客户端显示规则。标签页须通过 `withSearchBar()` 启用搜索框。
/// 注册期间传入延迟标签页引用，筛选和分组回调在创造栏刷新时执行。
public final class CreativeTabLayout {

	private static final Map<DeferredHolder<CreativeModeTab, ?>, CreativeTabLayout> LAYOUTS = new ConcurrentHashMap<>();

	private final List<Filter> filters;
	private final Function<ItemStack, Optional<Group>> grouping;
	private final Function<ItemStack, List<String>> searchTerms;

	public CreativeTabLayout(List<Filter> filters, Function<ItemStack, Optional<Group>> grouping,
	                         Function<ItemStack, List<String>> searchTerms) {
		this.filters = List.copyOf(filters);
		this.grouping = grouping;
		this.searchTerms = searchTerms;
	}

	public static void register(DeferredHolder<CreativeModeTab, ?> tab, CreativeTabLayout layout) {
		if (LAYOUTS.putIfAbsent(tab, layout) != null) {
			throw new IllegalStateException("A creative tab layout is already registered for " + tab.getKey());
		}
	}

	public static Optional<CreativeTabLayout> find(CreativeModeTab tab) {
		return LAYOUTS.entrySet().stream()
				.filter(entry -> entry.getKey().isBound() && entry.getKey().get() == tab)
				.map(Map.Entry::getValue)
				.findFirst();
	}

	public List<Filter> filters() {
		return filters;
	}

	public Optional<Group> group(ItemStack stack) {
		return grouping.apply(stack);
	}

	public List<String> searchTerms(ItemStack stack) {
		return searchTerms.apply(stack);
	}

	/// 相同键的物品进入同一组。键须在当前标签页内稳定，组头图标取自首个可见成员。
	public record Group(Object key, Component title) {
	}

	/// 侧栏选项按声明顺序排列，界面自动提供可清除筛选的选项。
	public record Filter(Component label, Component title, Predicate<ItemStack> matches) {
	}
}
