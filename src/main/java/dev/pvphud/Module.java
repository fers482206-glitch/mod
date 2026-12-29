package dev.pvphud;

public enum Module {
    ATTACK("Кулдаун атаки", "PvP", 200, 150),
    ITEMS("КД предметов", "PvP", 10, 90),
    ARMOR("Броня", "PvP", 10, 160),
    EFFECTS("Эффекты", "Инфо", 10, 40),
    KEYS("Клавиши", "Инфо", 320, 10),
    CPS("CPS", "Инфо", 10, 25),
    FPS("FPS", "Инфо", 10, 10),
    COORDS("Координаты", "Инфо", 90, 10),
    DEATH("Метка смерти", "Утилиты", 90, 25),
    READY("Звук конца КД", "Утилиты", 200, 175),
    DURABILITY("Мало прочности", "Утилиты", 200, 190),
    COUNTER("Счётчик предметов", "Утилиты", 90, 50),
    SESSION("Сессия", "Утилиты", 90, 100);

    public final String title, category;
    public boolean enabled = true;
    public int x, y, w = 60, h = 12;

    Module(String title, String category, int x, int y) {
        this.title = title;
        this.category = category;
        this.x = x;
        this.y = y;
    }
}
