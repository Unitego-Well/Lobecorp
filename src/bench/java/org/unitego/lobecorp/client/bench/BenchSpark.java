package org.unitego.lobecorp.client.bench;

import com.zhongbai233.bench.api.neoforge.client.BenchClientContext;

import java.io.IOException;
import java.io.UncheckedIOException;

public final class BenchSpark {
	private static HordeEncounterSpark session;
	private static BenchClientContext active;

	private BenchSpark() {
	}

	public static void start(BenchClientContext context) {
		if (active != null) {
			throw new IllegalStateException("已有 Spark 采样会话");
		}

		session = new HordeEncounterSpark();
		try {
			session.start(context);
			active = context;
		} catch (IOException failure) {
			throw new UncheckedIOException(failure);
		}
	}

	public static void stop() {
		if (active != null) {
			session.stop(active);
			active = null;
		}
	}

	public static void capture(BenchClientContext context, String filename) {
		if (session == null || active != null || session.saved()) {
			return;
		}

		try {
			session.capture(context, "artifacts/spark/" + filename);
		} catch (IOException failure) {
			throw new UncheckedIOException(failure);
		}
	}

	public static boolean saved() {
		return session != null && session.saved();
	}

	public static void requireSaved() {
		if (!saved()) {
			throw new AssertionError("Spark 本地采样未完成或未通过验证");
		}
	}
}
