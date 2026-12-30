package com.igorsusq.galacticlightsabers.combat;

/** Shared form catalogue and trainer timing. Ordinals are part of the network format. */
public enum CombatForm {
    SHII_CHO("I", "Шии-Чо", "Широкие размашистые атаки и базовые парирования.", 8, 3, 15, 7, .53F, 2, false),
    MAKASHI("II", "Макаши", "Точная дуэльная техника, выпады и финты одной рукой.", 8, 3, 14, 6, .48F, 2, true),
    SORESU("III", "Соресу", "Компактная защитная стойка и короткие контратаки.", 8, 3, 18, 12, .85F, 1, false),
    ATARU("IV", "Атару", "Акробатические атаки, вращения и прыжки.", 9, 4, 15, 5, .28F, 2, false),
    SHIEN("V", "Шиен", "Отражение и перенаправление атак.", 9, 4, 17, 10, .72F, 2, false),
    DJEM_SO("V", "Джем Со", "Мощные удары и силовые контратаки.", 12, 6, 21, 8, .50F, 2, false),
    NIMAN("VI", "Ниман", "Сбалансированные переходы между атакой и защитой.", 9, 4, 16, 8, .58F, 2, false),
    JUYO("VII", "Джуйо", "Агрессивные быстрые связки.", 7, 3, 12, 5, .24F, 3, false),
    VAAPAD("VII", "Ваапад", "Контролируемая агрессия и непрерывные связки.", 8, 3, 13, 6, .38F, 3, false),
    JAR_KAI("✦", "Джар’Кай", "Два отдельных клинка, чередующиеся атаки, перекрёстная защита.", 7, 3, 13, 8, .66F, 3, true),
    STAFF("✦", "Саберстафф", "Двусторонний меч: круговые атаки, отбивы и широкая защита.", 9, 4, 15, 9, .69F, 2, false),
    TERAS_KASI("✦","Терас Каси","Рукопашная техника: удары ногами и руками, блоки, подручное оружие.", 8, 3, 14, 8, .64F, 3, true);

    public static final int CUTS = 12;
    /** Pick the opposite line after a parry. */
    public static int riposte(int previous) { return previous%2==0 ? 7 : 8; }
    public static final String TAG = "GalacticLightsabersCombatForm";
    private final String roman, title, description;
    private final int duration, impact, interval, guardTicks, burst;
    private final float guardChance;
    private final boolean oneHanded;

    CombatForm(String roman, String title, String description, int duration, int impact,
               int interval, int guardTicks, float guardChance, int burst, boolean oneHanded) {
        this.roman = roman; this.title = title; this.description = description;
        this.duration = duration; this.impact = impact; this.interval = interval;
        this.guardTicks = guardTicks; this.guardChance = guardChance;
        this.burst = burst; this.oneHanded = oneHanded;
    }
    public String roman() { return roman; }
    public String title() { return title; }
    public String description() { return description; }
    public int duration(int cut) { return duration - 2 + (cut == 4 || cut == 7 || cut == 10 || (cut > 0 && cut%3 == 0) ? 1 : 0); }
    public int impact(int cut) { return impact - 1 + (cut > 0 && cut%3 == 0 ? 1 : 0); }
    public int interval() { return interval; }
    public int guardTicks() { return guardTicks; }
    public float guardChance() { return guardChance; }
    public int burst() { return burst; }
    public boolean oneHanded() { return oneHanded; }
    public static CombatForm effective(CombatForm selected,boolean dual,boolean staff) {
        if(selected==TERAS_KASI)return TERAS_KASI;
        if(staff)return STAFF;
        if(selected==STAFF)return SHII_CHO;
        return selected==JAR_KAI&&!dual?MAKASHI:selected;
    }
    public static CombatForm safe(int id) {
        CombatForm[] all = values();
        return id >= 0 && id < all.length ? all[id] : SHII_CHO;
    }
    public static int safeId(String name) {
        try { return valueOf(name).ordinal(); } catch (IllegalArgumentException | NullPointerException ignored) { return 0; }
    }
    public static CombatForm fromName(String name) { return safe(safeId(name)); }
}

