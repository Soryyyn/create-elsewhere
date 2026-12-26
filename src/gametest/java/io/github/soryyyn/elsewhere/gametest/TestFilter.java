package io.github.soryyyn.elsewhere.gametest;

import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.loader.api.FabricLoader;

/**
 * {@code -PonlyTest=Name} runs only the client game tests whose class name contains Name ({@code Name,Other}: either).
 * {@code -PtestPart=2/4} runs every fourth test of {@code fabric.mod.json}, from the second on.
 */
final class TestFilter {
	private TestFilter() {
	}

	static boolean skip(Class<?> test) {
		return !named(test) || !inPart(test);
	}

	private static boolean named(Class<?> test) {
		String only = System.getProperty("create_elsewhere.onlyTest", "");
		if (only.isEmpty())
			return true;
		for (String name : only.split(","))
			if (test.getSimpleName().contains(name.trim()))
				return true;
		return false;
	}

	private static boolean inPart(Class<?> test) {
		String part = System.getProperty("create_elsewhere.testPart", "");
		if (part.isEmpty())
			return true;
		String[] of = part.split("/");
		List<? extends Class<?>> all = FabricLoader.getInstance().getEntrypoints("fabric-client-gametest", FabricClientGameTest.class)
				.stream().map(Object::getClass).toList();
		return all.indexOf(test) % Integer.parseInt(of[1]) == Integer.parseInt(of[0]) - 1;
	}
}
