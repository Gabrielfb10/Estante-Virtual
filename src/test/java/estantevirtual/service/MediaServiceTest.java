package estantevirtual.service;

import estantevirtual.TestSuite;
import estantevirtual.model.MediaModel;

import static estantevirtual.TestSupport.expectInvalidArgument;

public final class MediaServiceTest {
    private MediaServiceTest() {
    }

    public static void run(TestSuite suite) {
        suite.runTest("Livro é cadastrado com tamanho em páginas", MediaServiceTest::createsBook);
        suite.runTest("Audiolivro é cadastrado com duração em segundos", MediaServiceTest::createsAudioBook);
        suite.runTest("Cadastro rejeita livro inválido", MediaServiceTest::rejectsInvalidBook);
        suite.runTest("Cadastro rejeita audiolivro inválido", MediaServiceTest::rejectsInvalidAudioBook);
        suite.runTest("Edição atualiza informações preservando tamanho", MediaServiceTest::updatesMediaDetails);
        suite.runTest("Edição inválida preserva os dados da obra", MediaServiceTest::rejectsInvalidUpdate);
    }

    private static void createsBook() {
        MediaModel book = new MediaService().createBook(1L, "Livro", "Autora", "Ficção", "", 240);
        assert book.getTotalUnits() == 240 : "O livro deve usar páginas";
        assert "240 páginas".equals(book.formatSize()) : "O tamanho do livro deve ser legível";
    }

    private static void createsAudioBook() {
        MediaModel audio = new MediaService().createAudioBook(2L, "Áudio", "Autor", "", "", 9000);
        assert audio.getTotalUnits() == 9000 : "O audiolivro deve usar segundos";
        assert "2h 30min".equals(audio.formatSize()) : "A duração deve ser formatada em horas e minutos";
    }

    private static void rejectsInvalidBook() {
        MediaService service = new MediaService();
        expectInvalidArgument(() -> service.createBook(3L, " ", "Autora", "", "", 120), "Título em branco");
        expectInvalidArgument(() -> service.createBook(3L, "Livro", "Autora", "", "", 0), "Livro sem páginas");
    }

    private static void rejectsInvalidAudioBook() {
        MediaService service = new MediaService();
        expectInvalidArgument(() -> service.createAudioBook(4L, "Áudio", null, "", "", 60), "Autor ausente");
        expectInvalidArgument(() -> service.createAudioBook(4L, "Áudio", "Autor", "", "", -1), "Duração negativa");
    }

    private static void updatesMediaDetails() {
        MediaService service = new MediaService();
        MediaModel book = service.createBook(5L, "Título Antigo", "Autor Antigo", "Ficção", "Resumo", 320);
        service.updateMedia(book, "Título Novo", "Autor Novo", "Romance", "Nova descrição");

        assert book.getId() == 5L : "O ID da obra deve permanecer o mesmo";
        assert "Título Novo".equals(book.getTitle()) : "O título deve ser atualizado";
        assert "Autor Novo".equals(book.getAuthor()) : "O autor deve ser atualizado";
        assert "Romance".equals(book.getGenre()) : "O gênero deve ser atualizado";
        assert "Nova descrição".equals(book.getDescription()) : "A descrição deve ser atualizada";
        assert book.getTotalUnits() == 320 : "A quantidade de páginas deve permanecer fixa";
    }

    private static void rejectsInvalidUpdate() {
        MediaService service = new MediaService();
        MediaModel book = service.createBook(6L, "Original", "Autora", "Drama", "Descrição", 180);
        expectInvalidArgument(() -> service.updateMedia(null, "Novo", "Autora", "", ""), "Obra ausente");
        expectInvalidArgument(() -> service.updateMedia(book, "   ", "Autora", "", ""), "Título em branco");
        expectInvalidArgument(() -> service.updateMedia(book, "Novo", null, "", ""), "Autor ausente");

        assert "Original".equals(book.getTitle()) && "Autora".equals(book.getAuthor())
                && "Drama".equals(book.getGenre()) && "Descrição".equals(book.getDescription())
                : "Uma edição inválida deve preservar os dados anteriores da obra";
    }
}
