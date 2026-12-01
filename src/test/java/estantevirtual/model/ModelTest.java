package estantevirtual.model;

import estantevirtual.TestSuite;
import estantevirtual.model.enums.ReadingStatusEnum;

import static estantevirtual.TestSupport.expectInvalidArgument;

public final class ModelTest {
    private ModelTest() {
    }

    public static void run(TestSuite suite) {
        suite.runTest("Usuário sobe de nível ao atingir a meta de XP", ModelTest::userLevelsUpAtEachThreshold);
        suite.runTest("Progresso atualiza status e percentual", ModelTest::progressUpdatesStatusAndPercentage);
        suite.runTest("Progresso inválido preserva a obra", ModelTest::invalidProgressPreservesState);
        suite.runTest("Obra abandonada precisa ser retomada", ModelTest::droppedMediaMustResumeBeforeProgress);
        suite.runTest("Nota inválida preserva a avaliação anterior", ModelTest::ratingsAcceptOnlyFiniteValuesInRange);
    }

    private static void userLevelsUpAtEachThreshold() {
        UserModel user = new UserModel(1L, "Ana");
        user.addXp(9);
        assert user.getLevel() == 1 && user.getXp() == 9 : "9 XP ainda não completam o nível 1";

        user.addXp(1);
        assert user.getLevel() == 2 && user.getXp() == 0 : "10 XP devem completar o nível 1";
        assert user.getXpForNextLevel() == 20 : "O nível 2 deve exigir 20 XP";

        user.addXp(52);
        assert user.getLevel() == 4 && user.getXp() == 2 : "O excedente deve avançar múltiplos níveis";
    }

    private static void progressUpdatesStatusAndPercentage() {
        UserMediaModel item = newBookItem();
        assert item.getStatus() == ReadingStatusEnum.PLANNED : "Uma obra nova deve começar como planejada";
        assert item.getProgressPercentage() == 0.0 : "Uma obra nova deve começar em 0%";

        item.setProgress(37);
        assert item.getStatus() == ReadingStatusEnum.IN_PROGRESS : "Ler uma parte deve mudar o status";
        assert Math.abs(item.getProgressPercentage() - 18.5) < 0.000001 : "37 de 200 páginas são 18,5%";
        assert item.getRewardedProgress() == 0 : "Salvar progresso ainda não registra recompensa";

        item.setProgress(200);
        assert item.getStatus() == ReadingStatusEnum.COMPLETED : "A última página deve concluir a obra";
        assert item.getProgressPercentage() == 100.0 : "Uma obra concluída deve mostrar 100%";
    }

    private static void invalidProgressPreservesState() {
        UserMediaModel item = newBookItem();
        item.setProgress(40);
        for (int invalid : new int[]{-1, 39, 201}) {
            expectInvalidArgument(() -> item.setProgress(invalid), "Progresso " + invalid);
            assert item.getProgress() == 40 : "Progresso inválido deve preservar a página atual";
            assert item.getStatus() == ReadingStatusEnum.IN_PROGRESS : "Progresso inválido deve preservar o status";
        }
    }

    private static void droppedMediaMustResumeBeforeProgress() {
        UserMediaModel item = newBookItem();
        item.setProgress(20);
        item.setStatus(ReadingStatusEnum.DROPPED);
        expectInvalidArgument(() -> item.setProgress(30), "Avanço de obra abandonada");
        assert item.getProgress() == 20 && item.getStatus() == ReadingStatusEnum.DROPPED
                : "A obra abandonada deve preservar sua posição e status";

        item.setStatus(ReadingStatusEnum.IN_PROGRESS);
        item.setProgress(30);
        assert item.getProgress() == 30 : "Uma obra retomada deve aceitar novo progresso";
    }

    private static void ratingsAcceptOnlyFiniteValuesInRange() {
        UserMediaModel item = newBookItem();
        assert item.getRating() == null : "A obra começa sem avaliação";
        item.setRating(0);
        assert item.getRating() == 0.0 : "Zero é uma avaliação válida";
        item.setRating(5);
        assert item.getRating() == 5.0 : "Cinco é uma avaliação válida";
        item.setRating(4.5);

        for (double invalid : new double[]{-0.1, 5.1, Double.NaN, Double.POSITIVE_INFINITY}) {
            expectInvalidArgument(() -> item.setRating(invalid), "Nota " + invalid);
            assert item.getRating() == 4.5 : "Uma nota inválida deve preservar a avaliação anterior";
        }
    }

    private static UserMediaModel newBookItem() {
        return new UserMediaModel(1L, new UserModel(1L, "Ana"),
                new BookModel(1L, "Livro", "Autora", "", "", 200));
    }
}
