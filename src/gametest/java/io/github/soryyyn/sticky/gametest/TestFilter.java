package io.github.soryyyn.sticky.gametest;

/**
 * {@code -PonlyTest=Name} runs only the client game tests whose class name contains Name ({@code Name,Other}: either).
 */
final class TestFilter {
	private TestFilter() {
	}

	/** For a test that only films: runs only when {@code -PonlyTest} names it. */
	static boolean skipUnlessNamed(Class<?> test) {
		String only = System.getProperty("create_sticky.onlyTest", "");
		return only.isEmpty() || skip(test);
	}

	static boolean skip(Class<?> test) {
		String only = System.getProperty("create_sticky.onlyTest", "");
		if (only.isEmpty())
			return false;
		for (String name : only.split(","))
			if (test.getSimpleName().contains(name.trim()))
				return false;
		return true;
	}
}
