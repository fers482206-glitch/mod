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
    SESSION("Сессия", "Утилиты", 90, 100),
    WATERMARK("Водяной знак", "Визуал", 5, 5),
    LIST("Список модулей", "Визуал", 2000, 5),
    SPRINT("Авто-бег", "PvP", 200, 205),
    PING("Пинг", "Инфо", 90, 130),
    CLOCK("Часы", "Инфо", 90, 145),
    SPEED("Скорость", "Инфо", 90, 160),
    DIRECTION("Направление", "Инфо", 90, 175),
    MEMORY("Память", "Инфо", 90, 190),
    SERVER("Сервер", "Инфо", 90, 205),
    LOWHP("Мало здоровья", "Утилиты", 200, 110),
    FOOD("Пора поесть", "Утилиты", 200, 125);

    public boolean hasSound() {
        return this == READY || this == LOWHP || this == FOOD;
    }

    static {
        DURABILITY.value = 10;
        LOWHP.value = 4;
        FOOD.value = 6;
        for (Module m : new Module[]{SPRINT, PING, CLOCK, SPEED, DIRECTION, MEMORY, SERVER}) m.enabled = false;
    }

    public final String title, category;
    public boolean enabled = true, bg = true, sound = true;
    public int scale = 100, volume = 100, value;
    public String soundId = "minecraft:entity.experience_orb.pickup";
    public int x, y, w = 60, h = 12;

    Module(String title, String category, int x, int y) {
        this.title = title;
        this.category = category;
        this.x = x;
        this.y = y;
    }
}
