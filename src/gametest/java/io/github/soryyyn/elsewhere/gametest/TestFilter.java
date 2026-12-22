package io.github.soryyyn.elsewhere.gametest;

/**
 * {@code -PonlyTest=Name} runs only the client game tests whose class name contains Name ({@code Name,Other}: either).
 */
final class TestFilter {
	private TestFilter() {
	}

	static boolean skip(Class<?> test) {
		String only = System.getProperty("create_elsewhere.onlyTest", "");
		if (only.isEmpty())
			return false;
		for (String name : only.split(","))
			if (test.getSimpleName().contains(name.trim()))
				return false;
		return true;
	}

	/** Whether {@code -PonlyTest} names this one, for a test too slow to run with all the others. */
	static boolean asked(Class<?> test) {
		return !System.getProperty("create_elsewhere.onlyTest", "").isEmpty() && !skip(test);
	}
}
