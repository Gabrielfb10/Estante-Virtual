package estantevirtual.model;

import java.util.ArrayList;
import java.util.List;

public class UserModel {
    private Long id;
    private String name;
    private int level;
    private int xp;
    private long pagesRead;
    private long secondsListened;
    private List<UserMediaModel> shelf;

    public UserModel (Long id, String name) {
        this.id = id;
        this.name = name;
        this.level = 1;
        this.xp = 0;
        this.shelf = new ArrayList<>();
    }

    public static UserModel restore(long id, String name, int level, int xp,
                                    long pagesRead, long secondsListened) {
        UserModel user = new UserModel(id, name);
        if (level < 1 || xp < 0 || pagesRead < 0 || secondsListened < 0) {
            throw new IllegalArgumentException("Os totais de leitura ou de XP do usuário são inválidos.");
        }
        user.level = level;
        user.xp = xp;
        user.pagesRead = pagesRead;
        user.secondsListened = secondsListened;
        return user;
    }

    public void addXp (int amount) {
        xp += amount;
        while (xp >= getXpForNextLevel()) {
            xp -= getXpForNextLevel();
            level ++;
        }
    }

    public int getLevel () { return level; }

    public int getXp () { return xp; }
    public int getXpForNextLevel() { return level * 10; }
    public long getPagesRead() { return pagesRead; }
    public long getSecondsListened() { return secondsListened; }
    public void addPagesRead(int pages) { pagesRead += pages; }
    public void addSecondsListened(int seconds) { secondsListened += seconds; }

    public List<UserMediaModel> getShelf () { return shelf; }

    public void addToShelf (UserMediaModel userMediaModel) { shelf.add(userMediaModel); }

    //Verificação deve ser feita no service
    public void removeFromShelf (UserMediaModel userMediaModel) { shelf.remove(userMediaModel); }

    public Long getId () { return id; }

    public String getName () { return name; }

    public void setName (String newName) { this.name = newName; }
}
