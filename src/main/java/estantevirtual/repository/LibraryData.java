package estantevirtual.repository;

import estantevirtual.model.MediaModel;
import estantevirtual.model.UserModel;
import estantevirtual.service.LibraryService;
import java.util.List;
import java.util.Map;

public record LibraryData(List<UserModel> users, List<MediaModel> catalog,
                          Map<Long, String> coverPaths, LibraryService libraryService) {
    public LibraryData {
        users = List.copyOf(users);
        catalog = List.copyOf(catalog);
        coverPaths = Map.copyOf(coverPaths);
    }
}
