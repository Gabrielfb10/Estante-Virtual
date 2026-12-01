package estantevirtual;

import estantevirtual.model.ModelTest;
import estantevirtual.repository.JsonLibraryRepositoryTest;
import estantevirtual.service.LibraryServiceTest;
import estantevirtual.service.MediaServiceTest;
import estantevirtual.strategy.XpCalculatorTest;

public final class TestSuite {
    private int executed;
    private int passed;

    private TestSuite() {
    }

    public static void main(String[] args) {
        if (!TestSuite.class.desiredAssertionStatus()) {
            System.err.println("As assertions estão desativadas. Execute com java -ea.");
            System.exit(1);
            return;
        }

        TestSuite suite = new TestSuite();
        ModelTest.run(suite);
        MediaServiceTest.run(suite);
        XpCalculatorTest.run(suite);
        LibraryServiceTest.run(suite);
        JsonLibraryRepositoryTest.run(suite);

        System.out.printf("%nTestes aprovados: %d/%d%n", suite.passed, suite.executed);
        if (suite.passed != suite.executed) {
            System.exit(1);
        }
    }

    public void runTest(String name, Runnable test) {
        executed++;
        try {
            test.run();
            passed++;
            System.out.println("[OK] " + name);
        } catch (AssertionError | RuntimeException failure) {
            System.err.println("[FALHOU] " + name);
            failure.printStackTrace(System.err);
        }
    }
}
