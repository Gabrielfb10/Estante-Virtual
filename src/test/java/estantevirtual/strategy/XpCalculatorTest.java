package estantevirtual.strategy;

import estantevirtual.TestSuite;
import estantevirtual.model.AudioBookModel;
import estantevirtual.model.BookModel;
import estantevirtual.model.MediaModel;

public final class XpCalculatorTest {
    private XpCalculatorTest() {
    }

    public static void run(TestSuite suite) {
        suite.runTest("Livro concede 3 XP por página nova", XpCalculatorTest::bookRewardsOnlyNewPages);
        suite.runTest("Audiolivro concede XP ao completar minutos", XpCalculatorTest::audioRewardsCompletedMinutes);
        suite.runTest("Registrar escuta em partes preserva o XP final", XpCalculatorTest::splitListeningKeepsXp);
    }

    private static void bookRewardsOnlyNewPages() {
        MediaModel book = new BookModel(1L, "Livro", "Autora", "", "", 200);
        XPCalculator bookXp = book.getXpCalculator();
        assert bookXp.calculateXp(100, 110) == 30 : "Cada página nova vale 3 XP";
        assert bookXp.calculateXp(110, 110) == 0 : "Repetir a mesma página não concede XP";
    }

    private static void audioRewardsCompletedMinutes() {
        XPCalculator audioXp = audioCalculator();
        assert audioXp.calculateXp(0, 59) == 0 : "Um minuto incompleto não concede XP";
        assert audioXp.calculateXp(59, 60) == 1 : "Completar o minuto deve conceder 1 XP";
        assert audioXp.calculateXp(100, 110) == 0 : "Avançar dentro do mesmo minuto não concede XP";
    }

    private static void splitListeningKeepsXp() {
        XPCalculator audioXp = audioCalculator();
        int inParts = audioXp.calculateXp(0, 45) + audioXp.calculateXp(45, 95) + audioXp.calculateXp(95, 120);
        assert inParts == 2 && inParts == audioXp.calculateXp(0, 120)
                : "Dividir a escuta em vários registros deve preservar o XP final";
    }

    private static XPCalculator audioCalculator() {
        MediaModel audio = new AudioBookModel(2L, "Áudio", "Autora", "", "", 600);
        return audio.getXpCalculator();
    }
}
