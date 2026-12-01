package estantevirtual.service;

import estantevirtual.TestSuite;
import estantevirtual.model.AudioBookModel;
import estantevirtual.model.BookModel;
import estantevirtual.model.UserModel;
import estantevirtual.model.enums.ReadingStatusEnum;

import static estantevirtual.TestSupport.expectInvalidArgument;

public final class LibraryServiceTest {
    private LibraryServiceTest() {
    }

    public static void run(TestSuite suite) {
        suite.runTest("Cada usuário tem sua própria estante", LibraryServiceTest::shelfIsIsolatedPerUser);
        suite.runTest("Progresso repetido ou inválido preserva o XP",
                LibraryServiceTest::invalidAndRepeatedProgressPreserveRewards);
        suite.runTest("Segundos ouvidos contam antes de render XP", LibraryServiceTest::listeningCountsEvenBeforeEarningXp);
        suite.runTest("Readicionar obra recupera o histórico de XP",
                LibraryServiceTest::readdingMediaRestoresRewardHistoryByUserAndMediaId);
        suite.runTest("Concluir obra premia só o progresso restante",
                LibraryServiceTest::completionAwardsOnlyTheRemainingProgress);
        suite.runTest("Avaliar obra preserva progresso e XP", LibraryServiceTest::ratingDoesNotChangeProgressOrXp);
    }

    private static void shelfIsIsolatedPerUser() {
        LibraryService library = new LibraryService();
        UserModel ana = new UserModel(1L, "Ana");
        UserModel bruno = new UserModel(2L, "Bruno");
        BookModel book = book(100);

        expectInvalidArgument(() -> library.addMedia(null, book), "Inclusão sem usuário");
        expectInvalidArgument(() -> library.addMedia(ana, null), "Inclusão sem obra");
        var anaItem = library.addMedia(ana, book);
        var brunoItem = library.addMedia(bruno, book);
        expectInvalidArgument(() -> library.addMedia(ana, book(100)), "Inclusão do mesmo ID na mesma estante");

        library.updateProgress(anaItem, 3);
        assert ana.getShelf().size() == 1 : "A inclusão duplicada deve manter uma única entrada";
        assert anaItem.getProgress() == 3 && ana.getXp() == 9 : "Ana deve receber XP pelas próprias páginas";
        assert bruno.getShelf().contains(brunoItem) : "A mesma obra pode estar na estante de outro usuário";
        assert brunoItem.getProgress() == 0 && bruno.getXp() == 0 && bruno.getPagesRead() == 0
                : "A leitura de Ana não deve alterar a estante de Bruno";
    }

    private static void invalidAndRepeatedProgressPreserveRewards() {
        LibraryService library = new LibraryService();
        UserModel user = new UserModel(1L, "Ana");
        var item = library.addMedia(user, book(100));
        library.updateProgress(item, 4);
        assert user.getLevel() == 2 && user.getXp() == 2 : "Quatro páginas devem conceder 12 XP no total";

        library.updateProgress(item, 4);
        expectInvalidArgument(() -> library.updateProgress(item, 3), "Progresso menor que o atual");
        expectInvalidArgument(() -> library.updateProgress(item, 101), "Progresso acima do tamanho da obra");

        assert item.getProgress() == 4 && item.getRewardedProgress() == 4
                : "Repetições e erros devem preservar a posição e o marco premiado";
        assert user.getLevel() == 2 && user.getXp() == 2 && user.getPagesRead() == 4
                : "Repetições e erros não devem conceder XP ou contar mais páginas";
    }

