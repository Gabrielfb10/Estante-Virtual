package estantevirtual.service;

import estantevirtual.model.AudioBookModel;
import estantevirtual.model.BookModel;
import estantevirtual.model.MediaModel;
import estantevirtual.model.UserMediaModel;
import estantevirtual.model.UserModel;
import estantevirtual.model.enums.ReadingStatusEnum;
import java.util.Objects;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class LibraryService {

    private long nextUserMediaId = 1L;

    private record HistoryKey(Long userId, Long mediaId) {}
    private final Map<HistoryKey, Integer> rewardedHistory = new HashMap<>();

    public record RewardHistoryEntry(long userId, long mediaId, int rewardedProgress) {}

    public LibraryService() {
    }

    public LibraryService(long nextUserMediaId, List<RewardHistoryEntry> history) {
        if (nextUserMediaId < 1) {
            throw new IllegalArgumentException("O próximo ID de acompanhamento é inválido.");
        }
        this.nextUserMediaId = nextUserMediaId;
        for (RewardHistoryEntry entry : history) {
            HistoryKey key = new HistoryKey(entry.userId(), entry.mediaId());
            if (entry.rewardedProgress() < 0 || rewardedHistory.putIfAbsent(key, entry.rewardedProgress()) != null) {
                throw new IllegalArgumentException("O histórico de XP contém uma entrada inválida ou repetida.");
            }
        }
    }

    public long getNextUserMediaId() { return nextUserMediaId; }

    public List<RewardHistoryEntry> getRewardHistory() {
        return rewardedHistory.entrySet().stream()
                .map(entry -> new RewardHistoryEntry(
                        entry.getKey().userId(), entry.getKey().mediaId(), entry.getValue()))
                .toList();
    }

    public UserMediaModel addMedia(UserModel user, MediaModel media){
        if (user == null || media == null) {
            throw new IllegalArgumentException("Informe o usuário e a obra.");
        }

        for(UserMediaModel item : user.getShelf()){
            if (Objects.equals(item.getMedia().getId(), media.getId())){
                throw new IllegalArgumentException("Essa obra já existe na sua estante!");
            }
        }
        HistoryKey key = new HistoryKey(user.getId(), media.getId());
        int rewardedProgress = rewardedHistory.getOrDefault(key, 0);

        UserMediaModel userMedia = new UserMediaModel(nextUserMediaId++, user, media, rewardedProgress);
        user.addToShelf(userMedia);
        
        return userMedia;
    }

    public void removeMedia(UserMediaModel userMedia){
        if (userMedia == null){
            throw new IllegalArgumentException("Informe uma obra para remover");
        }
        UserModel user = userMedia.getUser();

        if(!user.getShelf().contains(userMedia)){
            throw new IllegalArgumentException("A obra não está na sua estante!");
        }

        HistoryKey key = new HistoryKey(user.getId(), userMedia.getMedia().getId());
        rewardedHistory.merge(key, userMedia.getRewardedProgress(), Math::max);

        user.removeFromShelf(userMedia);
    }

    //Atualiza o progresso, não dando mais xp caso o novo progresso seja menor que o registrado ou igual ao anterior
    public void updateProgress(UserMediaModel userMedia, int progress) {
        if (userMedia == null){
            throw new IllegalArgumentException("Informe uma obra para atualizar o progresso");
        }

        UserModel user = userMedia.getUser();

        if(!user.getShelf().contains(userMedia)){
            throw new IllegalArgumentException("A obra não está na sua estante!");
        }

        int rewardedProgress = userMedia.getRewardedProgress();

        if (progress <= rewardedProgress) {
            userMedia.setProgress(progress);
            return;
        }

        MediaModel media = userMedia.getMedia();
        int xp = media
                .getXpCalculator()
                .calculateXp(rewardedProgress, progress);
        userMedia.setProgress(progress);
        user.addXp(xp);
        int newUnits = progress - rewardedProgress;
        if (media instanceof BookModel) {
            user.addPagesRead(newUnits);
        } else if (media instanceof AudioBookModel) {
            user.addSecondsListened(newUnits);
        }
        userMedia.markRewardedProgress();
    }

    public void rateMedia(UserMediaModel userMedia, double rating) {
        if (userMedia == null){
            throw new IllegalArgumentException("Informe uma obra para avaliar!");
        }

        UserModel user = userMedia.getUser();

        if (!user.getShelf().contains(userMedia)) {
            throw new IllegalArgumentException("A obra não está na sua estante!");
        }

        userMedia.setRating(rating);
    }

    public void changeStatus(UserMediaModel userMedia, ReadingStatusEnum status) {
        if (userMedia == null){
            throw new IllegalArgumentException("Informe uma obra para alterar o status!");
        }

        UserModel user = userMedia.getUser();

        if (!user.getShelf().contains(userMedia)) {
            throw new IllegalArgumentException("A obra não está na sua estante!");
        }

        if (status == null){
            throw new IllegalArgumentException("Informe um status!");
        }
        if(status == ReadingStatusEnum.COMPLETED){
            updateProgress(userMedia, userMedia.getMedia().getTotalUnits());
        } else {
            userMedia.setStatus(status);
        }

    }
}
