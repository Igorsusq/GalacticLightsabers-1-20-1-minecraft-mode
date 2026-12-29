package com.igorsusq.galacticlightsabers.combat;
public enum CombatForm {
 SHII_CHO("I","Шии-Чо","Широкие размашистые атаки и базовые парирования."),
 MAKASHI("II","Макаши","Точная дуэльная техника, выпады и финты одной рукой."),
 SORESU("III","Соресу","Компактная защитная стойка и короткие контратаки."),
 ATARU("IV","Атару","Акробатические атаки, вращения и прыжки."),
 SHIEN("V","Шиен","Отражение и перенаправление атак."),
 DJEM_SO("V","Джем Со","Мощные удары и силовые контратаки."),
 NIMAN("VI","Ниман","Сбалансированные переходы между атакой и защитой."),
 JUYO("VII","Джуйо","Агрессивные быстрые связки."),
 VAAPAD("VII","Ваапад","Контролируемая агрессия и непрерывные связки.");
 public static final String TAG="GalacticLightsabersCombatForm";
 private final String roman,title,description;
 CombatForm(String r,String t,String d){roman=r;title=t;description=d;}
 public String roman(){return roman;} public String title(){return title;} public String description(){return description;}
 public static CombatForm safe(int id){CombatForm[] a=values();return id>=0&&id<a.length?a[id]:SHII_CHO;}
 public static int safeId(String name){try{return valueOf(name).ordinal();}catch(Exception ignored){return 0;}}
 public static CombatForm fromName(String name){return safe(safeId(name));}
}