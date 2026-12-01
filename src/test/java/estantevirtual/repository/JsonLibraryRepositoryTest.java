package estantevirtual.repository;

import estantevirtual.TestSuite;
import estantevirtual.model.AudioBookModel;
import estantevirtual.model.BookModel;
import estantevirtual.model.UserModel;
import estantevirtual.model.enums.ReadingStatusEnum;
import estantevirtual.service.LibraryService;
import estantevirtual.service.MediaService;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Map;

public final class JsonLibraryRepositoryTest {
    private JsonLibraryRepositoryTest() {
    }

    public static void run(TestSuite suite) {
        suite.runTest("Primeira abertura cria uma estante vazia", () -> withDirectory(JsonLibraryRepositoryTest::startsEmpty));
        suite.runTest("Reabrir restaura catálogo, estantes, avaliações e totais",
                () -> withDirectory(JsonLibraryRepositoryTest::restoresLibrary));
        suite.runTest("Histórico de obra removida evita XP duplicado após reabrir",
                () -> withDirectory(JsonLibraryRepositoryTest::restoresRemovedMediaHistory));
        suite.runTest("Capa copiada permanece disponível após reabrir",
                () -> withDirectory(JsonLibraryRepositoryTest::restoresCover));
        suite.runTest("Edição de obra e remoção de capa persistem após reabrir",
                () -> withDirectory(JsonLibraryRepositoryTest::persistsEditedMediaAndCoverRemoval));
        suite.runTest("JSON inválido é rejeitado e preservado",
                () -> withDirectory(JsonLibraryRepositoryTest::preservesInvalidFile));
    }

    private static void startsEmpty(Path directory) throws IOException {
        JsonLibraryRepository repository = new JsonLibraryRepository(directory);
        LibraryData saved = repository.load();
        assert saved.users().isEmpty() && saved.catalog().isEmpty() : "A primeira abertura deve começar vazia";
        assert saved.libraryService().getNextUserMediaId() == 1 : "O primeiro ID deve ser 1";
    }

    private static void restoresLibrary(Path directory) throws IOException {
        UserModel ana = new UserModel(4L, "Ana");
        UserModel bruno = new UserModel(9L, "Bruno");
        BookModel book = new BookModel(7L, "História", "Autora", "Ficção", "Descrição da obra", 150);
        AudioBookModel audio = new AudioBookModel(8L, "Áudio", "Autor", "", "", 120);
        LibraryService library = new LibraryService();
        var anaBook = library.addMedia(ana, book);
        var anaAudio = library.addMedia(ana, audio);
        library.addMedia(bruno, book);
        library.updateProgress(anaBook, 15);
        library.rateMedia(anaBook, 4.5);
        library.changeStatus(anaBook, ReadingStatusEnum.DROPPED);
        library.updateProgress(anaAudio, 60);
        library.changeStatus(anaAudio, ReadingStatusEnum.COMPLETED);

        JsonLibraryRepository repository = new JsonLibraryRepository(directory);
        repository.save(new LibraryData(List.of(ana, bruno), List.of(book, audio), Map.of(), library));

        JsonLibraryRepository reopened = new JsonLibraryRepository(directory);
        LibraryData saved = reopened.load();
        UserModel restoredAna = saved.users().get(0);
        UserModel restoredBruno = saved.users().get(1);
        var restoredBook = restoredAna.getShelf().get(0);
        var restoredAudio = restoredAna.getShelf().get(1);
        assert saved.catalog().get(0) instanceof BookModel && saved.catalog().get(1) instanceof AudioBookModel
                : "Cada mídia deve recuperar seu tipo e sua estratégia de XP";
        assert restoredAna.getId() == 4L && restoredBruno.getId() == 9L : "Os IDs dos usuários devem ser preservados";
        assert "História".equals(restoredBook.getMedia().getTitle()) && restoredBook.getMedia().getId() == 7L
                && "Descrição da obra".equals(restoredBook.getMedia().getDescription())
                : "Os dados e o ID da obra devem permanecer intactos";
        assert restoredBook.getUser() == restoredAna && restoredBook.getMedia() == saved.catalog().get(0)
                && restoredBruno.getShelf().get(0).getMedia() == restoredBook.getMedia()
                : "As estantes devem apontar para as mesmas obras do catálogo";
        assert restoredBook.getId().equals(anaBook.getId()) && restoredBook.getProgress() == 15
                && restoredBook.getRewardedProgress() == 15 && restoredBook.getRating() == 4.5
                && restoredBook.getStatus() == ReadingStatusEnum.DROPPED : "O acompanhamento deve ser recuperado";
        assert restoredAudio.getProgress() == 120 && restoredAudio.getStatus() == ReadingStatusEnum.COMPLETED
                && restoredAudio.getRating() == null : "Uma obra concluída pode continuar sem avaliação";
        assert restoredAna.getLevel() == 3 && restoredAna.getXp() == 17
                && restoredAna.getPagesRead() == 15 && restoredAna.getSecondsListened() == 120
                : "Conta e totais devem voltar sem recalcular recompensas";
        assert restoredBruno.getShelf().get(0).getProgress() == 0 : "O progresso de cada usuário é independente";
        var newItem = saved.libraryService().addMedia(restoredBruno, saved.catalog().get(1));
        assert newItem.getId() == 4L : "Um novo acompanhamento deve usar o próximo ID persistido";
    }

