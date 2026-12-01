package estantevirtual;

public final class TestSupport {
    private TestSupport() {
    }

    public static void expectInvalidArgument(Runnable action, String scenario) {
        try {
            action.run();
        } catch (IllegalArgumentException expected) {
            return;
        }
        assert false : scenario + " deveria lançar IllegalArgumentException";
    }
}
