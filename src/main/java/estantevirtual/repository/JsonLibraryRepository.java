package estantevirtual.repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import estantevirtual.model.AudioBookModel;
import estantevirtual.model.BookModel;
import estantevirtual.model.MediaModel;
import estantevirtual.model.UserMediaModel;
import estantevirtual.model.UserModel;
import estantevirtual.model.enums.ReadingStatusEnum;
import estantevirtual.service.LibraryService;
import estantevirtual.service.LibraryService.RewardHistoryEntry;
import estantevirtual.service.MediaService;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.imageio.ImageIO;

public class JsonLibraryRepository {
    private static final int VERSION = 1;
    private static final Gson JSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path directory;
    private final Path dataFile;

    public JsonLibraryRepository(Path directory) throws IOException {
        this.directory = directory.toAbsolutePath().normalize();
        Files.createDirectories(this.directory);
        this.dataFile = this.directory.resolve("estante.json");
    }

    public LibraryData load() throws IOException {
        if (Files.notExists(dataFile)) {
            return new LibraryData(List.of(), List.of(), Map.of(), new LibraryService());
        }
        try (Reader reader = Files.newBufferedReader(dataFile)) {
            SavedLibrary snapshot = JSON.fromJson(reader, SavedLibrary.class);
            if (snapshot == null || snapshot.version() != VERSION) {
                throw new IOException("A versão do arquivo estante.json é inválida ou incompatível.");
            }
            return restore(snapshot);
        } catch (JsonParseException | IllegalArgumentException | NullPointerException error) {
            throw new IOException("Não foi possível recuperar os dados de estante.json. " + error.getMessage(), error);
        }
    }

    public void save(LibraryData data) throws IOException {
        SavedLibrary snapshot = new SavedLibrary(
                VERSION,
                data.libraryService().getNextUserMediaId(),
                data.users().stream().map(JsonLibraryRepository::saveUser).toList(),
                data.catalog().stream().map(media -> saveMedia(media, data.coverPaths().get(media.getId()))).toList(),
                data.libraryService().getRewardHistory());

        Files.writeString(dataFile, JSON.toJson(snapshot));
    }

    public String saveCover(long mediaId, BufferedImage image) throws IOException {
        String relative = coverPath(mediaId);
        Path destination = directory.resolve(relative);
        Files.createDirectories(destination.getParent());
        if (!ImageIO.write(image, "png", destination.toFile())) {
            throw new IOException("Não foi possível gravar a capa em PNG.");
        }
        return relative;
    }

    public BufferedImage loadCover(long mediaId, String relative) throws IOException {
        if (!coverPath(mediaId).equals(relative)) {
            throw new IOException("O caminho da capa não corresponde à obra.");
        }
        BufferedImage image = ImageIO.read(directory.resolve(relative).toFile());
        if (image == null) {
            throw new IOException("A capa salva não pôde ser lida.");
        }
        return image;
    }

    public void deleteCover(long mediaId) throws IOException {
        Files.deleteIfExists(directory.resolve(coverPath(mediaId)));
    }

