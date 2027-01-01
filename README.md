# Galactic Lightsabers 0.4.0-preview.4

Тестовая версия для Minecraft Java 1.20.1, Forge 47.4.4, Java 17.
Основа проекта — Igorsusq/GalacticLightsabers-1-20-1-minecraft-mode, коммит a39c3d1.

## Установка

1. Убери предыдущий JAR Galactic Lightsabers из папки mods тестового профиля. Оставь только одну версию.
2. Скопируй актуальный `galacticlightsabers-0.4.0-preview.3.jar` в `mods`.
3. Установи [PlayerAnimator для Forge 1.20.1](https://maven.kosmx.dev/dev/kosmx/player-anim/player-animation-lib-forge/1.0.2-rc1+1.20/player-animation-lib-forge-1.0.2-rc1+1.20.jar) для анимаций рук игрока от третьего лица.
4. Установи GeckoLib 4.8.6 для Forge 1.20.1: [версия 4.8.6](https://modrinth.com/mod/geckolib/version/l8N3pwg6). Он объявлен обязательной зависимостью сборки 0.3.1-preview.
5. Установи Epic Fight 20.15.5 для Forge 1.20.1.
6. Запусти игру через профиль Forge. В сетевой игре установи одинаковые версии мода и всех трёх зависимостей на клиент и сервер.

## Выносливость и Сила

Игрок и Пло Кун имеют 100 выносливости. Блок или парирование стоит 25 за попадание. Нулевой запас оставляет поглощение 20% и шанс парирования 30% в обычном окне. Отпусти блок для восстановления 4 единиц за тик. Полоса над хотбаром показывает четыре деления.

Молнии идут из обеих рук до 12 секунд. Анимация рук требует playerAnimator. Звук оригинальный.

K открывает выбор стороны. ЛКМ по половине круга, затем по центру или Enter. Выбор сохраняется после смерти. Менять сторону можно повторно. Джедай нажимает G со свободной второй рукой. Через 4 тика толчок отбрасывает видимые цели в секторе 70° до 8 блоков. Прямого урона нет. Восстановление 4 секунды после взмаха.

Включённый меч и ПКМ блокируют фронтальные импульсы молний. Если импульс приходится на первые 4 тика блока, он возвращается в атакующего (3 магического урона). У парирования общий с ближним боем интервал в 20 тиков.

Ситх со свободной второй рукой удерживает G. Разряд идёт по прицелу до первой цели или стены на расстоянии до 12 блоков. Заряд занимает 4 тика, затем 24 импульса по 3 единицы магического урона каждые 10 тиков. Отпусти G для остановки. Перезарядка занимает 80 тиков. Клавиши переназначаются в управлении.

Вид от третьего лица использует playerAnimator. Для Complementary попробуй Bloom и labPBR. Яркие дуги используют текстурированную сетку, клиентский блочный свет и карты материалов. Отображение эмиссии сущностей зависит от шейдера. Цвет источников блочного света ванильный.

## Тренировка с Пло Куном
Пло Кун использует толчок свободной рукой, с замахом в 4 тика и КД 6 секунд. Он определяет направленные на него молнии по серверному лучу, поднимает меч между завершёнными атаками, переоткрывает блок перед отдельными импульсами и отступает при исчерпании стамины. Вверху экрана виден его запас выносливости во время занятия. Толчок отбрасывает только ученика и сам не наносит урона.

1. Выбери яйцо призыва Пло Куна на вкладке Galactic Lightsabers или используй команду `/summon galacticlightsabers:plo_koon ~ ~ ~`. Тренер не появляется естественным образом. У него синий меч, 100 HP и скин из приложенного файла Plo_Koon.png.
2. Нажми T, выбери форму и подтверди Enter. При конфликте с чатом переназначь клавишу в настройках. Нажми ПКМ по тренеру пустой основной рукой. Появится сообщение о начале поединка и выбранной форме. Тренер использует эту форму до окончания занятия. Возьми свой меч и нажми R. Для проверки блока и урона лучше использовать режим выживания.
3. Следи за замахом. Тренер включает меч через 0,5–2,5 секунды и начинает бой после полного выдвижения клинка. Для каждой формы используются свои двенадцать движений и интервалы. Попадание происходит через 2–6 тиков после замаха в зависимости от формы и удара. Тренер умеет сближаться, отходить, смещаться в сторону, реагировать на готовность твоей атаки, поднимать блок, парировать и отражать стрелы. При разрыве дистанции или потере видимости во время замаха удар может промахнуться.
4. Чтобы остановиться, снова нажми ПКМ пустой основной рукой или отойди на 16 блоков. Тренировка также заканчивается через 3 минуты при 20 TPS, при выходе игрока и при снижении его здоровья до 4 HP или ниже. Участвует по одному игроку. Здоровье тренера восстанавливается после боя.
5. Для тренировки обычный удар Пло Куна ограничен 4 HP до брони. Урон игрока оставлен прежним. Защита от добивания действует между участниками во время занятия. Урон от других мобов, падений, огня и эффектов может быть смертельным.

## Свет клинков

Каждый клинок освещает окружающие блоки на клиенте. Яркость зависит от длины клинка и достигает уровня 14. Свет уходит при складывании меча или смене предмета. В мире не создаются временные блоки, а расчёты появления мобов на сервере остаются прежними. Используется обычный цвет блочного света Minecraft. Цвет клинка и его ореола задают текстуры.

Проверь свет в тёмной комнате у стены, пройдись с включённым мечом, сложи его и смени слот. Сделай один проход без шейдеров, затем с Complementary. Моды, полностью заменяющие движок освещения, могут отключить подсветку. Пло Кун тоже светит своим мечом, поэтому для проверки полной темноты отойди от него.

## Бой в версии 0.2.3

Возьми меч в основную руку и включи его клавишей R. Гул всех четырёх мечей стал тише на 15% по сравнению с версией 0.1.5.

- ЛКМ с включённым мечом начинает замах. Контакт через 2–6 тиков, вся атака занимает 5–11 тиков. Повторные клики до завершения не ставятся в очередь. На контакте исходная цель должна оставаться под прицелом и в зоне досягаемости. Взмах в воздухе тоже требует восстановления. Для сетевой игры обнови обе стороны до 0.2.3.
- ПКМ блокирует 100% урона при наличии выносливости. Защита действует в секторе 120° перед игроком, по 60° в каждую сторону. Атаки со спины, магию и взрывы блок не останавливает.
- Блок отражает летящие спереди обычные, зельевые и спектральные стрелы по направлению взгляда. Трезубцы и другие типы снарядов не отражаются.
- При встречной атаке двух бойцов с активными клинками в пределах 3,5 блока попадание во время встречного замаха вызывает столкновение. Урон отменяется, обоих отталкивает, видны искры.
- В F5 при свободной второй руке игрок держит включённый меч двумя руками, кроме одноручной формы Макаши. Положи во вторую руку предмет, чтобы перейти на одноручный хват. От первого лица меняется положение меча, руки отдельно не рисуются. Для игрока в F5 нужен playerAnimator. У тренера своя модель с теми же кривыми движения.
- Начни блок в последние 0,2 с перед попаданием. Успешное парирование отменяет урон и отталкивает нападающего. После успеха до следующего парирования проходит минимум 1 с. Обычная защита в это время работает. Отпусти ПКМ перед следующей попыткой.
- Проверь защиту в выживании против зомби. Сначала держи ПКМ заранее, затем попробуй поднять клинок перед ударом. Для сравнения повернись спиной. Переключи вид клавишей F5, чтобы проверить анимации.

## Формы боя

В каждой форме двенадцать ударов. Нажимай ЛКМ после завершения движения. Если между началами ударов проходит больше 1,2 секунды, меняется начало серии. Для одиночных ударов чередуются номера 1, 4, 7 и 10. После точного парирования отпусти ПКМ и нажми ЛКМ в течение секунды для контратаки № 7 или № 8. Она также требует замаха и восстановления. Пло Кун продолжает последовательность после блока. При столкновении клинков оба бойца получают отдачу, искры появляются между ними. Пло Кун тоже может ответить после парирования.

| Форма | Анимации | Поведение тренера |
|---|---|---|
| I Шии-Чо | Горизонталь, диагональ, верхний удар | Базовая последовательность |
| II Макаши | Одноручная стойка, выпад, финт, короткий срез | Точные быстрые замахи |
| III Соресу | Закрытая стойка, короткие контрудары | Частый и длительный блок |
| IV Атару | Широкие восходящие и нисходящие дуги | Наступательная манера |
| V Шиен | Наклонный блок, перенаправляющие удары | Акцент на защиту |
| V Джем Со | Высокая стойка, тяжёлые двуручные удары | Длинный замах и восстановление |
| VI Ниман | Низкая стойка, смешанные переходы | Равномерный темп |
| VII Джуйо | Быстрые агрессивные связки | До трёх атак до блока |
| VII Ваапад | Чередование противоположных дуг | Быстрые связки с защитой |

На двуручных стойках обе кисти рассчитаны по оси рукояти. В Макаши свободная рука прикрывает корпус. Положение рук само по себе не даёт дополнительного блока. Разворот головы и наклон взгляда учитываются от третьего лица в пределах 30° от корпуса. Траектории общие для первого лица, PlayerAnimator и модели тренера. Движение рук сглаживается при смене формы, защита имеет обратную реакцию на попадание или парирование, полученную с сервера. Акробатические дуги Атару пока не меняют физику игрока, не добавляют прыжки или сальто. Характеристики урона игрока, блок и парирование прежние. Момент контакта у игрока и NPC зависит от формы и номера удара. Сила атаки игрока учитывает стандартное восстановление урона Minecraft.

Для теста последовательно запусти занятия всех девяти форм. Сравни удержание, двенадцать ударов, блок, смену формы в середине удара и парирование. Проверь переключения с предметом во второй руке, движение и вид F5. Установи одну и ту же версию на клиент и сервер (сетевой протокол обновлён).

## Громкость взмахов

Звук атаки запускается у каждого игрока не чаще раза в 16 игровых тиков. Громкость взмаха снижена с 0,80 до 0,32. На урон, попадания и скорость атак ограничение не влияет. Громкость поворотов снижена с 0,64 до 0,21. При плавном наведении и во время взмаха звук поворота не запускается. Для проверки сделай несколько быстрых ударов по воздуху, затем медленно осмотрись и резко повернись.

## Новые эффекты

Отключи предыдущий тестовый ресурспак GalacticLightsabers-Sound-Test. Новые эффекты уже в JAR. Гул джедайских мечей сохранён из версии 0.1.3. Для замены только этого звука включи отдельный архив Jedi-Hum-Original.zip через меню ресурспаков, не распаковывая его.

Для красного меча включение, гул и выключение взяты из предоставленного файла Sith Lightsaber Sound FX. Для остальных клинков включение и выключение взяты из Lightsaber Sound Effect HQ. Взмахи и столкновения взяты из второй записи, для ситхов изменены высота и скорость. В звуке движения смешаны фрагменты записей и дополнительный синтезированный гул. Проверь права на записи перед публичной публикацией.

Камера управляет отдельным локальным звуком поворота активного меча в основной руке. Проверь плавное и резкое движение по горизонтали, взгляд вверх и вниз, возврат к неподвижному гулу, переключение F5 и смену слота.

## Complementary

Добавлены карты labPBR для ядра и цветной оболочки каждого клинка. Для Complementary Reimagined r5.10.1 оставь RP Support в режиме Integrated PBR+. В Materials → IntegratedPBR+ Materials → Other IPBR+ Features выбери IPBR+ Emissive Mode → labPBR > IPBR+. В Camera включи Bloom. Альтернативный режим RP Support → labPBR. В других версиях названия пунктов могут отличаться. Для первого теста отключи другие ресурспаки, изменяющие модели или текстуры мечей.

Проверь вид клинка в темноте, под открытым небом и при переключении от первого к третьему лицу. За окружающий свет отвечает клиентский модуль BladeLights. Проверка на графическом клиенте с шейдерами ещё требуется.

## Что проверить

- В творческом режиме открой вкладку Galactic Lightsabers. Должны появиться четыре разные рукоятки. Красную можно получить командой `/give @s galacticlightsabers:red_lightsaber`.
- Возьми меч в основную руку. Клавиша R выдвигает и убирает клинок за 8 игровых тиков (около 0,4 с). Повторное нажатие во время движения меняет направление. При конфликте переназначь кнопку в настройках управления.
- Проверь рукоятки в инвентаре, в руках от первого и третьего лица (F5) и на земле. Нажми F3+T для перезагрузки ресурсов и проверь ещё раз.
- Сделай взмах в воздухе и удар по цели. Сравни звук красного и синего мечей. Гул должен прекратиться после выключения или смены слота.
- Урон полностью заряженного обычного удара по цели без брони равен 10 единицам (5 сердец) при стандартных атрибутах. Как в исходнике, урон одинаков и с выключенным клинком.
- При проблемах приложи logs/latest.log и скриншот. Укажи цвет меча, положение камеры, включён ли клинок и какие ресурспаки или графические моды установлены.

## Разработка

Для Windows запусти `gradlew.bat clean build`, для Linux или macOS — `./gradlew clean build`. Готовый JAR появится в build/libs. Тестовый клиент запускается задачей runClient. Для первой сборки требуется сеть.

Исходники находятся в src/main/java, ресурсы в src/main/resources/assets/galacticlightsabers.
Для каждого предмета есть модель выключенной рукоятки и десять самостоятельных моделей клинка. Все кадры содержат ту же геометрию рукоятки. Объёмные модели используют elements без родителя item/handheld. Ссылка galacticlightsabers:item/jedi_hilt_atlas ведёт в textures/item/jedi_hilt_atlas.png. Файлы в корне проекта не участвуют в сборке.

Задача check также запускает шесть независимых Java-проверок, включая уникальность 108 траекторий, положение рукояти в обеих руках, 20 000 смешанных тиков, попадания и интервалы всех форм NPC. Задача verifySaberAssets запускается при build. Она проверяет модели, координаты, последовательность кадров, текстуры и ссылки на звуки. Также проверяются размеры карт материалов и диапазон свечения labPBR. Класс SaberAnimations задаёт движения рук через playerAnimator.


## 0.2.4-preview

- Три кнопки в главном меню: назад, стоп/воспроизвести, вперёд. Автоматический выбор не повторяет четыре предыдущие композиции, если установлено минимум пять дорожек. Музыка не зацикливается. Дыхание Вейдера — 10% при естественной смене композиции, максимум 10 секунд.
- Для дополнительных дорожек установите приватный ресурс-пак GalacticLightsabers-menu-playlist.zip: он содержит сами записи и отдельные потоковые звуковые события. Без него доступна только встроенная дорожка.
- Удалён отдельный billboard-эффект, который отрывался от клинка. Сам клинок и labPBR-эмиссия сохранены.
- Экспериментальная поддержка цветного света предмета в руках локального игрока для Oculus + Complementary r5.10.x. Включите Held Lighting и Colored Lighting в шейдере. При поддерживаемом шейдере обычный свет от локального меча отключается; остальные сущности и шейдерпаки сохраняют обычную подсветку. Проверка с реальным графическим клиентом требуется.

## 0.2.5-preview

- Все семь аудиособытий зарегистрированы. При смене мелодии старый поток останавливается по экземпляру и ID, новый запускается через два тика. Название и число реально загруженных треков отображаются под кнопками; в latest.log ищите [GL menu]. Для CI дополнительных пользовательских музыкальных файлов нет; конечный приватный JAR комплектуется шестью дорожками и эффектом дыхания.
- Совместимость с Oculus 1.8.0 и Complementary Reimagined r5.9.3. Опционально используйте приватную копию пользовательского шейдерпака с суффиксом Galactic-RGB, которая добавляет отдельные RGB-источники независимо от ACT. Обычный свет локального меча убирается после подтверждения обоих хуков; в latest.log ищите [GL light].
- Серверный радиус помощи при наведении: молнии .55 блока до 12 блоков, меч .42 до 3.5 блока в выживании. Проверяется реальная поверхность цели и препятствия. Молнии получили плавные разветвления и интерполяцию.
- Звук каждого взмаха запускается в момент клиентской анимации, без старого ограничения для игроков и Пло Куна. Взмах, постоянный гул и звук поворота увеличены на 15%. Для сетевой игры обновите обе стороны до 0.2.5.


### 0.2.6-preview — Force lightning mesh
- Two procedural six-sided emissive cores, preserved translucent halo, companion filaments and tapered secondary branches.
- Shared arm-angle and hand-origin calculation, interpolated yaw and pitch, mirrored camera basis.
- New looping mono sound from the supplied lightning SFX, alongside the retained legacy sound.
- Local caster uses the existing Complementary RGB handheld shader hook (blue); without RGB support, existing neutral client block light remains available. Remote players retain neutral light. Reuse the Galactic-RGB Complementary r5.9.3 patch from 0.2.5.
- Force lightning now independently targets up to six visible entities in a 40° full cone (±20° from aim), at most 12 blocks away. Each target receives the existing 3 damage per pulse (every 10 ticks), subject to guard and team/PvP checks. No damage chains outside the cone or through blocks. The cooldown and menu implementation are unchanged. Update both client and server (network protocol 12). Separate Force power levels are reserved for a future update. User-supplied additional menu audio can be added as before by local packaging.
- Runtime verification: test first/third person at different yaw and pitch, RGB with Oculus, start/stop sound, reflected arcs and FPS. CI checks compilation; not a GPU/gameplay test.

## 0.2.8-preview — blade effects

- Directional, color-matched blade trails with an illuminated outer rim and a smooth age-based fade. Samples are capped and reset on retraction, viewpoint changes and discontinuous movement.
- Server-confirmed melee hits, blocks and clashes have separate warm spark bursts. A blade clash uses a short white/gold flash and, where recent rendered blade geometry agrees with the server, places it at the nearest point of the two blades.
- The tip can graze solid block collision shapes, including floors, and produce small outward sparks. This is purely visual, with a cooldown and no block or damage changes. First- and third-person held blades use the actual render pose.
- Network protocol 14 requires matching 0.2.8-preview client and server versions. Geometry/timing tests are included in both Gradle and CI. Visually check all colors, fast swings, PvP/Plo Koon, first/third person and block contact in-game; shader packs may affect emissive effects.

## 0.2.9-preview — Force lightning presentation

Faster procedural multi-scale arcs, travelling thickness pulses, intermittent branching, shared exposure budget for all visual streams, restrained block light sampled along both hands' beams, and a blue surface wash on exposed solid block faces. Mono loop and ignition crack synthesized from the reference clip's noise-band statistics, without its dialogue or music. Vanilla light is scalar; the blue wash is a visual approximation rather than a replacement RGB lighting engine. ForcePower, damage, target selection, splash, cooldown and the network protocol are unchanged. Verify with and without shaders in-game.


## 0.2.17-preview

- T: Jar’Kai requires two separate active single-bladed sabers; R toggles both.
- Red double-bladed saber: creative tab or `/give @s galacticlightsabers:red_double_lightsaber`; automatically uses its staff moveset.
- K selects a Force alignment; J selects Saber Throw; G throws, a second press recalls. Both Jedi and Sith can use it with an active main-hand saber.
- Thermal decals are attached to the first contacted block outline and camera-occluded; face offset is stable.

## 0.2.18-preview — faction duels
- Plo Koon belongs to Jedi; Darth Maul belongs to Sith. Opposing factions automatically acquire visible enemies within 26 blocks; aligned players are treated as members, unaligned players are neutral. Creative/spectator players are not targeted.
- NPC sabers are retracted outside combat; Plo alternates Shien/Djem So, Maul uses Juyo, staff and Teräs Käsi kicks. The rear staff blade activates for multiple enemies; both NPCs use Force push, pull and saber throw, not lightning.
- R toggles the primary blade; Shift+R toggles the staff rear blade independently. T selects Teräs Käsi; V guards while unarmed or holding an inactive/non-saber item. G throws/recalls an active saber after choosing the ability in J.
- Spawn eggs in the mod tab; commands: `/summon galacticlightsabers:plo_koon` and `/summon galacticlightsabers:darth_maul`.
- Faction hostility and form checks are automated; gameplay, shaders, decal occlusion and NPC animation appearance require a real client test.


## Анимационный стек 0.3.1

- **PlayerAnimator** остаётся слоем анимации игрока: стойки, руки, корпус и переходы в F5.
- **GeckoLib 4.8.6** — основной инструмент для keyframe-анимаций отдельных NPC/моделей, предметов и будущих анимированных частей экипировки.
- **Blockbench** — редактор моделей и ключевых кадров, не runtime-зависимость. Экспорт моделей выполняется в GeckoLib/Bedrock JSON.
- **Собственная процедурная система** остаётся для IK рук, точек хвата, ног, переноса веса, тайминга попаданий и серверной логики. Не переносить серверную боевую механику в клиентские анимации.
- **AzureLib не подключать вместе с GeckoLib**: это альтернативный движок на основе GeckoLib, а не обязательное дополнение. Два параллельных animation runtime увеличат риск конфликтов и не дадут пользы текущему ригу.

### План интеграции GeckoLib

1. Сначала подтвердить разрешение зависимости и успешную Forge-сборку с GeckoLib 4.8.6.
2. Создать отдельные Blockbench geo/animation assets для NPC, не удаляя существующие текстуры и PlayerModel.
3. Подключать GeckoLib по одному визуальному слою за раз; сначала тестовая модель/плащ, затем боевые NPC.
4. Перенести синхронизацию в уже существующие серверные события удара/блока/парирования. Клиент воспроизводит анимацию, сервер остаётся источником истины.
5. Проверить dedicated server, F5, сетевую задержку и производительность при нескольких NPC.

В 0.4.0 боевые анимации игрока переданы Epic Fight.

### 0.3.1-preview.1 — экспериментальный GeckoLib renderer Пло Куна

- GeckoLib 4.8.6 и PlayerAnimator сохраняются. Модель использует исходный скин, 16 костей, отдельные локти/колени и точки крепления двух мечей. Добавлены циклы покоя, ходьбы, боевой ходьбы, стойки, блока и толчка, а также 12 тестовых клипов ударов.
- В обычном запуске сохраняется прежний `PloRenderer`. Для визуальной проверки добавьте `-Dgalacticlightsabers.experimentalGeoPlo=true` в аргументы JVM клиента и перезапустите игру. Чтобы вернуться к прежнему рендереру, удалите аргумент. Эксперимент ещё не имеет проверенной точности двуручного IK, процедурных плащей и всех спецприёмов.
- Время начала NPC-удара теперь синхронизировано с сервером для всех трёх NPC; клиент не начинает просроченный удар сначала. Протокол обновлён до 28: клиент и сервер должны использовать одну сборку.
- Вспышки парирования/столкновения используют ближайшие отрезки свежих клинков после кадра, когда есть надёжные визуальные данные; fallback — серверная точка. Это не изменение правила нанесения урона.
- Плавнее затухание отменённой атаки и вход в блок; ротация равноприоритетных NPC в одной линии атаки, без прерывания уже начатой атаки союзника.

Проверка в игре перед продвижением из preview: Пло Кун в обычном и экспериментальном вариантах, ходьба/стойка/блок/все виды ударов, повторный удар, меч на поясе/в руке, offhand, бросок, дуэль с Молом и Сидиусом, F5 и отдельный сервер. Контроллеры и ресурсы — первый прототип, не финальная хореография.


## GeckoLib 4.8.6 — NPC controller prototype

Plo Koon, Darth Maul and Darth Sidious now implement GeckoLib's `GeoEntity` contract and own independent animation caches. Each NPC registers a locomotion controller (idle/walk) and a combat controller (guard/attack/Force push). Matching GeoModel and animation JSON assets are included under `assets/galacticlightsabers/geo/entity` and `animations/entity`.

**Renderer migration is opt-in for Plo Koon.** The experimental `PloGeoRenderer` is available with JVM argument `-Dgalacticlightsabers.experimentalGeoPlo=true`; without it, the established `PloRenderer` remains the default. The opt-in renderer preserves the current skin and sword/belt attachment points, while the old renderer retains its procedural robe and articulated layers. Darth Maul and Darth Sidious have controller/animation groundwork, but still use the established renderer until their dedicated GeckoLib models are authored and tested.

### NPC animation renderer selection

For normal gameplay, use the articulated procedural renderer (the default). It is responsible for the shared combat pose, two-bone elbow/arm rig, saber grip alignment, torso counter-rotation and footwork.

The earlier GeckoLib renderers are experimental model previews only. Do **not** enable the old JVM flags `-Dgalacticlightsabers.experimentalGeoPlo=true` or `-Dgalacticlightsabers.experimentalGeoSith=true` for realistic combat testing: those previews do not yet reproduce the full procedural combat rig. Remove both flags if they were previously added.

GeckoLib 4.8.6 remains a supported dependency and is retained for authored NPC/model animation work. PlayerAnimator handles legacy player poses outside Epic Fight mode.


## Серии Epic Fight 20.15.5

Включи боевой режим Epic Fight и зажги меч. Выбери форму в меню Galactic Lightsabers. Проверь пять обычных ударов подряд, затем атаку на спринте и удар в прыжке. Серии собраны из штатных анимаций Epic Fight. Некоторые движения повторяются между формами.

| Форма | Последовательность обычных ударов | H |
| --- | --- | --- |
| Шии-Чо | SWORD_AUTO1 → SWORD_AUTO2 → SWORD_AUTO3 → LONGSWORD_AUTO2 → TACHI_AUTO3 | Размашистый удар |
| Макаши | SPEAR_ONEHAND_AUTO → SWORD_AUTO2 → LONGSWORD_LIECHTENAUER_AUTO3 → SWORD_AUTO1 → SPEAR_ONEHAND_AUTO | Тройной выпад |
| Соресу | LONGSWORD_LIECHTENAUER_AUTO1 → LONGSWORD_LIECHTENAUER_AUTO2 → SWORD_AUTO3 → SWORD_AUTO1 → LONGSWORD_LIECHTENAUER_AUTO3 | Ответ двумя руками |
| Атару | UCHIGATANA_AUTO1 → TACHI_AUTO2 → UCHIGATANA_AUTO3 → TACHI_AUTO1 → TACHI_AUTO3 | Рывок клинком / удар после сальто |
| Шиен | TACHI_AUTO1 → SWORD_AUTO2 → TACHI_AUTO3 → LONGSWORD_AUTO2 → UCHIGATANA_AUTO3 | Смена направления |
| Джем Со | GREATSWORD_AUTO1 → GREATSWORD_AUTO2 → LONGSWORD_AUTO3 → TACHI_AUTO2 → GREATSWORD_AUTO1 | Гильотина |
| Ниман | LONGSWORD_AUTO1 → LONGSWORD_AUTO2 → LONGSWORD_AUTO3 → SWORD_AUTO2 → LONGSWORD_LIECHTENAUER_AUTO3 | Быстрый срез |
| Джуйо | UCHIGATANA_AUTO1 → UCHIGATANA_AUTO2 → UCHIGATANA_AUTO3 → SWORD_AUTO2 → TACHI_AUTO3 | Ускоренный финиш |
| Ваапад | TACHI_AUTO1 → UCHIGATANA_AUTO2 → TACHI_AUTO3 → UCHIGATANA_AUTO1 → UCHIGATANA_AUTO3 | Круговой разрез |
| Джар’Кай | SWORD_DUAL_AUTO1 → SWORD_DUAL_AUTO2 → SWORD_DUAL_AUTO3 → DAGGER_DUAL_AUTO3 → DAGGER_DUAL_AUTO4 | Танец двух клинков |
| Саберстафф | SPEAR_TWOHAND_AUTO1 → SPEAR_TWOHAND_AUTO2 → TACHI_AUTO3 → TACHI_AUTO2 → SPEAR_TWOHAND_AUTO1 | Вихрь |
| Терас Каси | FIST_AUTO1 → FIST_AUTO2 → FIST_AUTO3 → FIST_AUTO2 → FIST_AUTO3 | Серия рукопашных ударов |

Для Джар’Кай зажги два отдельных меча. С одним клинком включается Макаши. Двусторонняя рукоять автоматически выбирает саберстафф, кроме режима Терас Каси. Для выключенной рукояти предусмотрены движения кулаками. Набор Терас Каси здесь относится к предмету в основной руке. Пустую руку по-прежнему обрабатывает базовая система.

Для проверки в мультиплеере смени форму с тем же мечом и проверь стойку со второго клиента. При сцеплении нажатие атаки должно давать давление без нового удара. Проверь смену режима во время замаха, бросок меча и возврат. NPC пока используют прежнюю систему анимаций.

### Управление 0.4.0-preview.3 в режиме Epic Fight

- H запускает приём текущей формы на земле. Расход составляет 22, 28 или 34 единицы выносливости Galactic Lightsabers, восстановление занимает 2,2–3,4 секунды. Перед ударом отпусти блок.
- В первые 14 тиков после парирования H даёт контрудар за 12 единиц с восстановлением 1,2 секунды, если общий таймер уже истёк. Для Терас Каси остаётся рукопашная серия.
- Z даёт перекат назад, W + Z вперёд, A/D + Z шаг в сторону. В Атару W + Z запускает прыжок, C даёт сальто. Нажми H на земле с 18-го по 25-й тик от начала сальто для добивания. Для обеих акробатических техник используется анимация Phantom Ascent.
- X даёт короткий отход. Во время сцепления нажимай атаку. Приёмы и перекаты во время сцепления заблокированы.
- При активном мече горизонтальный сдвиг от анимации удара уменьшен до 3,5% и ограничен 0,012 блока за вызов. Ввод движения, падение и отбрасывание этим ограничением не затрагиваются.

Проверка на ровной площадке. Без нажатия направления сравни координаты до и после серии, затем проверь перекаты у стены, парирование и сцепление с другим игроком. Обычный меч Minecraft должен сохранить исходный шаг Epic Fight.

## 0.4.0-preview.4

Клон (20 HP) и бластер доступны в творческой вкладке. ПКМ стреляет. После 15 выстрелов (кроме творческого режима) начинается автоматическая перезарядка на 36 тиков. Клон держит дистанцию, отходит при сближении, стреляет очередями по противникам джедаев. Зажжённый меч в блоке/контакте или толчок и круговой импульс отражают лазерный снаряд. Отражение выбирает прежнего владельца в 70% случаев; стены и перемещение цели могут помешать попаданию. Добавлены направленные удары с WASD при обычной атаке в любой форме (для разных типов оружия отдельные серии), окно H после идеального уклонения, давление в сцеплении, 20 тиков потери равновесия при истощении защиты и восемь экспериментальных собственных скелетных анимаций. Визуальная проверка требует запуска игры.