    private static void restoresRemovedMediaHistory(Path directory) throws IOException {
        UserModel user = new UserModel(1L, "Ana");
        BookModel book = new BookModel(3L, "Livro", "Autora", "", "", 150);
        LibraryService library = new LibraryService();
        var item = library.addMedia(user, book);
        library.updateProgress(item, 100);
        library.removeMedia(item);

        JsonLibraryRepository repository = new JsonLibraryRepository(directory);
        repository.save(new LibraryData(List.of(user), List.of(book), Map.of(), library));

        LibraryData saved = new JsonLibraryRepository(directory).load();
        UserModel restored = saved.users().get(0);
        assert restored.getShelf().isEmpty() : "A obra removida deve continuar fora da estante";
        var readded = saved.libraryService().addMedia(restored, saved.catalog().get(0));
        assert readded.getRewardedProgress() == 100 && readded.getProgress() == 0
                : "Readicionar a obra deve recuperar o marco e começar do zero";
        saved.libraryService().updateProgress(readded, 100);
        assert restored.getPagesRead() == 100 && restored.getLevel() == 8 && restored.getXp() == 20
                : "O mesmo trecho não deve somar páginas nem XP";
        saved.libraryService().updateProgress(readded, 110);
        assert restored.getPagesRead() == 110 && restored.getLevel() == 8 && restored.getXp() == 50
                : "As dez páginas novas devem conceder só 30 XP";
    }

    private static void restoresCover(Path directory) throws IOException {
        BookModel book = new BookModel(3L, "Livro", "Autora", "", "", 150);
        int color = 0xFF9D2944;
        var cover = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        cover.setRGB(0, 0, color);

        JsonLibraryRepository repository = new JsonLibraryRepository(directory);
        String path = repository.saveCover(book.getId(), cover);
        repository.save(new LibraryData(List.of(), List.of(book), Map.of(book.getId(), path), new LibraryService()));

        JsonLibraryRepository reopened = new JsonLibraryRepository(directory);
        String savedPath = reopened.load().coverPaths().get(book.getId());
        assert "capas/3.png".equals(savedPath) : "O JSON deve guardar um caminho relativo à pasta de dados";
        assert reopened.loadCover(book.getId(), savedPath).getRGB(0, 0) == color : "A capa deve voltar do arquivo";
    }

    private static void persistsEditedMediaAndCoverRemoval(Path directory) throws IOException {
        BookModel book = new BookModel(3L, "Livro Antigo", "Autora Antiga", "Ficção", "Resumo antigo", 150);
        var cover = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        cover.setRGB(0, 0, 0xFF9D2944);

        JsonLibraryRepository repository = new JsonLibraryRepository(directory);
        String path = repository.saveCover(book.getId(), cover);
        repository.save(new LibraryData(List.of(), List.of(book), Map.of(book.getId(), path), new LibraryService()));

        new MediaService().updateMedia(book, "Livro Editado", "Autora Nova", "Romance", "Descrição nova");
        repository.deleteCover(book.getId());
        repository.save(new LibraryData(List.of(), List.of(book), Map.of(), new LibraryService()));

        LibraryData reloaded = new JsonLibraryRepository(directory).load();
        var restored = reloaded.catalog().get(0);
        assert "Livro Editado".equals(restored.getTitle()) && "Autora Nova".equals(restored.getAuthor())
                && "Romance".equals(restored.getGenre()) && "Descrição nova".equals(restored.getDescription())
                && restored.getTotalUnits() == 150 : "As informações editadas devem ser restauradas sem alterar o tamanho";
        assert !reloaded.coverPaths().containsKey(book.getId()) : "A capa removida não deve continuar referenciada";
        assert Files.notExists(directory.resolve("capas/3.png")) : "O arquivo da capa removida deve ser apagado";
    }

    private static void preservesInvalidFile(Path directory) throws IOException {
        Path file = directory.resolve("estante.json");
        for (String invalid : List.of("{incompleto", "{\"version\":99}", "{\"version\":1}")) {
            Files.writeString(file, invalid);
            JsonLibraryRepository repository = new JsonLibraryRepository(directory);
            expectIoError(repository::load, "Leitura de arquivo inválido");
            assert Files.readString(file).equals(invalid) : "A tentativa de leitura deve preservar o arquivo original";
        }
    }

    private static void expectIoError(IoAction action, String scenario) throws IOException {
        try {
            action.run();
        } catch (IOException expected) {
            return;
        }
        assert false : scenario + " deveria lançar IOException";
    }

    private static void withDirectory(DirectoryTest test) {
        try {
            Path directory = Files.createTempDirectory("estante-teste-");
            try {
                test.run(directory);
            } finally {
                try (var paths = Files.walk(directory)) {
                    for (Path file : paths.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(file);
                    }
                }
            }
        } catch (IOException error) {
            throw new UncheckedIOException(error);
        }
    }

    @FunctionalInterface
    private interface DirectoryTest {
        void run(Path directory) throws IOException;
    }

    @FunctionalInterface
    private interface IoAction {
        void run() throws IOException;
    }
}