    private static void listeningCountsEvenBeforeEarningXp() {
        LibraryService library = new LibraryService();
        UserModel user = new UserModel(1L, "Bruno");
        var audio = new AudioBookModel(2L, "Áudio", "Autora", "", "", 120);
        var item = library.addMedia(user, audio);

        library.updateProgress(item, 45);
        assert user.getSecondsListened() == 45 && user.getXp() == 0
                : "Segundos ouvidos devem contar antes de completar o primeiro minuto";
        library.updateProgress(item, 60);
        assert user.getSecondsListened() == 60 && user.getXp() == 1
                : "Completar o minuto deve acrescentar só os segundos novos e 1 XP";
        library.updateProgress(item, 120);
        assert user.getSecondsListened() == 120 && user.getXp() == 2 && user.getPagesRead() == 0
                : "Ouvir dois minutos deve conceder 2 XP sem somar páginas";
        assert item.getStatus() == ReadingStatusEnum.COMPLETED : "O fim do audiolivro deve concluir a obra";
    }

    private static void readdingMediaRestoresRewardHistoryByUserAndMediaId() {
        LibraryService library = new LibraryService();
        UserModel user = new UserModel(1L, "Ana");
        var removed = library.addMedia(user, book(100));
        library.updateProgress(removed, 4);
        library.removeMedia(removed);
        assert user.getShelf().isEmpty() && user.getPagesRead() == 4
                : "Remoção deve tirar a obra da estante e preservar as páginas já lidas";
        expectInvalidArgument(() -> library.updateProgress(removed, 50), "Atualização de uma obra removida");
        expectInvalidArgument(() -> library.removeMedia(removed), "Segunda remoção da mesma entrada");

        var readded = library.addMedia(user, book(100));
        assert readded.getProgress() == 0 && readded.getRewardedProgress() == 4
                : "O mesmo ID deve manter o histórico de XP ao começar uma nova leitura";
        library.updateProgress(readded, 4);
        assert user.getLevel() == 2 && user.getXp() == 2 && user.getPagesRead() == 4
                : "Readicionar e reler as mesmas páginas não deve premiar ou somar de novo";
        library.updateProgress(readded, 5);
        assert user.getLevel() == 2 && user.getXp() == 5 && user.getPagesRead() == 5
                : "A primeira página inédita deve conceder só 3 XP e somar uma página";

        UserModel otherUser = new UserModel(2L, "Bruno");
        var otherItem = library.addMedia(otherUser, book(100));
        assert otherItem.getRewardedProgress() == 0 : "O marco deve pertencer ao usuário original";
    }

    private static void completionAwardsOnlyTheRemainingProgress() {
        LibraryService library = new LibraryService();
        UserModel user = new UserModel(1L, "Ana");
        var item = library.addMedia(user, book(6));
        library.updateProgress(item, 2);

        library.changeStatus(item, ReadingStatusEnum.COMPLETED);
        assert item.getProgress() == 6 && item.getRewardedProgress() == 6
                : "Concluir pelo status deve registrar a leitura restante";
        assert item.getStatus() == ReadingStatusEnum.COMPLETED : "A obra deve ficar concluída";
        assert user.getPagesRead() == 6 && user.getLevel() == 2 && user.getXp() == 8
                : "Só as quatro páginas restantes devem render novos XP";

        library.changeStatus(item, ReadingStatusEnum.COMPLETED);
        assert user.getPagesRead() == 6 && user.getLevel() == 2 && user.getXp() == 8
                : "Concluir novamente não deve duplicar a recompensa";
    }

    private static void ratingDoesNotChangeProgressOrXp() {
        LibraryService library = new LibraryService();
        UserModel user = new UserModel(1L, "Ana");
        var item = library.addMedia(user, book(100));
        library.updateProgress(item, 2);
        library.rateMedia(item, 4.5);
        expectInvalidArgument(() -> library.rateMedia(item, 6), "Nota acima do limite");

        assert item.getRating() == 4.5 : "A nota válida deve permanecer depois da avaliação inválida";
        assert item.getProgress() == 2 && user.getXp() == 6
                : "Avaliar uma obra deve preservar progresso e XP";
    }

    private static BookModel book(int pages) {
        return new BookModel(1L, "Livro", "Autora", "", "", pages);
    }
}