    private static LibraryData restore(SavedLibrary snapshot) {
        MediaService mediaService = new MediaService();
        Map<Long, MediaModel> catalog = new LinkedHashMap<>();
        Map<Long, String> coverPaths = new HashMap<>();

        for (SavedMedia saved : snapshot.catalog()) {
            requireId(saved.id());
            MediaModel media = switch (saved.type()) {
                case BOOK -> mediaService.createBook(saved.id(), saved.title(), saved.author(),
                        saved.genre(), saved.description(), saved.totalUnits());
                case AUDIOBOOK -> mediaService.createAudioBook(saved.id(), saved.title(), saved.author(),
                        saved.genre(), saved.description(), saved.totalUnits());
            };
            if (catalog.putIfAbsent(media.getId(), media) != null) {
                throw new IllegalArgumentException("ID de obra duplicado.");
            }
            if (saved.cover() != null) {
                if (!coverPath(saved.id()).equals(saved.cover())) {
                    throw new IllegalArgumentException("Caminho de capa inválido.");
                }
                coverPaths.put(media.getId(), saved.cover());
            }
        }

        Set<Long> userIds = new HashSet<>();
        Set<Long> itemIds = new HashSet<>();
        List<UserModel> users = new ArrayList<>();

        for (SavedUser saved : snapshot.users()) {
            requireId(saved.id());
            if (!userIds.add(saved.id())) {
                throw new IllegalArgumentException("ID de usuário duplicado.");
            }
            if (saved.name() == null || saved.name().isBlank()) {
                throw new IllegalArgumentException("Nome de usuário inválido.");
            }
            UserModel user = UserModel.restore(saved.id(), saved.name(), saved.level(), saved.xp(),
                    saved.pagesRead(), saved.secondsListened());

            Set<Long> shelfMediaIds = new HashSet<>();
            for (SavedItem item : saved.shelf()) {
                requireId(item.id());
                if (!itemIds.add(item.id()) || item.id() >= snapshot.nextUserMediaId()) {
                    throw new IllegalArgumentException("ID de acompanhamento duplicado ou inválido.");
                }
                MediaModel media = catalog.get(item.mediaId());
                if (media == null || !shelfMediaIds.add(item.mediaId())) {
                    throw new IllegalArgumentException("Obra ausente ou duplicada na estante.");
                }
                user.addToShelf(UserMediaModel.restore(item.id(), user, media, item.progress(),
                        item.rewardedProgress(), item.rating(), item.status()));
            }
            users.add(user);
        }

        for (RewardHistoryEntry entry : snapshot.rewardHistory()) {
            MediaModel media = catalog.get(entry.mediaId());
            if (!userIds.contains(entry.userId()) || media == null
                    || entry.rewardedProgress() > media.getTotalUnits()) {
                throw new IllegalArgumentException("Histórico de XP inconsistente.");
            }
        }

        LibraryService library = new LibraryService(snapshot.nextUserMediaId(), snapshot.rewardHistory());
        return new LibraryData(users, new ArrayList<>(catalog.values()), coverPaths, library);
    }

    private static SavedUser saveUser(UserModel user) {
        List<SavedItem> shelf = user.getShelf().stream()
                .map(item -> new SavedItem(item.getId(), item.getMedia().getId(), item.getProgress(),
                        item.getRewardedProgress(), item.getRating(), item.getStatus()))
                .toList();
        return new SavedUser(user.getId(), user.getName(), user.getLevel(), user.getXp(),
                user.getPagesRead(), user.getSecondsListened(), shelf);
    }

    private static SavedMedia saveMedia(MediaModel media, String cover) {
        MediaType type;
        if (media instanceof BookModel) {
            type = MediaType.BOOK;
        } else if (media instanceof AudioBookModel) {
            type = MediaType.AUDIOBOOK;
        } else {
            throw new IllegalArgumentException("Tipo de obra sem formato de armazenamento.");
        }
        return new SavedMedia(media.getId(), type, media.getTitle(), media.getAuthor(), media.getGenre(),
                media.getDescription(), media.getTotalUnits(), cover);
    }

    private static void requireId(long id) {
        if (id <= 0) {
            throw new IllegalArgumentException("ID inválido.");
        }
    }

    private static String coverPath(long mediaId) {
        requireId(mediaId);
        return "capas/" + mediaId + ".png";
    }

    private enum MediaType { BOOK, AUDIOBOOK }

    private record SavedMedia(long id, MediaType type, String title, String author, String genre,
                              String description, int totalUnits, String cover) {}

    private record SavedItem(long id, long mediaId, int progress, int rewardedProgress,
                             Double rating, ReadingStatusEnum status) {}

    private record SavedUser(long id, String name, int level, int xp,
                             long pagesRead, long secondsListened, List<SavedItem> shelf) {}

    private record SavedLibrary(int version, long nextUserMediaId, List<SavedUser> users,
                                List<SavedMedia> catalog, List<RewardHistoryEntry> rewardHistory) {}
}
