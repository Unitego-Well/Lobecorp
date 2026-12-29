package org.unitego.lobecorp.animation.bench;

import com.geckolib.loading.math.MathParser;
import com.geckolib.loading.math.MathValue;
import com.geckolib.loading.math.MolangQueries;
import com.geckolib.loading.math.Operator;
import com.mojang.datafixers.util.Either;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;
import org.unitego.seedoflight.api.animation.pose.ILcAnimationQueries;

/// 复用 GeckoLib 5.5.2 的语法和数学函数，变量叶子只访问本次采样的上下文。
@NullMarked
public class LcMolangParser extends MathParser {
	private static final String INVALID_ASSIGNMENT = "Molang 赋值目标必须是变量";
	private static final ILcAnimationQueries EMPTY_QUERIES = _ -> 0;

	private static final ThreadLocal<@Nullable ILcAnimationQueries> ACTIVE_QUERIES = new ThreadLocal<>();
	private static final Map<String, String> QUERY_PARAMETERS = new ConcurrentHashMap<>();
	private final Set<String> queryNames = new LinkedHashSet<>();

	public Set<String> queryNames() {
		return Set.copyOf(queryNames);
	}

	public LcMolangParser() {
		super();
	}

	private static String normalize(String name) {
		if (name.startsWith("q.")) {
			return "query." + name.substring(2);
		}

		if (name.startsWith("v.")) {
			return "variable." + name.substring(2);
		}

		if (name.startsWith("t.")) {
			return "temp." + name.substring(2);
		}

		return name;
	}

	public <T> T evaluate(ILcAnimationQueries queries, Supplier<T> evaluation) {
		return withQueries(queries, evaluation);
	}

	public static <T> T withQueries(ILcAnimationQueries queries, Supplier<T> evaluation) {
		Objects.requireNonNull(queries);
		var previous = ACTIVE_QUERIES.get();
		var temporary = new HashMap<String, Double>();
		ACTIVE_QUERIES.set(new ILcAnimationQueries() {
			@Override
			public double get(String name) {
				return name.startsWith("temp.") ? temporary.getOrDefault(name, 0.0) : queries.get(name);
			}

			@Override
			public void set(String name, double value) {
				if (name.startsWith("temp.")) {
					temporary.put(name, value);
				} else {
					queries.set(name, value);
				}
			}
		});

		try {
			return evaluation.get();
		} finally {
			if (previous == null) {
				ACTIVE_QUERIES.remove();
			} else {
				ACTIVE_QUERIES.set(previous);
			}
		}
	}

	@Override
	protected Optional<MathValue> compileSingleValue(Either<String, List<MathValue>> symbol) {
		var name = symbol.left().orElse(null);

		if (name == null || name.startsWith("!") || isNumeric(name) || isFunctionRegistered(name)) {
			return super.compileSingleValue(symbol);
		}

		if (!isLikelyVariable(name)) {
			return Optional.empty();
		}

		var negative = name.startsWith("-");
		var variableName = normalize(negative ? name.substring(1) : name);
		if (variableName.startsWith("query.")) {
			queryNames.add(variableName);
		}
		if (QUERY_PARAMETERS.containsKey(variableName)) {
			return super.compileSingleValue(Either.left(negative ? "-" + variableName : variableName));
		}
		MathValue variable = _ -> read(variableName);

		return Optional.of(negative ? state -> -variable.get(state) : variable);
	}

	@Override
	protected Optional<MathValue> compileCalculation(List<Either<String, List<MathValue>>> symbols) {
		for (var index = 0; index < symbols.size(); index++) {
			var operator = symbols.get(index).left().filter(Operator::isOperator)
					.map(this::getOperatorFor).orElse(null);

			if (operator != Operator.ASSIGN_VARIABLE) {
				continue;
			}

			var name = index == 1 ? symbols.getFirst().left().orElse(null) : null;

			if (name == null || !isLikelyVariable(name) || name.startsWith("-") || name.startsWith("!")) {
				throw new IllegalArgumentException(INVALID_ASSIGNMENT);
			}

			var variableName = normalize(name);
			if (variableName.startsWith("query.")) {
				throw new IllegalArgumentException(INVALID_ASSIGNMENT);
			}
			var value = parseSymbols(symbols.subList(index + 1, symbols.size()));
			return Optional.of(state -> {
				context().set(variableName, value.get(state));
				return 0;
			});
		}

		return super.compileCalculation(symbols);
	}

	@Override
	protected boolean isLikelyVariable(String name) {
		// 不调用父实现，避免访问 GeckoLib 的全局 MolangQueries 和客户端查询注册表。
		return !isNumeric(name) && !isFunctionRegistered(name) && !Operator.isOperator(name)
				&& !name.equals("?") && !name.equals(":");
	}

	private double read(String name) {
		return switch (name) {
			case "pi" -> Math.PI;
			case "e" -> Math.E;
			case "true" -> 1;
			case "false" -> 0;
			default -> query(name);
		};
	}

	public static double query(String name) {
		return resolveQuery(context(), name);
	}

	private static double resolveQuery(ILcAnimationQueries queries, String name) {
		var canonical = normalize(name);
		var parameter = QUERY_PARAMETERS.get(canonical);
		return queries.get(parameter == null ? name : parameter);
	}

	public static void registerQuery(String name, String parameter) {
		var queryName = normalize(name);
		var parameterName = normalize(parameter);
		MolangQueries.setVariableFunction(queryName, _ -> query(parameterName));
		QUERY_PARAMETERS.put(queryName, parameterName);
	}

	private static ILcAnimationQueries context() {
		return Objects.requireNonNullElse(ACTIVE_QUERIES.get(), EMPTY_QUERIES);
	}
}
