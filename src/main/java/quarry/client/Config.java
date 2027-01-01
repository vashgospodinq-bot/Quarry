package quarry.client;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.fabricmc.loader.api.FabricLoader;

@Environment(EnvType.CLIENT)
public class Config {
   public static final String[] THEME_NAMES = new String[]{
      "Ember", "Christmas", "Pine", "Gold", "Rose", "Owl", "Violet", "Ocean", "Mint", "Lime", "Ice", "Sunset"
   };
   public static final int[] THEME_COLORS = new int[]{
      -30133, -1555125, -12599446, -868018, -33839, -13250330, 0xFF8B5CF6, -11826177, -10688832, -4788150, -6628097, -41334
   };
   public static final int[] THEME_COLORS2 = new int[]{
      -11930, -12599446, -5705544, -30133, -25994, -11826177, -33839, -13244720, -11826177, -12599446, -3557633, -19641
   };
   static final int CUSTOM = THEME_NAMES.length;
   static int customMid;
   static int customA = 0xFF9768FF, customB = 0xFF4ADDEC;
   public static final String[][] FEATURES = Nova.modules(new String[][]{
      {"Visuals","gearfx","Gear Motion","Столкновения клинков, лук, щит, зелья и броня"},
      {"Visuals","memories9","Echoes","Кристалл, след боя, полёт и память места"},
      {"Interface","hudguard","HUD Guard","Свободное место без пересечений панелей"},
      {"Helper","stockbook","Storage Journal","Открытые сундуки сеанса · .stock"},
      {"Helper","cleanshot","Clean Screenshot","F2 без интерфейса в мире"},
      {"Helper","kitcheck","Kit Check","Проверка экипировки и расходников · .kit"},
      {"Helper","droplock","Drop Confirm","Двойное Q для ценных вещей"},
      {"Helper","economyfps","Idle FPS","Лимит кадров в меню и фоне"},
      {"Helper","fpsbudget","FX Budget","Лимит детализации и дальности"},
      {"Visuals","habitatfx","Living Details","Окна, костры, книги, ткани и фонари"},
      {"Visuals","weatherscape","Season Details","Таяние, трещины и дождь на стекле"},
      {"Visuals","nightscape","Deep Space","Спутники, галактики и солнечные вспышки"},
      {"Visuals","accretion","Gravity Well","Линзирование звёзд и диск аккреции"},
      {"Visuals","dimensionart","Outer Worlds","Своя атмосфера Края и Нижнего мира"},
      {"Visuals","surfacefx","Water Studio","Волны, пена и отражения видимой сцены"},
      {"Visuals","bladecraft","Blade Temper","Нагрев, иней или руны на клинке"},
      {"Visuals","liquidworld","Liquid World","Лёгкая волна преломления по краям экрана"},
      {"Visuals","portalhands","Portal Hands","Вращающийся звёздный портал на руках"},
      {"Visuals","crystalsteps","Crystal Steps","Кристаллы вырастают вдоль пути"},
      {"Visuals","bloodmoon","Blood Moon","Багровый диск и алое свечение ночью"},
      {"Visuals","dimensionshift","Dimension Shift","Цветовая шторка при смене мира"},
      {"Visuals","butterburst","Butterfly Burst","Бабочки при приземлении"},
      {"Visuals","petreact","Pet Interaction","Питомец подпрыгивает и реагирует на удары"},
      {"Visuals","capedesign","Cape Designer","Узор и градиент темы на своём плаще"},
      {"Visuals","liquidtips","Liquid Tooltips","Стеклянная карточка предмета в инвентаре"},
      {"Visuals","forecast","Durability Forecast","Оценка числа использований инструмента"},
      {"Visuals","livingmenu","Animated Background","Движущиеся полярные ленты в главном меню"},
      {"Helper","keycommand","Key Command","Для сервера · .localcmd H /home"},
      {"Helper","autocommand","Auto Command","При входе · .localcmd join /spawn"},
      {"Helper","autoheal","Auto Heal","При низком HP · .localcmd heal /heal"},
      {"Helper","autofix","Auto Fix","Починка в руке · .localcmd fix /fix"},
      {"Helper","commandmarkers","Command Markers","M · поставить метку на блоке"},
      {"Helper","corddropper","Cord Dropper","K · скопировать XYZ без отправки"},
      {"Visuals","viewmodel","View Model","Сдвиги и повороты обеих рук"},
      {"Visuals","hands3d","Hands 3D","Наклон руки в движении и при плавании"},
      {"Visuals","itemcolor","Item Color","Подсветка редкости предметов в слотах"},
      {"Interface","smoothcontainers","Smooth Containers","Плавное появление инвентаря"},
      {"Interface","smoothtab","Smooth Tab List","Плавное раскрытие списка игроков"},
      {"Visuals","prediction","Prediction","Полёт снарядов и точка встречи с блоком"},
      {"Visuals","blinkfx","Blink","Затухающие контуры движения друзей и игрока"},
      {"Helper","rghelper","Region Helper","Размер участка на сетке под ногами"},
      {"Helper","cartfinder","Cart Finder","Метки загруженных вагонеток"},
      {"Helper","playerutils","Auto Respawn","Возрождение после смерти"},
      {"Helper","chathelper","Chat Helper","Скрывает повторные сообщения подряд"},
      {"Interface","fulltab","Full Tab List","Все игроки · листай колёсиком с Tab"},
      {"Interface","smoothbuttons","Smooth Buttons","Анимация кнопок главного меню"},
      {"Visuals","fixedfov","Custom FOV","Свой угол обзора с поддержкой Zoom"},
      {"Visuals","selfname","See Own Name","Свой ник от третьего лица"},
      {"Visuals","friendmarkers","Friend Markers","Метки друзей с дистанцией"},
      {"Interface","hud_friends","Friends HUD","Кто на сервере · избранные первыми"},
      {"Interface","hud_binds","Key Binds","Клавиши активных модулей"},
      {"Interface","hud_totems","Totems HUD","Запас тотемов в инвентаре"},
      {"Helper","tnttimer","TNT Timer","До ближайшего взрыва в 32 блоках"},
      {"Helper","itemradius","Item Radius","Предметы на земле в заданном радиусе"},
      {"Helper","objectinfo","Object Info","Объект под прицелом и координаты блока"},
      {"Helper","betternear","Better Near","Видимые игроки рядом · до 64 блоков"},
      {"Visuals","bloomfx","Bloom FX","Мягкий ореол ярких деталей"},
      {"Visuals","motionblur","Motion Blur","Размытие при повороте камеры"},
      {"Visuals","rgbshift","Chromatic Aberration","Расщепление цвета у края кадра"},
      {"Visuals","focusblur","Depth of Field","Фокус на глубине под прицелом"},
      {"Visuals","screenreflect","Screen Space Reflections","Отражения по глубине видимой сцены"},
      {"Visuals","ambientshade","Ambient Occlusion","Контактные тени в углах"},
      {"Visuals","lensstar","Lens Flare","Цветные блики при взгляде на солнце"},
      {"Visuals","heatwave","Heat Distortion","Дрожание воздуха рядом с жаром"},
      {"Visuals","exposure","Auto Exposure","Осветление по яркости кадра"},
      {"Visuals","filmgrade","Color Grading","Цветовой баланс и контраст"},
      {"Visuals","underlens","Underwater Refraction","Искажение при погружении"},
      {"Visuals","shafts","Light Shafts","Радиальные лучи, закрываемые блоками"},
      {"Visuals","wetworld","Wet Blocks","Мокрый блеск на поверхностях под дождём"},
      {"Visuals","shaderdesk","Shader Editor",".shader · настройка фильтров в мире"},
      {"Visuals","inspectitem","Weapon Inspect","Зажми I для осмотра предмета"},
      {"Visuals","bladeaura","Sword Aura","Пульсирующая аура меча"},
      {"Visuals","trailv2","Weapon Trail 2.0","Двойной цветной след за взмахом"},
      {"Visuals","gripphysics","Hand Physics","Инерция при повороте и шаге"},
      {"Visuals","killblade","Kill Counter Sword","Счётчик побед у оружия"},
      {"Visuals","glovepulse","Animated Gloves","Световой узор на пустой руке"},
      {"Visuals","arcsword","Lightning Sword","Разряды на мече"},
      {"Visuals","mercury","Liquid Metal","Переливы металла от первого лица"},
      {"Visuals","dissolve","Weapon Dissolve","Растворение при смене предмета"},
      {"Visuals","swingedit","Custom Swing Editor","Настрой наклон, разворот и вынос"},
      {"Visuals","bowfocus","Bow Charge FX","Индикатор натяжения лука"},
      {"Visuals","shieldburst","Shield Impact","Вспышка при блоке щитом"},
      {"Visuals","totemedit","Totem Animation Editor","Цвет, размер и вращение всплеска"},
      {"Visuals","foodmotion","Eating Animation","Плавное движение во время еды"},
      {"Visuals","handjewels","Hand Cosmetics","Аксессуары из Hands от первого лица"},

      {"Helper","hitbearing","Damage Direction","Направление полученного удара"},
      {"Helper","fightlog","Fight History",".fights · последние 12 боёв за сессию"},
      {"Interface","hud_chainplot","Combo Graph","График серии за 8 секунд"},
      {"Helper","reactionlab","Reaction Trainer",".react · пять попыток на реакцию"},
      {"Interface","reticlelab","Crosshair Constructor",".aim · нарисуй свой прицел"},
      {"Interface","liquidlife","Liquid Hearts","Пульс, здоровье и поглощение"},
      {"Interface","foodmeter","Custom Hunger","Шкала сытости и насыщения"},
      {"Interface","xpflow","XP Wave","Волна прогресса уровня"},
      {"Interface","barmagnify","Hotbar Magnify","Увеличение активного предмета"},
      {"Interface","liquidchat","Liquid Chat","Стеклянная подложка сообщений"},
      {"Interface","scorestyle","Custom Scoreboard","Карточка счёта с цветовыми акцентами"},
      {"Interface","packstyle","Inventory Redesign","Оформление слотов и панели инвентаря"},
      {"Interface","hudgroups","HUD Groups","ПКМ по элементу · совместное перемещение"},
      {"Interface","hudbuilder","HUD Constructor",".buildhud · собрать набор виджетов"},
      {"Interface","visualstudio","Visual Studio",".studio · слои мира и конструктор эффектов"},
      {"Helper","invsort","Inventory Sort","Ctrl+S · рюкзак без хотбара"},
      {"Helper","chestsort","Chest Sort","Ctrl+Shift+S · открытый сундук"},
      {"Helper","finditem","Item Finder",".find имя · Ctrl+F, включая шалкеры"},
      {"Helper","tooltips","Better Tooltips","ID, количество, прочность при наведении"},
      {"Helper","armorcompare","Armor Compare","Сравнение с надетой бронёй"},
      {"Helper","craftcalc","Craft Calculator",".craft torch 64 · список рецептов .craft"},
      {"Helper","invprofiles","Inventory Profiles","Ctrl+Shift+1–3 сохранить, Ctrl+1–3 применить"},
      {"Helper","rejoin","Auto Reconnect","Одна попытка через 10 с · выход отменяет"},
      {"Helper","favservers","Server Favorites",".fav add / list / copy номер"},
      {"Helper","translate","Chat Translator","Локальный словарь игровых фраз EN ↔ RU · .tr"},
      {"Helper","chattabs","Chat Tabs","Ctrl+F в чате · ЛС, друзья и упоминания"},
      {"Helper","wordfilter","Chat Filter",".filter add / del / list · скрыть фразу"},
      {"Helper","photoedit","Screenshot Editor","Галерея · обрезка, отражение, ч/б"},
      {"Helper","routes","Waypoint Routes",".route дом шахта · .route stop"},
      {"Helper","deathlog","Death History",".deaths · последние 10 смертей"},
      {"Helper","srvnotes","Server Notes",".note текст · .note для просмотра"},
      {"Helper","brewcalc","Potion Calculator",".brew speed 6 · список зелий .brew"},
      {"Helper","analytics","Session Analytics",".stats · время, путь и бои"},
      {"Helper","profiler","Performance Advisor",".perf · FPS за минуту, память и пинг"},
      {"Helper","adaptivegfx","Performance Guard","Автоподбор плотности эффектов по FPS"},
      {"Visuals","waterwake","Interactive Water","Волны от шагов и входа в воду"},
      {"Visuals","fallmist","Waterfall Mist","Водяная пыль у подножия потоков"},
      {"Visuals","breakphysics","Block Break Physics","Осколки блока с отскоком"},
      {"Visuals","placefx","Block Placement","Световой контур нового блока"},
      {"Visuals","chestfx","Chest Animation","Золотые искры при открытии сундука"},
      {"Visuals","firetongues","Realistic Fire","Языки пламени и угли над огнём"},
      {"Visuals","smokeplume","Dynamic Smoke","Дым от костров и огня"},
      {"Visuals","falls3d","Volumetric Waterfalls","Водяные струи, пена и туман у водопадов"},
      {"Visuals","fireform","Realistic Fire","Языки пламени, жар и искры"},
      {"Visuals","cloudplus","Cloud Shadows Pro","Переменная плотность теней"},
      {"Visuals","flowerwings","Butterfly Garden","Бабочки над цветами"},
      {"Visuals","windcloth","Wind Physics","Общие порывы ветра для мира и плаща"},
      {"Visuals","snowkick","Interactive Snow","Снежные брызги при движении"},
      {"Visuals","lakeice","Frozen Lakes","Иней и узоры на льду"},
      {"Visuals","gatefx","Volumetric Portals","Пейзаж и память о последнем выходе"},
      {"Visuals","solardisk","Dynamic Eclipse","Затмение с солнечной короной"},
      {"Visuals","skycomets","Shooting Stars Pro","Кометы в ночном небе"},
      {"Visuals","clash","Sword Clash","Искры при блоке"},
      {"Visuals","rhythmfight","Combat Music","Ритм в такт бою"},
      {"Visuals","freezehit","Hit Freeze","Краткая остановка анимации удара"},
      {"Visuals","swordlevel","Weapon Evolution","Свечение оружия за комбо"},
      {"Visuals","shieldarc","Shield Dome","Энергетический щит при блоке"},
      {"Visuals","winhalo","Victory Crown","Венец после победы"},
      {"Visuals","finisher","Combo Finisher","Разные эффекты за серию ударов"},
      {"Helper","arrowfilm","Arrow Camera","Повтор полёта своей стрелы · .arrow"},
      {"Interface","magnet","HUD Magnet","Привязка к краям и панелям · Shift для свободного движения"},
      {"Interface","livecolor","Live Theme Editor",".tint · изменение цвета с предпросмотром"},
      {"Interface","favwheel","Quick Settings","Удерживай клавишу H для избранного"},
      {"Helper","fuzzy","Smart Search","Поиск по описанию и опечаткам"},
      {"Interface","keymap","Bind Manager",".keys · просмотр назначений"},
      {"Helper","comparepro","Config Compare Pro",".diff имя [фильтр] · выборочный перенос"},
      {"Helper","historybag","Inventory History",".baglog · последние поступления и потери"},
      {"Visuals","minidrake","Living Dragon","Дракон на плече и в полёте"},
      {"Visuals","starwings","Celestial Wings","Крылья из звёзд и созвездий"},
      {"Visuals","fluidcloth","Liquid Cape","Жидкий перелив на выбранном плаще"},
      {"Visuals","faceholo","Holographic Masks","Анимированный визор"},
      {"Visuals","bladeorbit","Floating Swords","Клинки за спиной"},
      {"Interface","stylelab","Cosmetic Studio","Смещение, цвет и размер эффектов персонажа"},
      {"Interface","realitylab","Reality Editor",".worldfx · настройки мира"},
      {"Interface","workshop","Quarry Workshop",".workshop · слои эффекта"},
      {"Interface","universe","Quarry Universe","Перетаскивай и приближай планету в главном меню"},
      {"Helper","director","Quarry Director",".replay · буфер кадров, I/O и E для записи AVI"},
      {"Interface","anatomy","Damage Anatomy","Направление урона на силуэте"},
      {"Interface","shieldvision","Shield Vision","Трещины на индикаторе щита"},
      {"Visuals","pearlland","Pearl Landing","Прогноз контакта жемчуга с блоком"},
      {"Interface","fightline","Fight Timeline","Хронология событий после боя"},
      {"Visuals","armorfracture","Armor Fracture","Светящиеся трещины повреждённой брони"},
      {"Visuals","sanctuary","Totem Sanctuary","Защитный купол после тотема"},
      {"Visuals","battlecalm","Combat Focus","Приглушение декораций в бою"},
      {"Visuals","impactmemory","Impact Memory","След позиций после боя"},
      {"Visuals","dynprints","Dynamic Footprints","Следы на песке, грязи и снегу"},
      {"Visuals","roofdrips","Rain Interaction","Струи и брызги с краёв крыш"},
      {"Visuals","caveair","Cave Atmosphere","Пыль, туман и капли в пещере"},
      {"Visuals","flightpad","Elytra Landing","Прогноз касания поверхности по скорости"},
      {"Visuals","livingwater","Living Water","Круги на воде от существ и предметов"},
      {"Visuals","frostbreath","Frost Breath","Пар при дыхании на морозе"},
      {"Visuals","biomefade","Biome Transition","Мягкая смена цвета и дымки"},
      {"Visuals","contactshade","Dynamic Shadows","Контактные тени предметов и существ"},
      {"Visuals","stormrange","Storm Distance","Молнии и задержка грома"},
      {"Interface","airbubbles","Underwater Oxygen","Пузырьки и запас воздуха"},
      {"Interface","liquidnotice","Liquid Notifications","Общая капсула уведомлений"},
      {"Interface","invheat","Inventory Heatmap","Недавно изменённые слоты"},
      {"Interface","contextbar","Smart HUD","Полёт, бой и путешествия"},
      {"Visuals","potionaura","Potion Aura","Спирали цвета эффектов"},
      {"Interface","flightloot","Smooth Item Pickup","Дуга к ячейке хотбара или к рюкзаку при подборе"},
      {"Interface","slotmotion","Inventory Transitions","Плавный перенос между ячейками при смене предмета"},
      {"Interface","silkslots","Living Inventory","Шёлковые переливы под зачарованными предметами"},
      {"Interface","stackfill","Stack Gauge","Индикатор заполнения неполных стопок"},
      {"Interface","slotshadow","Soft Item Shadows","Мягкие тени под предметами в контейнерах"},
      {"Interface","itemstage","Item Inspector","Alt в инвентаре · Вращающаяся 3D модель при наведении и по I"},
      {"Interface","exitstats","Session Recap","Итоги сессии по Esc"},
      {"Interface","adaptiveaim","Adaptive Crosshair","Прицел под оружие"},
      {"Helper","qmemories","Quarry Memories","Автоснимки в screenshots при победе и смене биома"},
      {"Visuals","musicworld","Music Universe","Планета и звёзды в ритме трека"},
      {"Visuals","evooutfit","Cosmetic Evolution","Реакция крыльев и короны на бой"},
      {"Visuals","gravityhit","Gravity Hit","Искры стягиваются в точку удара"},
      {"Visuals","comboprism","Combo Evolution","Больше дуг и ярче цвет с каждым комбо"},
      {"Visuals","shieldglass","Shield Shatter","Осколки при разрушении своего щита"},
      {"Visuals","wetcoat","Wet Player","Капли стекают с плеч после дождя и купания"},
      {"Visuals","frostcoat","Snow Mantle","Снег на плечах и голове зимой"},
      {"Visuals","holodiadem","Holo Crown","Парящая корона из световых граней"},
      {"Visuals","runearms","Living Ink","Бегущая вязь светящихся рун на руках"},
      {"Visuals","orbitpet","Pocket Comet","Спутник на плече реагирует на прыжки и приседания"},
      {"Visuals","totemwings","Totem Ascension","Золотые крылья при активации тотема"},
      {"Visuals","voidslash","Void Slash","Разрез пространства при ударе"},
      {"Visuals","refracthit","Hit Refraction","Волна преломления при ударе"},
      {"Visuals","liquidfire","Liquid Fire","Текучее пламя на краях экрана при горении"},
      {"Visuals","dragonflight","Dragon Wings","Энергетические крылья в третьем лице"},
      {"Visuals","impactcracks","Impact Cracks","Трещины после приземления"},
      {"Visuals","eclipsetotem","Totem Eclipse","Затмение при спасении тотемом"},
      {"Visuals","enderrift","Ender Rift","Разлом при резком перемещении"},
      {"Visuals","biomeair","Biome Atmosphere","Освещение и дымка по биому"},
      {"Visuals","dynsun","Dynamic Sun","Солнечный диск и оптические блики"},
      {"Visuals","lavashader","Lava Shader","Текучая раскалённая корка лавы"},
      {"Interface","disconnectui","Disconnect UI","Панель при отключении от сервера"},
      {"Visuals","volfog","Volumetric Fog","Объёмный туман по глубине сцены"},
      {"Visuals","branchstorm","Lightning Storm","Ветвящиеся молнии в дождь или постоянно"},
      {"Interface","hudmorph","HUD Morph","Плавное изменение размеров и формы острова"},
      {"Visuals","fxforge","Quarry Studio","Свой эффект вокруг игрока · .studio"},
      {"Visuals","groundveil","Ground Fog","Стелющийся туман у поверхности"},
      {"Visuals","woodlights","Firefly Forest","Светлячки у деревьев ночью"},
      {"Visuals","gusts","Wind Physics","Порывы ветра сносят листья, дым и искры"},
      {"Visuals","snowprints","Snow Trails","Следы и снежная пыль при ходьбе"},
      {"Visuals","lensrain","Lens Rain","Капли на экране под открытым небом"},
      {"Visuals","sandgale","Dust Storm","Песчаная буря над песком"},
      {"Visuals","reef","Ocean Life","Стаи рыб под поверхностью воды"},
      {"Visuals","planetary","Planetary Sky","Планета с кольцами и спутником на небе"},
      {"Visuals","meteorfall","Meteor Impact","Падение метеора с ударной волной"},
      {"Visuals","orelight","Crystal Caves","Блики на открытых гранях руды"},
      {"Visuals","windtrail","Wind Trails","Воздушные следы за крыльями в полёте"},
      {"Interface","hud_flight","Elytra HUD","Высота, скорость и прочность элитр"},
      {"Visuals","qvwindflutes","Wind Flutes","Winter · Снежные гребни поперёк ветра"},
      {"Visuals","qvsoftbanks","Soft Banks","Winter · Пологие подушки свежего снега"},
      {"Visuals","qvfirn","Firn","Winter · Спёкшиеся зёрна снежного наста"},
      {"Visuals","qvdiamonddust","Diamond Dust","Winter · Мелкие искры при смене угла взгляда"},
      {"Visuals","qvrimeferns","Rime Ferns","Winter · Веточки изморози на насте"},
      {"Visuals","qvbluecavities","Blue Cavities","Winter · Холодная глубина в лунках"},
      {"Visuals","qvspindrift","Spindrift","Winter · Вуали позёмки по поверхности"},
      {"Visuals","qvalpenglow","Alpenglow","Winter · Розовый снег на рассвете и закате"},
      {"Visuals","qvicelenses","Ice Lenses","Winter · Глянцевые островки подмёрзшего снега"},
      {"Visuals","qvsuncups","Sun Cups","Winter · Талые ячейки с теневым склоном"},
      {"Visuals","qvfrostseams","Frost Seams","Winter · Разломы под тонким настом"},
      {"Visuals","qvsnowrosettes","Snow Rosettes","Winter · Розетки из кристаллов на поверхности"},
      {"Visuals","qvsundogs","Sun Dogs","Sky · Два радужных ложных солнца"},
      {"Visuals","qvmoonhalo","Moon Halo","Sky · Лунное кольцо в морозном воздухе"},
      {"Visuals","qvlightpillar","Light Pillar","Sky · Столб света на закате"},
      {"Visuals","qvvenusbelt","Venus Belt","Sky · Розовая дуга напротив заката"},
      {"Visuals","qvnoctilucent","Noctilucent","Sky · Серебристые облака ночью"},
      {"Visuals","qvpearlclouds","Pearl Clouds","Sky · Перламутровые ленты высоких облаков"},
      {"Visuals","qvmaretails","Mare Tails","Sky · Вытянутые перистые облака"},
      {"Visuals","qvzodiaclight","Zodiac Light","Sky · Световой клин после захода солнца"},
      {"Visuals","qvtwincomet","Twin Comet","Sky · Комета с ионным и пылевым хвостом"},
      {"Visuals","qvrainbowarch","Rainbow Arch","Sky · Двойная радуга напротив солнца"},
      {"Visuals","qvkoipond","Koi Pond","Water · Пёстрые карпы под водой"},
      {"Visuals","qvlilypads","Lily Pads","Water · Листья кувшинок с радиальными жилками"},
      {"Visuals","qvpinklotus","Pink Lotus","Water · Цветущие лотосы на воде"},
      {"Visuals","qvmaplecurrent","Maple Current","Water · Плывущие кленовые листья"},
      {"Visuals","qvbubblerafts","Bubble Rafts","Water · Группы лопающихся пузырьков"},
      {"Visuals","qvmoonjellies","Moon Jellies","Water · Полупрозрачные медузы"},
      {"Visuals","qvribbonkelp","Ribbon Kelp","Water · Ритмично колышущиеся водоросли"},
      {"Visuals","qvtidalfoam","Tidal Foam","Water · Пенные островки на волнах"},
      {"Visuals","qvinkestuary","Ink Estuary","Water · Смешение мятных и лазурных течений"},
      {"Visuals","qvbasaltrafts","Basalt Rafts","Lava · Разломанные плиты базальта"},
      {"Visuals","qvgoldveins","Gold Veins","Lava · Ветвящиеся прожилки расплава"},
      {"Visuals","qvmagmablisters","Magma Blisters","Lava · Вздутия лавы с кольцами разрыва"},
      {"Visuals","qvcaldera","Caldera","Lava · Воронки конвекции в расплаве"},
      {"Visuals","qvcarbonflakes","Carbon Flakes","Lava · Обугленные хлопья на течении"},
      {"Visuals","qvobsidianbloom","Obsidian Bloom","Lava · Остывающие кристаллы вулканического стекла"},
      {"Visuals","qvsulfurclouds","Sulfur Clouds","Lava · Сернистые завихрения над лавой"},
      {"Interface","opalshield","Shield Indicator","Шкала восстановления щита возле прицела"},
      {"Interface","opaltotem","Totem Warning","Предупреждение при низком здоровье без тотема в руках"},
      {"Interface","opalarmor","Armor Warning","Трещины и остаток прочности брони ниже 15%"},
      {"Interface","opalfood","Food Preview","Сколько голода и насыщения вернёт еда в руке"},
      {"Interface","opalbrew","Potion Timeline","Цветные шкалы эффектов в порядке истечения"},
      {"Interface","opalattack","Attack Rhythm","Сходящиеся метки готовности удара"},
      {"Visuals","qvemberhour","Ember Hour","Алый горизонт и рассеяние света на рассвете и закате"},
      {"Visuals","qvspire","Andromeda","Спиральная галактика с пылевыми рукавами ночью"},
      {"Visuals","qvsquall","Storm Front","Грозовой фронт с внутренним свечением облаков в дождь"},
      {"Visuals","qvbounce","Light Bounce","Цветные отражения света от соседних поверхностей"},
      {"Visuals","qvpenumbra","Sun Contact","Короткие тени от рельефа по направлению солнца"},
      {"Visuals","qvstreak","Anamorphic","Широкие спектральные блики от ярких точек"},
      {"Visuals","qvgeode","Geode Veins","Светящиеся минеральные жилы на серых поверхностях в темноте"},
      {"Visuals","qvkiln","Furnace Air","Марево и огненный ореол над раскалёнными участками"},
      {"Visuals","yearcycle","Cinematic Seasons","Времена года, снег, лепестки и ветер"},
      {"Visuals","landingfx","Landing Pulse","Световые волны при приземлении"},
      {"Visuals","glintfx","Enchantment FX","Блики на зачарованном предмете от первого лица"},
      {"Visuals","impactlens","Impact Distortion","Волна преломления при попадании"},
      {"Visuals","nebula","Celestial Sky","Туманности, планета и звёзды"},
      {"Visuals","torchlight","Dynamic Lighting","Свет от факела и фонаря в руке"},
      {"Interface","invglass","Liquid Inventory","Стеклянные слоты с плавным следом курсора"},
      {"Interface","adaptivehud","Adaptive HUD","Скрывает навигацию в бою и боевые данные вне боя"},
      {"Interface","smartnotice","Smart Notifications","Объединяет повторы уведомлений"},
      {"Helper","quickwheel","Quick Commands","Зажми G · настройка через .quick 1 /spawn"},
      {"Helper","party","Party","Группа друзей · .party add Ник и .party mark"},
      {"Helper","replay","Combat Replay Pro","До 30 секунд · .replay 10 · пробел и стрелки"},
      {"Helper","pvppace","PvP Hit Pace","Интервал между попаданиями в серии"},
      {"Helper","pvpwindow","PvP Combo Timer","Время до сброса локальной серии"},
      {"Helper","pvpbest","PvP Best Combo","Лучшая серия за текущую жизнь"},
      {"Helper","pvpburst","PvP Damage In","Потеря здоровья и поглощения за 3 с"},
      {"Helper","pvpsupply","PvP Supplies","Яблоки, жемчуг и тотемы в инвентаре"},
      {"Helper","pvpshield","PvP Shield","Сообщение о перезарядке своего щита"},
      {"Helper","pvpguard","PvP Guard","Предупреждает, когда цель закрывается щитом"},
      {"Helper","pvpfriend","PvP Friend","Предупреждает, когда прицел на друге"},
      {"Visuals","swordimpact","Sword Impact","Световой разрез при ударе"},
      {"Visuals","perfecthit","Perfect Hit","Вспышка при полном заряде или крите"},
      {"Visuals","volclouds","Volumetric Clouds","Слои облаков с объёмным освещением"},
      {"Visuals","godrays","God Rays","Лучи сквозь просветы листвы"},
      {"Visuals","reflections","Water Reflections","Приближённые отражения берегов и неба"},
      {"Visuals","dynamicwind","Dynamic Wind","Общий ветер в траве и кронах"},
      {"Visuals","crystalsnow","Crystal Snow","Мерцающие шестилучевые снежинки"},
      {"Visuals","cinelight","Cinematic Lighting","Тонировка и мягкое затемнение краёв"},
      {"Visuals","flightpet","Companion Dragon","Дракон с плеча отправляется в полёт"},
      {"Visuals","reactwings","Reactive Wings","Крылья реагируют на прыжок и посадку"},
      {"Visuals","musicaura","Music Aura","Ритм HUD · .beat on для Stereo Mix"},
      {"Visuals","footprints","Footprints","Отпечатки на земле, снегу и песке"},
      {"Visuals","cinema","Quarry Cinema","Плавный маршрут · Камера · .cine point / mark / play / save / load"},
      {"Visuals","emotestudio","Emote Studio","Своя хореография вместо Диско в колесе V"},
      {"Interface","targetmodel","Target HUD 3D","Модель цели в Target HUD"},
      {"Interface","islandstats","Island Stats","Статистика в Dynamic Island во время боя"},
      {"Interface","hotbarplus","Custom Hotbar","Стиль слотов и колесо предметов на B"},
      {"Interface","glassdock","Glass Dock","Панель быстрых действий в меню"},
      {"Interface","menupreview","Menu Preview","Живые миниатюры эффектов при наведении"},
      {"Interface","cursorfx","Liquid Cursor","Плавный цветной след в меню"},
      {"Visuals","worldlyrics","World Lyrics","Текст в мире · поиск по треку в LRCLIB или локальные LRC"},
      {"New","emotes","Emote Wheel","Удерживай V и отпусти над эмоцией"},
      {"New","dancecam","Dance Camera","Вид спереди на время эмоции"},
      {"New","dancequeue","Dance Queue","ПКМ по следующей эмоции перед выбором первой"},
      {"New","danceloop","Dance Loop","Повторять до остановки"},
      {"New","dancemirror","Mirror Dance","Зеркальная хореография"},
      {"New","victorymove","Victory Dance","Диско после победы вне атаки"},
      {"New","dancetimer","Emote Timer","Название, очередь и время эмоции"},
      {"New","beatrings","Beat Rings","Импульсные круги под ногами"},
      {"New","dancefloor","Disco Floor","Светящиеся плитки в такт танцу"},
      {"New","laserfan","Laser Fan","Веер цветных лучей"},
      {"New","musicorbit","Music Orbit","Орбита музыкальных нот"},
      {"New","starcrown","Star Crown","Венец звёзд во время танца"},
      {"New","danceconfetti","Confetti","Разноцветные конфетти во время танца"},
      {"New","spiraldance","Helix Dance","Двойная спираль вокруг модели"},
      {"New","heartburst","Heart Burst","Сияющее сердце над игроком"},
      {"New","blackholesky","Black Hole Sky","Чёрная дыра с вращающимся диском"},
      {"New","shootingstars","Shooting Stars","Ночной метеорный поток"},
      {"New","oceandepth","Ocean Depth","Подводные лучи и глубина"},
      {"New","mistbanks","Valley Fog","Слои движущегося тумана у земли"},
      {"New","snowphysics","Snow Physics","Метель с оседанием на земле"},
      {"New","sunflare","Sun Flare","Блики в направлении солнца"},
      {"New","crystalhit","Crystal Damage","Осколки кристаллов при ударе"},
      {"New","softshadows","Dynamic Shadows","Контактные тени игроков и предметов"},
      {"New","beyond","Beyond • Starfall","Звёздное шоу после убийства или из профиля"},
      {"Helper","fightsummary","Fight Summary","Итоги через 8 секунд после боя"},
      {"Helper","armorest","Armor Predictor","Оценка оставшихся ударов по износу"},
      {"Helper","selftotems","Totem Counter","Срабатывания ваших тотемов за сессию"},
      {"Helper","potionalert","Potion Reminder","Напоминание за 10 секунд"},
      {"Helper","deathmarker","Death Marker","Последняя смерть в вашем измерении"},
      {"Helper","pearltimer","Pearl Timer","Восстановление жемчуга Края"},
      {"Helper","invstats","Inventory Statistics","Места и предметы в инвентаре"},
      {"Helper","servergraph","Server Monitor","Задержка сервера и её разброс"},
      {"Helper","friendalerts","Friends Notifications","Вход и выход друзей из списка игроков"},
      {"Interface","dynamicmenu","Dynamic Menu","Созвездия за меню и параллакс"},
      {"Interface","island","Dynamic Island","Уведомления и смена трека в верхней панели"},
      {"Interface","uifont","UI Font","Шрифт интерфейса и HUD"},
      {"Interface","uisounds","Menu Sounds","Звуки нажатий и открытия меню"},
      {"Helper","invsearch","Inventory Search","Ctrl+F в контейнере, Enter закрепляет подсветку"},
      {"Helper","shulkerpeek","Shulker Preview","Содержимое шалкера при наведении или по Shift"},
      {"Helper","toolsaver","Tool Saver","Предупреждает о низкой прочности инструмента"},
      {"Helper","invfull","Inventory Full","Уведомляет о заполнении рюкзака"},
      {"Helper","slotlock","Slot Lock","L над слотом защищает от выброса клавишей Q"},
      {"Helper","itemcounter","Item Counter","Считает предмет в основной руке по всему инвентарю"},
      {"Helper","calculator","Chat Calculator",".calc (32+16)*2 вычисляет выражение локально"},
      {"Helper","chatcopy","Chat Copy","Клик по строке в журнале копирует её"},
      {"Helper","chatsearch","Chat Search","Ctrl+F в чате открывает поиск по истории"},
      {"Helper","streamer","Streamer Mode","Скрывает адрес, координаты и ник в интерфейсе Quarry"},
      {"Helper","portalcalc","Portal Calculator",".portal переводит X и Z между мирами"},
      {"Helper","compassplus","Compass Plus","Направление и метки над центром экрана"},
      {"Helper","afktimer","AFK Timer","Время без движения и ввода"},
      {"Helper","quickbind","Quick Bind","СКМ по карточке и клавиша. Delete снимает привязку"},
      {"Helper","smartprofiles","Server Profiles Pro","Профиль сервера выбирается в Configs"},
      {"Helper","soundmix","Sound Mixer","Громкость дождя, порталов, взрывов и мобов"},
      {"Helper","gallery","Screenshot Manager","Снимки из папки screenshots в разделе Gallery"},
      {"Helper","spotlight","Quarry Spotlight","Ctrl+K для поиска модулей в игре"},
      {"Visuals","saturation","World Saturation","Насыщенность мира от монохрома до ярких красок"},
      {"New","prismforge","Prism Forge","Живые материалы рук и предметов: полярный шёлк, лава, призрачное пламя, затмение и сакура"},
      {"New","glasswater","Crystal Water","Бирюзовые переливы и отражение процедурного неба на открытой воде"},
      {"New","sunpaths","Sun Glitter","Солнечная дорожка из бегущих бликов на воде"},
      {"New","waterlace","Water Caustics","Световая сетка на поверхности воды"},
      {"New","moonplankton","Night Plankton","Биолюминесцентные искры на ночной воде"},
      {"New","silksky","Silk Clouds","Многослойные облака с ветром"},
      {"New","polarveil","Polar Veil","Волны северного сияния над горизонтом"},
      {"New","dustlane","Milky Way","Звёздная пыль и светящаяся полоса Млечного Пути"},
      {"New","horizonfire","Peach Horizon","Тёплый градиент и свечение у горизонта"},
      {"New","meadowwind","Meadow Wind","Качающиеся на ветру травинки на дерне"},
      {"New","morningdew","Diamond Dew","Искры росы на траве"},
      {"New","wildflowers","Wildflowers","Цветущие поля с лепестками на ветру"},
      {"New","canopywind","Canopy Breeze","Колышущиеся побеги над кронами"},
      {"New","leaflight","Leaf Light","Пятна света на верхних листьях"},
      {"New","leafdrift","Leaf Drift","Падающие с кромки крон золотые листья"},
      {"New","cloudshade","Cloud Shadows","Скользящие тени облаков на открытой земле"},
      {"New","rain","Rain","Шейдерный дождь, мокрые поверхности, лужи и круги от капель"},
      {"Visuals","scene_loading","Loading Scene","Свой экран загрузки мира"},
      {"Visuals","scene_death","Death Scene","Пепел и затемнение на экране смерти"},
      {"Visuals","scene_wake","World Fade-In","Плавное открытие мира при входе"},
      {"Visuals","scene_biome","Biome Titles","Крупное название нового биома"},
      {"Visuals","scene_frost","Screen Frost","Иней по краям в снежных биомах"},
      {"Visuals","scene_nether","Nether Embers","Искры и жар по краям в Незере"},
      {"Visuals","scene_sleep","Starry Sleep","Звёздное небо во сне"},
      {"Visuals","scene_water","Water Drops","Капли после выхода из воды"},
      {"Visuals","scene_respawn","Respawn Wave","Звёздная волна после возрождения"},
      {"Visuals","surprise_salute","Level Salute","Сюрприз за новый уровень"},
      {"Visuals","surprise_constellation","Quiet Sky","Сюрприз, если постоять спокойно"},
      {"Visuals","surprise_garland","Holiday Garland","Праздничный сюрприз"},
      {"New","auroraarmor","Aurora Armor","Переливы, сканирование и отражение окружения"},
      {"New","crystalwings","Crystal Wings","Крылья из вращающихся кристаллов"},
      {"New","celestialdragon","Celestial Dragon","Звёздный дракон облетает игрока в F5"},
      {"New","blacksun","Black Sun","Затмение с огненной короной"},
      {"New","voidsteps","Void Steps","Тёмные порталы под ногами"},
      {"New","animeslash","Anime Slash","Двойной разрез при взмахе оружия"},
      {"New","oceansky","Ocean Sky","Подводные лучи и каустика в небе"},
      {"New","neonrain","Neon Rain","Неоновые капли с отражениями"},
      {"New","superjump","Supernova Jump","Вспышка и волна под ногами при прыжке"},
      {"New","lotusland","Lotus Landing","Распускающийся лотос при приземлении"},
      {"New","icebloom","Ice Bloom","Ледяные пики вокруг цели при ударе"},
      {"New","runebelt","Rune Belt","Вращающийся пояс рун в F5"},
      {"New","cometwake","Comet Wake","Шлейф из трёх комет при спринте в F5"},
      {"New","skylanterns","Sky Lanterns","Парящие огненные фонарики"},
      {"New","fireflygrove","Firefly Grove","Рой светлячков в траве"},
      {"New","starmap","Star Map","Движущиеся созвездия над миром"},
      {"New","astralkoi","Astral Koi","Две светящиеся рыбы вокруг игрока в F5"},
      {"New","jellyfish","Dream Jellyfish","Медузы с полупрозрачными щупальцами"},
      {"New","stormcage","Storm Cage","Электрическая клетка при попадании"},
      {"New","moonarch","Moon Gate","Лунные врата при телепортации"},
      {"New","wormhole","Wormhole","Порталы в точках телепортации"},
      {"New","crystalrain","Crystal Rain","Дождь из кристаллов"},
      {"New","spaceaura","Space Aura","Орбиты планет вокруг игрока"},
      {"New","watersplash","Water Splash","Брызги при погружении"},
      {"New","swordorbit","Sword Orbit","Вращающиеся клинки"},
      {"New","rift","Dimension Rift","Разлом при попадании"},
      {"New","firejump","Firework Jump","Фейерверк при прыжке"},
      {"New","visualizer","Music Visualizer","Анимация при воспроизведении музыки"},
      {"New","statistics","Session Statistics","Дистанция, попадания и убийства"},
      {"New","doll","Armor Doll","Модель в текущей броне"},
      {"New","mousehud","Mouse HUD","Движение камеры и кнопки мыши"},
      {"New","comboanim","Combo Animation","Счётчик серии с импульсом"},

      {"New","pickup","Item Pickup","Новые предметы в инвентаре"},
      {"New","damagehistory","Damage History","Последние потери здоровья"},
      {"New","bossplus","BossBar Plus","Здоровье босса в процентах"},
      {"New","blackhole","Black Hole","Вращающаяся чёрная дыра над игроком в F5"},
      {"New","fireaura","Fire Aura","Языки пламени вокруг персонажа"},
      {"New","ghostdash","Ghost Dash","Призрачные силуэты при спринте в F5"},
      {"New","snowstorm","Snowstorm","Метель с порывами ветра"},
      {"Interface","menustyle","Menu Style","Форма карточек, сетка, прозрачность и анимация"},
      {"New", "freelook", "Freelook", "Зажмите Alt: камера уходит в F5 и вы осматриваетесь, а персонаж идёт прямо"},
      {"New", "cinematic", "Cinematic Camera", "Плавная камера для красивых кадров (короткое нажатие V)"},
      {"New", "camdist", "Third Person Distance", "Своя дистанция камеры в третьем лице"},
      {"New", "watertint", "Water Tint", "Свой цвет воды в мире (после смены нажмите F3+A)"},
      {"Interface", "hud_inventory", "Inventory HUD", "Инвентарь прямо на экране"},
      {"Interface", "hud_graph", "Performance Graph", "График FPS или пинга"},
      {"Interface", "hud_minimap", "Minimap Lite", "Простая мини-карта вокруг игрока"},
      {"Interface", "chatfx", "Chat+", "Время у сообщений, подсветка вашего ника и друзей"},
      {"New", "grasstint", "Grass Tint", "Свой цвет травы (после смены нажмите F3+A)"},
      {"New", "foliagetint", "Foliage Tint", "Свой цвет листвы (после смены нажмите F3+A)"},
      {"New", "chunkborders", "Chunk Borders", "Светящиеся границы чанков вокруг вас"},
      {"New", "galaxyhand", "Galaxy Hand", "Движущиеся звёзды и туманности внутри силуэта руки и предметов"},
      {"New", "crystalweapons", "Crystal Weapons", "Переливающиеся кристаллические грани на оружии и инструментах"},
      {"New", "liquidglass", "Liquid Glass", "Стеклянное преломление фона в силуэте рук и предметов"},
      {"New", "dynamicsky", "Dynamic Sky", "Плавная смена неба от рассвета до звёздной ночи"},
      {"New", "weaponglow", "Weapon Glow", "Светящийся контур оружия и инструментов от первого лица"},
      {"New", "hitsparks", "Hit Sparks", "Искры при ударе, цвет зависит от материала оружия"},
      {"New", "camshake", "Camera Shake", "Тряска камеры, когда вы получаете урон"},
      {"New", "cambreath", "Camera Breathing", "Лёгкое дыхание камеры, когда вы стоите на месте"},
      {"New", "sprintfov", "Sprint FOV", "Плавное расширение обзора во время спринта"},
      {"New", "companion", "Spirit Companion", "Светящийся дух летает вокруг вас"},
      {"New", "pollen", "Pollen", "Лёгкая пыльца в воздухе днём"},
      {"New", "stepfx", "Step Particles", "Частицы при ходьбе: сердечки, ноты, огонь, снег, звёзды"},
      {"New", "orbs", "Orbit Orbs", "Сферы со шлейфами летают вокруг вас (видно в F5)"},
      {"New", "saturn", "Saturn Rings", "Наклонные кольца, как у Сатурна (видно в F5)"},
      {"New", "tornado", "Tornado Aura", "Вихрь из света вокруг персонажа (видно в F5)"},
      {"New", "sakura", "Sakura", "Падающие лепестки сакуры"},
      {"New", "bubbles", "Bubbles", "Мыльные пузыри, плывущие вверх"},
      {"New", "constellation", "Constellation", "Созвездие из точек и линий вокруг вас"},
      {"New", "targetbeam", "Target Beam", "Столб света над целью"},
      {"New", "butterflies", "Butterflies", "Объёмные бабочки с подвижными крыльями вокруг игрока"},
      {"New", "swordslash", "Sword Slash", "Светящийся полумесяц при взмахе меча"},
      {"New", "jumpgalaxy", "Jump Galaxy", "Спиральный звёздный портал в точке прыжка"},
      {"New", "soultrail", "Soul Trail", "Полупрозрачные копии позы игрока при движении в F5"},
      {"New", "magicrunes", "Magic Runes", "Вращающиеся вокруг игрока световые руны"},
      {"New", "hitslash", "Hit Slash", "Росчерк клинка на цели при ударе"},
      {"New", "shockwave", "Landing Wave", "Ударная волна при приземлении"},
      {"New", "speedlines", "Speed Lines", "Линии скорости на экране во время бега"},
      {"New", "vignette", "Vignette", "Мягкое свечение по краям экрана"},
      {"New", "cinebars", "Cinematic Bars", "Чёрные полосы, как в кино"},
      {"New", "hitmarker", "Hit Marker", "Крестик у прицела при попадании"},
      {"Interface","liquidui","Liquid UI","Преломление фона, блики и тонировка панелей HUD и меню"},
      {"New", "skyfx", "Sky Shaders", "Своё небо с картинкой: пасмурно, закат, облака или северное сияние. Меняется только когда вы выберете другой стиль"},
      {"New", "rainbow", "Rainbow", "Большая радуга на небе в ясную погоду днём"},
      {"New", "thunder", "Thunder Sky", "Далёкие молнии с вспышкой на экране"},
      {"New", "lootbeams", "Loot Beams", "Световые столбы над выпавшими предметами, цвет по редкости"},
      {"New", "shield", "Energy Shield", "Энергетический купол вокруг вас (вид от третьего лица)"},
      {"New", "glitter", "Glitter Dust", "Мерцающая пыль в воздухе вокруг вас"},
      {"New", "dmgflash", "Damage Flash", "Цветная вспышка по краям экрана, когда вы получаете урон"},
      {"New", "radar", "Radar", "Круглый радар: игроки, враги и звери вокруг вас"},
      {"New", "meteors", "Meteor Shower", "Метеоры с огненными хвостами по всему небу"},
      {"New", "wings", "Wings", "Светящиеся машущие крылья за спиной (видно в F5)"},
      {"New", "magiccircle", "Magic Circle", "Вращающаяся магическая печать под ногами (видно в F5)"},
      {"New", "dragon", "Dragon Aura", "Два световых дракона кружат вокруг вас по спирали (видно в F5)"},
      {"New", "fireflies", "Fireflies", "Светлячки, мерцающие вокруг вас"},
      {"New", "footsteps", "Footsteps", "Светящиеся следы, которые плавно гаснут"},
      {"New", "phantom", "Phantom Dash", "Световые силуэты позади при беге и прыжках (видно в F5)"},
      {"New", "bladetrail", "Blade Trail", "Энергетический шлейф за оружием при ударе"},
      {"New", "projtrails", "Projectile Trails", "Цветные следы за стрелами, жемчугом и другими снарядами"},
      {"New", "customfog", "Custom Fog", "Свой цвет и плотность тумана"},
      {"New", "swinganim", "Swing Animations", "Новые анимации удара в виде от первого лица"},
      {"New", "itemphysics", "Item Physics", "Выброшенные предметы лежат на земле, а не крутятся в воздухе"},
      {
            "Interface",
            "hud_watermark",
            "Watermark",
            "\u041d\u0430\u0437\u0432\u0430\u043d\u0438\u0435 \u043a\u043b\u0438\u0435\u043d\u0442\u0430 \u0438 \u0432\u0430\u0448 \u043d\u0438\u043a \u0432 \u0443\u0433\u043b\u0443 \u044d\u043a\u0440\u0430\u043d\u0430"
      },
      {
            "Interface",
            "hud_arraylist",
            "ArrayList",
            "\u0421\u043f\u0438\u0441\u043e\u043a \u0432\u043a\u043b\u044e\u0447\u0451\u043d\u043d\u044b\u0445 \u0444\u0443\u043d\u043a\u0446\u0438\u0439 \u0441\u043f\u0440\u0430\u0432\u0430, \u0441 \u0430\u043d\u0438\u043c\u0430\u0446\u0438\u0435\u0439"
      },
      {
            "Interface",
            "hud_notify",
            "Notifications",
            "\u0412\u0441\u043f\u043b\u044b\u0432\u0430\u044e\u0449\u0438\u0435 \u0443\u0432\u0435\u0434\u043e\u043c\u043b\u0435\u043d\u0438\u044f \u043f\u0440\u0438 \u0432\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0438 \u0438 \u0432\u044b\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0438 \u0444\u0443\u043d\u043a\u0446\u0438\u0439"
      },
      {
            "Interface",
            "quarryusers",
            "Quarry Users",
            "Метка в TAB и над ником. Синхронизация образов и эмоций работает отдельно через публичный ntfy.sh."
      },
      {
            "Interface",
            "hudscale",
            "HUD Scale",
            "\u0420\u0430\u0437\u043c\u0435\u0440 \u043f\u043b\u0430\u0448\u0435\u043a \u0445\u0443\u0434\u0430. \u0412 \u043e\u0442\u043a\u0440\u044b\u0442\u043e\u043c \u0447\u0430\u0442\u0435 \u043a\u043e\u043b\u0435\u0441\u043e \u043c\u044b\u0448\u0438 \u043d\u0430\u0434 \u044d\u043b\u0435\u043c\u0435\u043d\u0442\u043e\u043c \u043c\u0435\u043d\u044f\u0435\u0442 \u0440\u0430\u0437\u043c\u0435\u0440 \u0442\u043e\u043b\u044c\u043a\u043e \u0435\u0433\u043e"
      },
      {
            "Interface",
            "combattimer",
            "Combat Timer",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0441\u0435\u043a\u0443\u043d\u0434 \u0432\u044b \u0435\u0449\u0451 \u00ab\u0432 \u0431\u043e\u044e\u00bb \u043f\u043e\u0441\u043b\u0435 \u0443\u0434\u0430\u0440\u0430 \u0438\u043b\u0438 \u0443\u0440\u043e\u043d\u0430"
      },
      {
            "Interface",
            "accuracy",
            "Accuracy",
            "\u0422\u043e\u0447\u043d\u043e\u0441\u0442\u044c \u0443\u0434\u0430\u0440\u043e\u0432: \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0432\u0437\u043c\u0430\u0445\u043e\u0432 \u043f\u043e\u043f\u0430\u043b\u043e \u0432 \u0446\u0435\u043b\u044c"
      },
      {
            "Interface",
            "streak",
            "Kill Streak",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0446\u0435\u043b\u0435\u0439 \u043f\u043e\u0434\u0440\u044f\u0434 \u0432\u044b \u0434\u043e\u0431\u0438\u043b\u0438, \u043f\u043e\u043a\u0430 \u043d\u0435 \u0443\u043c\u0435\u0440\u043b\u0438"
      },
      {
            "Interface",
            "dmgtracker",
            "Damage Tracker",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0443\u0440\u043e\u043d\u0430 \u0432\u044b \u043d\u0430\u043d\u0435\u0441\u043b\u0438 \u0446\u0435\u043b\u0438 \u0438 \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0432 \u0441\u0435\u043a\u0443\u043d\u0434\u0443 (DPS)"
      },
      {
            "Interface",
            "mainmenu",
            "Main Menu",
            "Туманный луг, полупрозрачные кнопки и часы"
      },
      {
            "Interface",
            "hud_media",
            "Music HUD",
            "\u0427\u0442\u043e \u0441\u0435\u0439\u0447\u0430\u0441 \u0438\u0433\u0440\u0430\u0435\u0442 \u043d\u0430 \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435: Spotify, Chrome, \u043f\u043b\u0435\u0435\u0440 (\u0442\u043e\u043b\u044c\u043a\u043e Windows)"
      },
      {
            "Interface",
            "hud_session",
            "Session Info",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0432\u044b \u0438\u0433\u0440\u0430\u0435\u0442\u0435 \u0438 \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0446\u0435\u043b\u0435\u0439 \u0434\u043e\u0431\u0438\u043b\u0438"
      },
      {
            "Interface",
            "hud_direction",
            "Direction",
            "\u0421\u0442\u043e\u0440\u043e\u043d\u0430 \u0441\u0432\u0435\u0442\u0430 \u0438 \u0443\u0433\u043e\u043b, \u043a\u0443\u0434\u0430 \u0432\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0442\u0435"
      },
      {
            "Interface",
            "hud_worldinfo",
            "World Info",
            "\u0411\u0438\u043e\u043c \u0438 \u0443\u0440\u043e\u0432\u0435\u043d\u044c \u0441\u0432\u0435\u0442\u0430 \u0442\u0430\u043c, \u0433\u0434\u0435 \u0432\u044b \u0441\u0442\u043e\u0438\u0442\u0435"
      },
      {
            "Interface",
            "hud_server",
            "Server Info",
            "\u0410\u0434\u0440\u0435\u0441 \u0441\u0435\u0440\u0432\u0435\u0440\u0430 \u0438 \u0441\u043a\u043e\u043b\u044c\u043a\u043e \u0438\u0433\u0440\u043e\u043a\u043e\u0432 \u043e\u043d\u043b\u0430\u0439\u043d"
      },
      {
            "Interface",
            "hud_fps",
            "FPS",
            "\u0421\u0447\u0451\u0442\u0447\u0438\u043a \u043a\u0430\u0434\u0440\u043e\u0432 \u0441\u0432\u0435\u0440\u0445\u0443 \u044d\u043a\u0440\u0430\u043d\u0430"
      },
      {"Interface", "hud_ping", "Ping", "\u0417\u0430\u0434\u0435\u0440\u0436\u043a\u0430 \u0434\u043e \u0441\u0435\u0440\u0432\u0435\u0440\u0430"},
      {
            "Interface",
            "hud_coords",
            "Coordinates",
            "\u0412\u0430\u0448\u0438 \u043a\u043e\u043e\u0440\u0434\u0438\u043d\u0430\u0442\u044b \u0438 \u0441\u0442\u043e\u0440\u043e\u043d\u0430 \u0441\u0432\u0435\u0442\u0430"
      },
      {"Interface", "hud_speed", "Speed", "\u0421\u043a\u043e\u0440\u043e\u0441\u0442\u044c \u0434\u0432\u0438\u0436\u0435\u043d\u0438\u044f"},
      {
            "Interface",
            "hud_clock",
            "Clock",
            "\u0420\u0435\u0430\u043b\u044c\u043d\u043e\u0435 \u0432\u0440\u0435\u043c\u044f \u043d\u0430 \u0432\u0430\u0448\u0435\u043c \u043a\u043e\u043c\u043f\u044c\u044e\u0442\u0435\u0440\u0435"
      },
      {
            "Interface",
            "hud_world",
            "World Time",
            "\u0412\u0440\u0435\u043c\u044f \u0441\u0443\u0442\u043e\u043a \u0432\u043d\u0443\u0442\u0440\u0438 \u0438\u0433\u0440\u044b"
      },
      {
            "Interface",
            "hud_cps",
            "CPS",
            "\u041a\u043b\u0438\u043a\u0438 \u043b\u0435\u0432\u043e\u0439 \u043a\u043d\u043e\u043f\u043a\u043e\u0439 \u0432 \u0441\u0435\u043a\u0443\u043d\u0434\u0443"
      },
      {
            "Interface",
            "hud_memory",
            "Memory",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u041e\u0417\u0423 \u0438\u0441\u043f\u043e\u043b\u044c\u0437\u0443\u0435\u0442 \u0438\u0433\u0440\u0430"
      },
      {
            "Interface",
            "hud_armor",
            "Armor",
            "\u041f\u0440\u043e\u0447\u043d\u043e\u0441\u0442\u044c \u043d\u0430\u0434\u0435\u0442\u043e\u0439 \u0431\u0440\u043e\u043d\u0438"
      },
      {
            "Interface",
            "hud_effects",
            "Effects",
            "\u0410\u043a\u0442\u0438\u0432\u043d\u044b\u0435 \u044d\u0444\u0444\u0435\u043a\u0442\u044b \u0437\u0435\u043b\u0438\u0439"
      },
      {
            "Interface",
            "hud_items",
            "Items",
            "\u0422\u043e\u0442\u0435\u043c\u044b, \u044f\u0431\u043b\u043e\u043a\u0438, \u0436\u0435\u043c\u0447\u0443\u0433, \u0441\u0442\u0440\u0435\u043b\u044b"
      },
      {"Interface", "hud_keys", "Keys", "\u041d\u0430\u0436\u0430\u0442\u044b\u0435 \u043a\u043b\u0430\u0432\u0438\u0448\u0438 WASD"},
      {
            "Interface",
            "hud_warn",
            "Armor Alert",
            "\u041f\u0440\u0435\u0434\u0443\u043f\u0440\u0435\u0436\u0434\u0435\u043d\u0438\u0435, \u0435\u0441\u043b\u0438 \u0431\u0440\u043e\u043d\u044f \u043d\u0430 \u0438\u0441\u0445\u043e\u0434\u0435"
      },
      {
            "Interface",
            "hud_target",
            "Target HUD",
            "\u0418\u043c\u044f, \u0434\u0438\u0441\u0442\u0430\u043d\u0446\u0438\u044f \u0438 \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435 \u0442\u043e\u0433\u043e, \u043d\u0430 \u043a\u043e\u0433\u043e \u0432\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0442\u0435"
      },
      {
            "Interface",
            "hud_combo",
            "Combo",
            "\u0421\u043a\u043e\u043b\u044c\u043a\u043e \u0443\u0434\u0430\u0440\u043e\u0432 \u043f\u043e\u0434\u0440\u044f\u0434 \u0432\u044b \u043d\u0430\u043d\u0435\u0441\u043b\u0438"
      },
      {
            "Interface",
            "hud_reach",
            "Reach",
            "\u0421 \u043a\u0430\u043a\u043e\u0433\u043e \u0440\u0430\u0441\u0441\u0442\u043e\u044f\u043d\u0438\u044f \u0431\u044b\u043b \u043f\u043e\u0441\u043b\u0435\u0434\u043d\u0438\u0439 \u0443\u0434\u0430\u0440"
      },
      {
            "Interface",
            "hud_cooldowns",
            "Cooldowns",
            "\u041f\u0435\u0440\u0435\u0437\u0430\u0440\u044f\u0434\u043a\u0430 \u0436\u0435\u043c\u0447\u0443\u0433\u0430, \u044f\u0431\u043b\u043e\u043a, \u0449\u0438\u0442\u0430"
      },
      {
            "Visuals",
            "christmas",
            "Christmas",
            "\u041d\u043e\u0432\u044b\u0439 \u0433\u043e\u0434: \u0441\u043d\u0435\u0433 \u0432 \u043c\u0438\u0440\u0435 \u0438 \u0432 \u043c\u0435\u043d\u044e, \u0433\u0438\u0440\u043b\u044f\u043d\u0434\u0430, \u0448\u0430\u043f\u043a\u0430 \u0421\u0430\u043d\u0442\u044b \u043d\u0430 \u0438\u0433\u0440\u043e\u043a\u0430\u0445"
      },
      {
            "Visuals",
            "totempops",
            "Totem Pops",
            "\u041f\u0438\u0448\u0435\u0442, \u043a\u043e\u0433\u0434\u0430 \u0443 \u0438\u0433\u0440\u043e\u043a\u0430 \u0440\u044f\u0434\u043e\u043c \u043b\u043e\u043f\u043d\u0443\u043b \u0442\u043e\u0442\u0435\u043c, \u0438 \u0441\u0447\u0438\u0442\u0430\u0435\u0442 \u044d\u0442\u043e"
      },
      {
            "Visuals",
            "crosshairhp",
            "Target Health",
            "\u0417\u0434\u043e\u0440\u043e\u0432\u044c\u0435 \u0446\u0435\u043b\u0438 \u043f\u043e\u0434 \u043f\u0440\u0438\u0446\u0435\u043b\u043e\u043c, \u0442\u0435\u043a\u0441\u0442\u043e\u043c \u0443 \u043f\u0440\u0438\u0446\u0435\u043b\u0430"
      },
      {
            "Visuals",
            "seeinblocks",
            "See In Blocks",
            "\u0423\u0431\u0438\u0440\u0430\u0435\u0442 \u0447\u0451\u0440\u043d\u043e\u0435 \u0437\u0430\u0442\u0435\u043c\u043d\u0435\u043d\u0438\u0435, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u0432\u043d\u0443\u0442\u0440\u0438 \u0431\u043b\u043e\u043a\u0430: \u0432\u0438\u0434\u043d\u043e \u0432\u0441\u0451 \u0432\u043e\u043a\u0440\u0443\u0433"
      },
      {
            "Visuals",
            "attackind",
            "Attack Indicator",
            "\u041a\u043e\u043b\u044c\u0446\u043e \u0438\u043b\u0438 \u043f\u043e\u043b\u043e\u0441\u043a\u0430 \u0443 \u043f\u0440\u0438\u0446\u0435\u043b\u0430 \u043f\u043e\u043a\u0430\u0437\u044b\u0432\u0430\u0435\u0442, \u043a\u043e\u0433\u0434\u0430 \u0443\u0434\u0430\u0440 \u0437\u0430\u0440\u044f\u0436\u0435\u043d"
      },
      {
            "Visuals",
            "killfx",
            "Kill Animation",
            "44 стиля победы, размер чёрной дыры и звук"
      },
      {
            "Visuals",
            "waypoints",
            "Waypoints",
            "\u041c\u0435\u0442\u043a\u0438 \u043c\u0435\u0441\u0442 \u043d\u0430 \u044d\u043a\u0440\u0430\u043d\u0435. \u041a\u043e\u043c\u0430\u043d\u0434\u044b: /wp add|del|list|clear. \u0422\u043e\u0447\u043a\u0430 \u0441\u043c\u0435\u0440\u0442\u0438 \u0441\u0442\u0430\u0432\u0438\u0442\u0441\u044f \u0441\u0430\u043c\u0430"
      },
      {
            "Visuals",
            "nametags",
            "Entity ESP",
            "Рамки, здоровье, имена и экипировка сущностей"
      },
      {
            "Visuals",
            "jumpcircles",
            "Jump Circles",
            "\u0421\u0432\u0435\u0442\u044f\u0449\u0438\u0435\u0441\u044f \u043a\u0440\u0443\u0433\u0438, \u043a\u043e\u0442\u043e\u0440\u044b\u0435 \u0440\u0430\u0441\u0445\u043e\u0434\u044f\u0442\u0441\u044f \u043f\u0440\u0438 \u043f\u0440\u044b\u0436\u043a\u0435"
      },
      {
            "Visuals",
            "chinahat",
            "China Hat",
            "\u0421\u0432\u0435\u0442\u044f\u0449\u0430\u044f\u0441\u044f \u0448\u043b\u044f\u043f\u0430-\u043a\u043e\u043d\u0443\u0441 \u043d\u0430 \u0433\u043e\u043b\u043e\u0432\u0435 (\u0432\u0438\u0434\u043d\u0430 \u0432 \u0440\u0435\u0436\u0438\u043c\u0435 F5)"
      },
      {
            "Visuals",
            "dmgnum",
            "Damage Numbers",
            "\u0412\u0441\u043f\u043b\u044b\u0432\u0430\u044e\u0449\u0438\u0435 \u0446\u0438\u0444\u0440\u044b \u0443\u0440\u043e\u043d\u0430 \u043d\u0430\u0434 \u0446\u0435\u043b\u044c\u044e"
      },
      {
            "Visuals",
            "hitsound",
            "Hit Sound",
            "\u0417\u0432\u0443\u043a, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442\u0435 \u043f\u043e \u0446\u0435\u043b\u0438"
      },
      {
            "Visuals",
            "blockoutline",
            "Block Outline",
            "\u0426\u0432\u0435\u0442\u043d\u0430\u044f \u043f\u043e\u0434\u0441\u0432\u0435\u0442\u043a\u0430 \u0431\u043b\u043e\u043a\u0430, \u043d\u0430 \u043a\u043e\u0442\u043e\u0440\u044b\u0439 \u0432\u044b \u0441\u043c\u043e\u0442\u0440\u0438\u0442\u0435"
      },
      {
            "Visuals",
            "customtime",
            "Custom Time",
            "\u0421\u0432\u043e\u0451 \u0432\u0440\u0435\u043c\u044f \u0441\u0443\u0442\u043e\u043a (\u0432\u0438\u0434\u0438\u0442\u0435 \u0442\u043e\u043b\u044c\u043a\u043e \u0432\u044b)"
      },
      {
            "Visuals",
            "customweather",
            "Custom Weather",
            "\u0421\u0432\u043e\u044f \u043f\u043e\u0433\u043e\u0434\u0430 (\u0432\u0438\u0434\u0438\u0442\u0435 \u0442\u043e\u043b\u044c\u043a\u043e \u0432\u044b)"
      },
      {
            "Visuals",
            "crosshair",
            "Custom Crosshair",
            "\u0421\u0432\u043e\u0439 \u043f\u0440\u0438\u0446\u0435\u043b: \u043a\u0440\u0435\u0441\u0442, \u0442\u043e\u0447\u043a\u0430, \u043a\u043e\u043b\u044c\u0446\u043e, \u043a\u0432\u0430\u0434\u0440\u0430\u0442 \u0438\u043b\u0438 \u0440\u043e\u043c\u0431"
      },
      {
            "Visuals",
            "hands",
            "Custom Hands",
            "В чате наведи на руку или предмет. ЛКМ — двигать, колесо — размер. Shift выбирает вторую руку при наложении."
      },
      {
            "Visuals",
            "hitcolor",
            "Hit Color",
            "\u041f\u043e\u0434\u0441\u0432\u0435\u0447\u0438\u0432\u0430\u0435\u0442 \u0441\u0430\u043c\u043e\u0433\u043e \u043c\u043e\u0431\u0430 \u0438\u043b\u0438 \u0438\u0433\u0440\u043e\u043a\u0430 \u0446\u0432\u0435\u0442\u043e\u043c, \u043a\u043e\u0433\u0434\u0430 \u0432\u044b \u043f\u043e \u043d\u0435\u043c\u0443 \u043f\u043e\u043f\u0430\u0434\u0430\u0435\u0442\u0435"
      },
      {
            "Visuals",
            "trail",
            "Trail",
            "\u041a\u0440\u0430\u0441\u0438\u0432\u044b\u0435 \u0441\u0432\u0435\u0442\u044f\u0449\u0438\u0435\u0441\u044f \u0441\u043b\u0435\u0434\u044b \u0437\u0430 \u043f\u0435\u0440\u0441\u043e\u043d\u0430\u0436\u0435\u043c: \u043b\u0435\u043d\u0442\u044b \u0438 \u0438\u0441\u043a\u0440\u044b (\u0432\u0438\u0434\u043d\u044b \u0442\u043e\u043b\u044c\u043a\u043e \u0432 \u0440\u0435\u0436\u0438\u043c\u0435 F5)"
      },
      {
            "Visuals",
            "zoom",
            "Zoom",
            "\u041f\u0440\u0438\u0431\u043b\u0438\u0436\u0435\u043d\u0438\u0435 \u043f\u043e \u0437\u0430\u0436\u0430\u0442\u043e\u0439 \u043a\u043b\u0430\u0432\u0438\u0448\u0435 C"
      },
      {
            "Visuals",
            "ring",
            "Crosshair Ring",
            "\u0426\u0432\u0435\u0442\u043d\u043e\u0435 \u043a\u043e\u043b\u044c\u0446\u043e \u0432\u043e\u043a\u0440\u0443\u0433 \u043f\u0440\u0438\u0446\u0435\u043b\u0430"
      },
      {
            "Visuals",
            "edge_glow",
            "Edge Glow",
            "\u041f\u043e\u0434\u0441\u0432\u0435\u0442\u043a\u0430 \u0441\u0432\u0435\u0440\u0445\u0443 \u0438 \u0441\u043d\u0438\u0437\u0443 \u044d\u043a\u0440\u0430\u043d\u0430"
      },
      {
            "Visuals",
            "hitbox",
            "Hitboxes",
            "\u041a\u043e\u043d\u0442\u0443\u0440\u044b \u0441\u0443\u0449\u0435\u0441\u0442\u0432, \u043d\u0435 \u0432\u0438\u0434\u043d\u044b \u0441\u043a\u0432\u043e\u0437\u044c \u0441\u0442\u0435\u043d\u044b"
      },
      {
            "Visuals",
            "target_esp",
            "Target ESP",
            "\u042d\u0444\u0444\u0435\u043a\u0442 \u0432\u043e\u043a\u0440\u0443\u0433 \u0446\u0435\u043b\u0438: \u043f\u0440\u0438\u0437\u0440\u0430\u043a\u0438, \u0440\u043e\u043c\u0431\u044b, \u043a\u043e\u043b\u044c\u0446\u043e, \u0448\u0430\u0440\u044b \u0438\u043b\u0438 \u0440\u0430\u043c\u043a\u0430"
      },
      {
            "Visuals",
            "hit_fx",
            "Hit Effects",
            "\u0421\u0432\u043e\u0438 \u043a\u0440\u0430\u0441\u0438\u0432\u044b\u0435 \u0447\u0430\u0441\u0442\u0438\u0446\u044b \u0432 \u043c\u0435\u0441\u0442\u0435 \u043f\u043e\u043f\u0430\u0434\u0430\u043d\u0438\u044f: \u0438\u0441\u043a\u0440\u044b, \u043a\u043e\u043b\u044c\u0446\u043e \u0438\u043b\u0438 \u0443\u0433\u043e\u043b\u044c\u043a\u0438"
      },
      {
            "Helper",
            "autoswap",
            "Auto Swap",
            "\u041a\u043b\u0430\u0432\u0438\u0448\u0430 \u043c\u0435\u043d\u044f\u0435\u0442 \u043f\u0440\u0435\u0434\u043c\u0435\u0442 \u0432 \u043b\u0435\u0432\u043e\u0439 \u0440\u0443\u043a\u0435 \u0441 \u043f\u0440\u0435\u0434\u043c\u0435\u0442\u043e\u043c \u0438\u0437 \u0432\u044b\u0431\u0440\u0430\u043d\u043d\u043e\u0433\u043e \u0441\u043b\u043e\u0442\u0430 (\u043d\u0430\u043f\u0440\u0438\u043c\u0435\u0440, \u0442\u043e\u0442\u0435\u043c \u0438 \u0441\u0444\u0435\u0440\u0430); \u043b\u043e\u043f\u043d\u0443\u0432\u0448\u0438\u0439 \u0442\u043e\u0442\u0435\u043c \u0437\u0430\u043c\u0435\u043d\u044f\u0435\u0442\u0441\u044f \u043d\u043e\u0432\u044b\u043c. \u0421\u0435\u0440\u0432\u0435\u0440\u044b \u043c\u043e\u0433\u0443\u0442 \u0441\u0447\u0438\u0442\u0430\u0442\u044c \u044d\u0442\u043e \u0447\u0438\u0442\u043e\u043c"
      },
      {
            "Helper",
            "alts",
            "Alt Manager",
            "\u0421\u043f\u0438\u0441\u043e\u043a \u043d\u0438\u043a\u043e\u0432 \u0434\u043b\u044f \u0441\u043c\u0435\u043d\u044b \u0430\u043a\u043a\u0430\u0443\u043d\u0442\u0430 \u0431\u0435\u0437 \u043f\u0435\u0440\u0435\u0437\u0430\u043f\u0443\u0441\u043a\u0430 \u0438\u0433\u0440\u044b (\u043a\u043d\u043e\u043f\u043a\u0430 Accounts \u0432 \u0433\u043b\u0430\u0432\u043d\u043e\u043c \u043c\u0435\u043d\u044e). \u0420\u0430\u0431\u043e\u0442\u0430\u0435\u0442 \u043d\u0430 \u0441\u0435\u0440\u0432\u0435\u0440\u0430\u0445 \u0431\u0435\u0437 \u043b\u0438\u0446\u0435\u043d\u0437\u0438\u0438"
      },
      {
            "Helper",
            "wheelbind",
            "Wheel Bind",
            "\u041a\u043e\u043b\u0435\u0441\u043e \u043c\u044b\u0448\u0438 \u043f\u0440\u0438 \u0437\u0430\u0436\u0430\u0442\u043e\u0439 \u043a\u043b\u0430\u0432\u0438\u0448\u0435 (Alt, Ctrl \u0438\u043b\u0438 Shift) \u043c\u0435\u043d\u044f\u0435\u0442 \u0432\u044b\u0431\u0440\u0430\u043d\u043d\u0443\u044e \u0444\u0443\u043d\u043a\u0446\u0438\u044e. \u0412 \u0447\u0430\u0442\u0435 \u043a\u043e\u043b\u0435\u0441\u043e \u043c\u0435\u043d\u044f\u0435\u0442 \u0440\u0430\u0437\u043c\u0435\u0440 \u0440\u0443\u043a"
      },
      {
            "Helper",
            "alerts",
            "Safety Alerts",
            "\u041f\u0440\u0435\u0434\u0443\u043f\u0440\u0435\u0436\u0434\u0430\u0435\u0442: \u0438\u043d\u0441\u0442\u0440\u0443\u043c\u0435\u043d\u0442 \u0432\u043e\u0442-\u0432\u043e\u0442 \u0441\u043b\u043e\u043c\u0430\u0435\u0442\u0441\u044f, \u043d\u0435\u0442 \u0442\u043e\u0442\u0435\u043c\u0430 \u043f\u0440\u0438 \u043d\u0438\u0437\u043a\u043e\u043c \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435, \u0433\u043e\u043b\u043e\u0434"
      },
      {
            "Helper",
            "friends",
            "Friends",
            "\u0414\u0440\u0443\u0437\u044c\u044f \u043f\u043e\u0434\u0441\u0432\u0435\u0447\u0438\u0432\u0430\u044e\u0442\u0441\u044f \u0432 \u043d\u0438\u043a\u0430\u0445. \u041a\u043e\u043c\u0430\u043d\u0434\u044b: /friend add|del|list"
      },
      {
            "Helper",
            "pvpsafe",
            "PvP Safe",
            "\u041d\u0435 \u0434\u0430\u0451\u0442 \u0441\u043b\u0443\u0447\u0430\u0439\u043d\u043e \u0443\u0434\u0430\u0440\u0438\u0442\u044c \u0434\u0440\u0443\u0433\u0430 \u0438\u0437 \u0441\u043f\u0438\u0441\u043a\u0430 Friends"
      },
      {
            "Helper",
            "configs",
            "Config Manager",
            "Сохранить, загрузить или восстановить профиль"
      },
      {
            "Helper",
            "sprint",
            "Auto Sprint",
            "\u0411\u0435\u0433 \u0431\u0435\u0437 \u0437\u0430\u0436\u0430\u0442\u0438\u044f \u043a\u043b\u0430\u0432\u0438\u0448\u0438, \u043a\u0430\u043a \u00ab\u041f\u0435\u0440\u0435\u043a\u043b\u044e\u0447\u0435\u043d\u0438\u0435 \u0441\u043f\u0440\u0438\u043d\u0442\u0430\u00bb"
      },
      {
            "Helper",
            "norender",
            "NoRender",
            "\u0423\u0431\u0438\u0440\u0430\u0435\u0442 \u043e\u0433\u043e\u043d\u044c \u043f\u0435\u0440\u0435\u0434 \u043b\u0438\u0446\u043e\u043c, \u0442\u0440\u044f\u0441\u043a\u0443 \u0438 \u044d\u0444\u0444\u0435\u043a\u0442\u044b \u043f\u043e\u043b\u044f \u0437\u0440\u0435\u043d\u0438\u044f"
      },
      {
            "Helper",
            "fullbright",
            "FullBright",
            "\u041c\u0430\u043a\u0441\u0438\u043c\u0430\u043b\u044c\u043d\u0430\u044f \u044f\u0440\u043a\u043e\u0441\u0442\u044c \u0432 \u0442\u0451\u043c\u043d\u044b\u0445 \u043c\u0435\u0441\u0442\u0430\u0445 (\u043f\u0440\u043e\u0432\u0435\u0440\u044c\u0442\u0435 \u043f\u0440\u0430\u0432\u0438\u043b\u0430 \u0441\u0435\u0440\u0432\u0435\u0440\u0430)"
      },
      {
            "Helper",
            "lowhp",
            "Low Health",
            "\u041a\u0440\u0430\u0441\u043d\u0430\u044f \u043f\u043e\u0434\u0441\u0432\u0435\u0442\u043a\u0430 \u044d\u043a\u0440\u0430\u043d\u0430 \u043f\u0440\u0438 \u043d\u0438\u0437\u043a\u043e\u043c \u0437\u0434\u043e\u0440\u043e\u0432\u044c\u0435"
      },
      {
            "Helper",
            "optimize",
            "Optimization",
            "\u041f\u0440\u043e\u0440\u0438\u0441\u043e\u0432\u043a\u0430 4 \u0447\u0430\u043d\u043a\u0430 \u0438 \u0443\u0441\u043a\u043e\u0440\u0435\u043d\u0438\u0435 \u0438\u0433\u0440\u044b"
      }
   });
   public static final Map<String, List<Config.Setting>> SETTINGS = Nova.settings(Map.ofEntries(
      Map.entry("economyfps",List.of(new Setting("menu","Menu FPS",null,30,240,60),new Setting("background","Background FPS",null,10,120,30))),
      Map.entry("volclouds",List.of(new Setting("level","Cloud centre Y",null,90,300,190),new Setting("depth","Thickness",null,8,68,34))),
      Map.entry("surfacefx",List.of(new Setting("mirror","Local reflections %",null,0,100,64))),
      Map.entry("hudguard",List.of(new Setting("safe","Screen inset",null,0,32,4),new Setting("bottom","Hotbar space",null,0,80,26))),
      Map.entry("bladecraft",List.of(new Setting("style","Material",new String[]{"Heat","Rime","Runes"},0,0,0),new Setting("strength","Mix %",null,5,100,74),new Setting("speed","Speed %",null,10,180,56))),
      Map.entry("fpsbudget",List.of(new Setting("count","Detail %",null,15,100,70),new Setting("range","Range",null,4,15,10))),
      Map.entry("capedesign",List.of(new Setting("pattern","Symbol",new String[]{"Diamond","Star","Stripes","Silk"},0,0,0))),
      Map.entry("liquidworld",List.of(new Setting("power","Refraction %",null,1,100,36))),
      Map.entry("portalhands",List.of(new Setting("strength","Opacity %",null,10,100,92),new Setting("speed","Speed",null,5,120,50))),
      Map.entry("hotbarplus",List.of(
         new Setting("style","Style",PrismBar.STYLES,0,0,0),
         new Setting("opacity","Opacity %",null,20,100,86),
         new Setting("motion","Motion",new String[]{"Off","Smooth","Quick","Spring"},0,0,1),
         new Setting("keys","Slot numbers",onOff(),0,0,0),
         new Setting("wheel","Item wheel",onOff(),0,0,1))),
      Map.entry("musicaura",List.of(new Setting("bpm","BPM",null,60,200,120),new Setting("pulse","HUD pulse",onOff(),0,0,1))),
      Map.entry("cinema",List.of(new Setting("radius","Distance",null,2,12,5),new Setting("duration","Seconds",null,3,30,10),new Setting("bars","Letterbox",onOff(),0,0,1),new Setting("focus","Soft edges",onOff(),0,0,1),new Setting("lens","Depth of field %",null,0,100,28),new Setting("grading","Film grade %",null,0,100,38))),
      Map.entry("autoheal",List.of(new Setting("hp","HP",null,1,19,7),new Setting("delay","Cooldown, s",null,10,600,30))),
      Map.entry("autofix",List.of(new Setting("percent","Durability %",null,1,90,15),new Setting("delay","Cooldown, s",null,10,600,60))),
      Map.entry("viewmodel",viewSettings()),
      Map.entry("hands3d",List.of(new Setting("power","Power %",null,10,150,75))),
      Map.entry("itemcolor",List.of(new Setting("glowalpha","Glow %",null,5,100,45))),
      Map.entry("collectionfx",CollectionFX.settings),
      Map.entry("blinkfx",List.of(new Setting("interval","Interval",null,1,10,3),new Setting("lifetime","Lifetime, ms",null,100,2500,720))),
      Map.entry("cartfinder",List.of(new Setting("radius","Radius",null,8,128,48))),
      Map.entry("rghelper",List.of(new Setting("radius","Radius",null,2,24,5))),
      Map.entry("smoothbuttons",List.of(new Setting("slide","Slide",null,1,10,4),new Setting("speed","Speed",null,4,30,14))),
      Map.entry("fixedfov",List.of(new Setting("fov","FOV",null,30,110,80))),
      Map.entry("itemradius",List.of(new Setting("radius","Radius",null,2,48,12))),
      Map.entry("bloomfx",List.of(new Setting("power","Power %",null,0,100,46))),
      Map.entry("motionblur",List.of(new Setting("power","Power %",null,0,100,38))),
      Map.entry("rgbshift",List.of(new Setting("power","Power %",null,0,100,28))),
      Map.entry("focusblur",List.of(new Setting("power","Power %",null,0,100,60))),
      Map.entry("screenreflect",List.of(new Setting("power","Power %",null,0,100,52))),
      Map.entry("ambientshade",List.of(new Setting("power","Power %",null,0,100,50))),
      Map.entry("lensstar",List.of(new Setting("power","Power %",null,0,100,60))),
      Map.entry("heatwave",List.of(new Setting("power","Power %",null,0,100,55))),
      Map.entry("exposure",List.of(new Setting("power","Power %",null,0,100,58))),
      Map.entry("filmgrade",List.of(new Setting("power","Power %",null,0,100,64))),
      Map.entry("underlens",List.of(new Setting("power","Power %",null,0,100,55))),
      Map.entry("shafts",List.of(new Setting("power","Power %",null,0,100,40))),
      Map.entry("wetworld",List.of(new Setting("power","Power %",null,0,100,65))),
      Map.entry("swingedit",List.of(new Setting("roll","Roll",null,-150,150,67),new Setting("yaw","Yaw",null,-120,120,32),new Setting("reach","Reach",null,-50,60,20))),
      Map.entry("totemedit",List.of(new Setting("size","Radius",null,20,100,56),new Setting("spin","Spin",null,0,100,44),new Setting("color","Palette",fxColors(),0,0,0))),
      Map.entry("emotes",List.of(new Setting("volume","Emote audio %",null,0,100,45),new Setting("bells","Jingle Bells %",null,0,100,45))),
      Map.entry("emotestudio",List.of(new Setting("beat","Tempo",null,40,200,100),new Setting("arms","Arm swing",null,0,160,88),new Setting("legs","Footwork",null,0,100,55),new Setting("lean","Body roll",null,0,70,24),new Setting("jump","Bounce",null,0,60,16))),
      Map.entry("glasswater",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("sunpaths",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("waterlace",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("moonplankton",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("silksky",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("polarveil",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("dustlane",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("horizonfire",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("meadowwind",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("morningdew",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("wildflowers",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("canopywind",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("leaflight",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("leafdrift",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("barmagnify",List.of(new Setting("size","Zoom %",null,105,150,122))),
      Map.entry("reticlelab",List.of(new Setting("size","Pixel size",null,1,4,1))),
      Map.entry("hitbearing",List.of(new Setting("radius","Radius",null,25,110,54))),
      Map.entry("adaptivegfx",List.of(new Setting("target","Target FPS",null,30,240,60))),
      Map.entry("translate",List.of(new Setting("lang","Language",new String[]{"EN → RU","RU → EN"},0,0,0))),
      Map.entry("planetary",List.of(new Setting("size","Radius %",null,5,34,18),new Setting("bearing","Azimuth",null,0,359,0))),
      Map.entry("meteorfall",List.of(new Setting("period","Interval (s)",null,5,60,17))),
      Map.entry("stylelab",List.of(new Setting("size","Size %",null,60,160,100),new Setting("up","Height",null,-40,40,0),new Setting("hue","Hue",null,0,360,0))),
      Map.entry("rhythmfight",List.of(new Setting("volume","Volume %",null,0,100,29))),
      Map.entry("qvemberhour",List.of(new Setting("power","Сила эффекта %",null,0,100,86))),
      Map.entry("qvspire",List.of(new Setting("power","Сила эффекта %",null,0,100,90))),
      Map.entry("qvsquall",List.of(new Setting("power","Сила эффекта %",null,0,100,85))),
      Map.entry("qvbounce",List.of(new Setting("power","Сила эффекта %",null,0,100,74))),
      Map.entry("qvpenumbra",List.of(new Setting("power","Сила эффекта %",null,0,100,72))),
      Map.entry("qvstreak",List.of(new Setting("power","Сила эффекта %",null,0,100,65))),
      Map.entry("qvgeode",List.of(new Setting("power","Сила эффекта %",null,0,100,83))),
      Map.entry("qvkiln",List.of(new Setting("power","Сила эффекта %",null,0,100,72))),
      Map.entry("yearcycle",List.of(new Setting("season","Season",new String[]{"Auto","Spring","Summer","Autumn","Winter"},0,0,0),new Setting("days","Days per season",null,1,30,7),
         new Setting("power","Intensity %",null,10,100,80),new Setting("wind","Wind %",null,0,100,46),
         new Setting("immersive","Living seasons",onOff(),0,0,1),new Setting("traces","Footprints",onOff(),0,0,1),new Setting("flakes","Snow size %",null,40,175,100),new Setting("snowfall","Snow speed %",null,30,200,85),
         new Setting("crystals","Ice crystals",onOff(),0,0,1),new Setting("replace","Snow instead of rain",onOff(),0,0,1),
         new Setting("whiteout","Зимняя дымка %",null,0,100,65),new Setting("drifts","Snow depth (cm)",null,0,30,14),new Setting("cover","Snow cover",onOff(),0,0,1),
         new Setting("snowrange","Snow distance",null,20,64,60),new Setting("relief","Powder relief %",null,0,100,76),new Setting("twinkle","Crystal glints %",null,0,100,64),
         new Setting("lens","Frost",onOff(),0,0,1),new Setting("quality","Quality",new String[]{"Low","Medium","High","Ultra"},0,0,1))),
      Map.entry("gusts",List.of(new Setting("force","Wind %",null,10,180,85))),
      Map.entry("lensrain",List.of(new Setting("amount","Drops",null,6,48,24))),
      Map.entry("volfog",List.of(new Setting("power","Density %",null,5,100,46))),
      Map.entry("branchstorm",List.of(new Setting("delay","Seconds",null,4,45,13),new Setting("rain","Only rain",onOff(),0,0,1),new Setting("forks","Branches",null,1,8,5))),
      Map.entry("fxforge",List.of(new Setting("shape","Shape",new String[]{"Helix","Bloom","Wave","Crown"},0,0,0),new Setting("r","Radius %",null,25,350,110),new Setting("speed","Speed %",null,0,300,70),new Setting("count","Arms",null,1,8,3),new Setting("tone","Palette",new String[]{"Theme","Ice","Fire","Violet"},0,0,0))),
      Map.entry("groundveil",List.of(new Setting("density","Density %",null,10,100,55))),
      Map.entry("waterwake",List.of(new Setting("radius","Radius %",null,40,180,100))),
      Map.entry("cloudshade",List.of(new Setting("strength","Strength %",null,10,100,80))),
      Map.entry("rain",List.of(new Setting("wide","Rain Pro",onOff(),0,0,1),new Setting("distance","Distance (blocks)",null,16,64,48),new Setting("density","Rain density",null,10,100,78),new Setting("wet","Wet ground",null,0,100,85),new Setting("ripples","Ripples",null,0,100,85),
         new Setting("wind","Wind %",null,0,100,42),new Setting("bearing","Wind angle",null,0,359,30),
         new Setting("gust","Gusts",onOff(),0,0,1),new Setting("fall","Fall speed %",null,50,170,100),
         new Setting("downpour","Грозовая дымка %",null,0,100,51),new Setting("ssr","Puddle reflections",onOff(),0,0,1),new Setting("dry","Dry after rain",onOff(),0,0,1))),
      Map.entry("liquidui",List.of(new Setting("bend","Refraction",null,0,100,68),new Setting("shade","Shade %",null,15,95,56))),
      Map.entry("menustyle",List.of(new Setting("skin","Стиль меню",Look.MENU,0,0,0),new Setting("scale","Menu scale %",null,65,180,122),new Setting("motion","Animation",new String[]{"Float","Slide","Zoom","Instant"},0,0,0),new Setting("opacity","Opacity %",null,30,100,95),
         new Setting("speed","Animation %",null,50,200,100),new Setting("layout","Layout",new String[]{"Grid","List"},0,0,0),
         new Setting("curve","Card shape",new String[]{"Soft","Pill","Compact"},0,0,0))),
      Map.entry("fireaura",List.of(new Setting("color","Color",fxColors(),0,0,4))),
      Map.entry("snowstorm",List.of(new Setting("amount","Snowflakes",null,40,380,175))),
      Map.entry("orbs", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0), new Config.Setting("count", "Amount", null, 1, 8, 3))),
      Map.entry("saturn", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("tornado", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("sakura", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0), new Config.Setting("count", "Amount", null, 20, 200, 80))),
      Map.entry("bubbles", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 5))),
      Map.entry("constellation", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("targetbeam", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("hitslash", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 2))),
      Map.entry("butterflies", List.of(new Setting("color","Color",fxColors(),0,0,0),
         new Setting("count","Count",null,1,12,5), new Setting("size","Size %",null,50,180,100))),
      Map.entry("swordslash", List.of(new Setting("color","Color",fxColors(),0,0,0),
         new Setting("size","Size %",null,50,150,100))),
      Map.entry("jumpgalaxy", List.of(new Setting("color","Color",fxColors(),0,0,0),
         new Setting("size","Radius",null,6,24,13))),
      Map.entry("soultrail", List.of(new Setting("color","Color",fxColors(),0,0,0),
         new Setting("count","Copies",null,1,8,4))),
      Map.entry("magicrunes", List.of(new Setting("color","Color",fxColors(),0,0,0),
         new Setting("size","Radius",null,8,25,14),new Setting("speed","Speed %",null,15,200,80))),
      Map.entry("shockwave", List.of(new Setting("color","Color",fxColors(),0,0,0),
         new Setting("style","Style",new String[]{"Fracture","Classic"},0,0,0),
         new Setting("size","Size %",null,50,160,100))),
      Map.entry("hitmarker", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 2))),
      Map.entry("vignette", List.of(new Config.Setting("power", "Power", null, 10, 100, 45))),
      Map.entry("cinebars", List.of(new Config.Setting("size", "Size", null, 4, 20, 10))),
      Map.entry("skyfx", List.of(
         new Config.Setting("style", "Style", new String[]{"Overcast", "Sunset", "Clouds", "Aurora"}, 0, 0, 1),
         new Config.Setting("intensity", "Brightness", null, 10, 100, 100),
         new Config.Setting("night", "Night Only", onOff(), 0, 0, 0),
         new Config.Setting("drift", "Cloud Drift", onOff(), 0, 0, 0))),
      Map.entry("rainbow", List.of(new Config.Setting("power", "Intensity", null, 10, 100, 70))),
      Map.entry("thunder", List.of(
         new Config.Setting("color", "Color", fxColors(), 0, 0, 2),
         new Config.Setting("freq", "Frequency", null, 1, 10, 5),
         new Config.Setting("flash", "Screen Flash", null, 0, 50, 25),
         new Config.Setting("rain", "Only In Rain", onOff(), 0, 0, 0))),
      Map.entry("lootbeams", List.of(new Config.Setting("min", "Rarity", new String[]{"All", "Uncommon+", "Rare+"}, 0, 0, 0))),
      Map.entry("shield", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 5))),
      Map.entry("glitter", List.of(
         new Config.Setting("color", "Color", fxColors(), 0, 0, 2),
         new Config.Setting("density", "Density", null, 1, 4, 2))),
      Map.entry("dmgflash", List.of(
         new Config.Setting("color", "Color", fxColors(), 0, 0, 3),
         new Config.Setting("power", "Power", null, 10, 100, 60))),
      Map.entry("radar", List.of(
         new Config.Setting("corner", "Corner", new String[]{"Top Left", "Top Right", "Bottom Left", "Bottom Right"}, 0, 0, 3),
         new Config.Setting("size", "Size", null, 64, 140, 90),
         new Config.Setting("range", "Range", null, 8, 64, 32),
         new Config.Setting("show", "Show", new String[]{"Players", "Players + Hostile", "All", "Friends"}, 0, 0, 1))),
      Map.entry("meteors", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 4), new Config.Setting("count", "Amount", null, 1, 16, 6))),
      Map.entry("wings", List.of(new Config.Setting("model", "Model", Solstice.MODELS, 0, 0, 0), new Config.Setting("color", "Color", fxColors(), 0, 0, 0), new Config.Setting("size", "Size", null, 60, 160, 100))),
      Map.entry("magiccircle", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0), new Config.Setting("size", "Size", null, 8, 30, 15))),
      Map.entry("dragon", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("fireflies", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 4), new Config.Setting("count", "Amount", null, 10, 120, 45))),
      Map.entry("footsteps", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("phantom", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("bladetrail", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0), new Config.Setting("weapons", "Weapons Only", onOff(), 0, 0, 1))),
      Map.entry("projtrails", List.of(new Config.Setting("color", "Color", fxColors(), 0, 0, 0))),
      Map.entry("customfog", List.of(new Config.Setting("color", "Color", new String[]{"Theme", "Purple", "Pink", "Blue", "Red", "Green", "White", "Black"}, 0, 0, 0), new Config.Setting("density", "Density", null, 0, 100, 50))),
      Map.entry("swinganim", List.of(new Config.Setting("style", "Style", new String[]{"Slash", "Spin", "Stab", "Chop", "Smooth"}, 0, 0, 0))),
      Map.entry(
         "christmas",
         List.of(
            new Config.Setting("menu_snow", "Menu Snow", onOff(), 0, 0, 1),
            new Config.Setting("inv_snow", "Inventory Snow", onOff(), 0, 0, 1),
            new Config.Setting("world_snow", "World Snow", onOff(), 0, 0, 1),
            new Config.Setting("hat_self", "Santa Hat (Me)", onOff(), 0, 0, 1),
            new Config.Setting("hat_others", "Santa Hat (Others)", onOff(), 0, 0, 1),
            new Setting("lights","Lights",new String[]{"Classic","Ice","Candy"},0,0,0),
            new Config.Setting("garland", "Garland", onOff(), 0, 0, 1),
            new Config.Setting("density", "Snow Amount", null, 20, 200, 90)
         )
      ),
      Map.entry(
         "trail",
         List.of(
            new Config.Setting("type", "Style", new String[]{"Ribbon", "Rainbow Ribbon", "Sparkles"}, 0, 0, 0),
            new Config.Setting("density", "Sparkle Amount", null, 1, 8, 3),
            new Config.Setting("length", "Ribbon Length", null, 8, 60, 26)
         )
      ),
      Map.entry("hudscale", List.of(new Config.Setting("global", "Size %", null, 60, 160, 100),
         new Setting("edition","HUD",Look.NAMES,0,0,7),
         new Setting("layout","Layout",new String[]{"Nova","Classic"},0,0,0),
         new Setting("opacity","Panel opacity %",null,20,100,82),
         new Setting("radius","Corners",null,0,18,7),new Setting("gap","Snap spacing",null,0,16,3),new Setting("snap","Snap radius",null,0,12,4),
         new Setting("icons","HUD icons",onOff(),0,0,1))),
      Map.entry(
         "autoswap",
         List.of(
            new Config.Setting("key", "Key", new String[]{"R", "G", "X", "C", "V", "Z", "B"}, 0, 0, 0),
            new Config.Setting("slot", "Hotbar Slot", null, 1, 9, 9),
            new Config.Setting("refill", "Replace Popped Totem", onOff(), 0, 0, 1),
            new Config.Setting("delay", "Delay ms", null, 0, 300, 50)
         )
      ),
      Map.entry("hud_armor", List.of(new Config.Setting("orientation", "Layout", new String[]{"Row", "Column"}, 0, 0, 1), new Config.Setting("bars", "Durability Bars", onOff(), 0, 0, 1))),
      Map.entry(
         "wheelbind",
         List.of(
            new Config.Setting("key", "Hold", new String[]{"Alt", "Ctrl", "Shift"}, 0, 0, 0),
            new Config.Setting("action", "Changes", new String[]{"Hands Size", "Zoom FOV", "Crosshair Size", "ESP Size"}, 0, 0, 0)
         )
      ),
      Map.entry(
         "alerts",
         List.of(
            new Config.Setting("tool", "Tool Breaking", onOff(), 0, 0, 1),
            new Config.Setting("totem", "No Totem", onOff(), 0, 0, 1),
            new Config.Setting("food", "Low Food", onOff(), 0, 0, 1),
            new Config.Setting("ping", "High Ping", onOff(), 0, 0, 1),new Setting("spike","Ping spike (ms)",null,25,250,85)
         )
      ),
      Map.entry("uifont", List.of(new Setting("face", "Typeface", new String[]{"Inter", "Inter Bold", "Minecraft"},0,0,0))),
      Map.entry("uisounds", List.of(new Setting("volume","Volume",null,0,100,35))),
      Map.entry("worldlyrics",List.of(
         new Setting("online","Lyrics source",new String[]{"Local LRC","LRC + LRCLIB"},0,0,1),
         new Setting("mode","Motion",new String[]{"World","Follow"},0,0,0),
         new Setting("style","Style",new String[]{"Liquid","Matte"},0,0,0),
         new Setting("distance","Distance",null,3,14,6),
         new Setting("size","Size %",null,60,160,100),
         new Setting("offset","Offset ms",null,-3000,3000,0))),
      Map.entry("hud_media", List.of(new Setting("source","Source",new String[]{"Auto","Spotify","System"},0,0,0), new Config.Setting("bar", "Progress Bar", onOff(), 0, 0, 1))),
      Map.entry("mainmenu", List.of(new Setting("winter","Зимняя деревня",onOff(),0,0,1),new Setting("wall","Wallpaper",new String[]{"Meadow","Stars","Orbit","Dusk","Glacier","Neon Drive","Moonrise"},0,0,0),new Setting("intro","Intro",onOff(),0,0,1),new Config.Setting("clock", "Show Clock", onOff(), 0, 0, 1))),
      Map.entry(
         "attackind", List.of(new Config.Setting("style", "Style", new String[]{"Ring", "Bar"}, 0, 0, 0), new Config.Setting("size", "Size", null, 6, 20, 11))
      ),
      Map.entry(
         "killfx",
         List.of(
            new Config.Setting("style", "Style", new String[]{"Burst", "Spirit", "Pulse", "Black Hole", "Thunder", "Ascension", "Supernova", "Phoenix", "Rose Explosion", "Reality Break", "Time Fracture", "Soul Stealer", "Origami Burst", "Portal Death", "Бусик ТЦК", "UFO", "Piano", "Train", "Angel", "Rocket", "Supercell", "Execution Sword", "Glass Break", "Chess Checkmate", "Slot Machine", "Nuclear Blast", "Train Express", "Soul Butterfly", "Sand Collapse", "Coffin Dance", "Quarry Finisher", "Kraken", "Cinema", "Judgement", "Infinity Mirror", "Kill Fracture", "Soul Extraction", "Clock Stop", "Prism Rupture", "Black Flash", "Death Bloom", "Pixel Storm", "Orbital Blade", "Reality Collapse"}, 0, 0, 0),
            new Setting("radiance","Свет %",null,0,100,84),
            new Setting("shock","Преломление %",null,0,100,46),
            new Setting("embers","Искры %",null,0,100,78),
            new Config.Setting("color", "Color", fxColors(), 0, 0, 0),
            new Setting("radius","Hole radius %",null,60,180,110),
            new Setting("realitybreak","+ Reality Break",onOff(),0,0,0),
            new Setting("timefracture","+ Time Fracture",onOff(),0,0,0),
            new Setting("soulstealer","+ Soul Stealer",onOff(),0,0,0),
            new Setting("origami","+ Origami Burst",onOff(),0,0,0),
            new Config.Setting("sound", "Sound", onOff(), 0, 0, 1)
         )
      ),
      Map.entry(
         "cosmetics",
         List.of(
            new Config.Setting("hat", "Hat", Solstice.HATS, 0, 0, 0),
            new Config.Setting("mask", "Mask", Solstice.MASKS, 0, 0, 0),
            new Config.Setting("cape", "Cape", onOff(), 0, 0, 0),
            new Config.Setting("capestyle", "Cape Style", java.util.Arrays.copyOfRange(Yule.CAPES,1,Yule.CAPES.length), 0, 0, 0),
            new Config.Setting("pet", "Pet", Solstice.PETS, 0, 0, 0),
            new Setting("wear","Clothing",Yule.CLOTHES,0,0,0),
            new Setting("sword","Back",new String[]{"None","Floating Sword","Katana","Demon Tail"},0,0,0),
            CosmeticStyle.tint(0, "Cape Tint"), CosmeticStyle.tint(1, "Hat Tint"),
            CosmeticStyle.tint(2, "Face Tint"), CosmeticStyle.tint(3, "Wing Tint"),
            new Setting("mascot","Model",Mascots.names,0,0,0),CosmeticStyle.tint(6,"Model Tint"),
            new Setting("wrist","Wrist",Yule.WRISTS,0,0,0),CosmeticStyle.tint(7,"Wrist Tint"),
            CosmeticStyle.tint(4, "Pet Tint"), CosmeticStyle.tint(5, "Clothing Tint"),
            new Setting("haloColor","Halo Color",fxColors(),0,0,4)
         )
      ),
      Map.entry("waypoints", List.of(new Config.Setting("dist", "Show Distance", onOff(), 0, 0, 1), new Config.Setting("size", "Size", null, 70, 140, 100))),
      Map.entry(
         "crosshair",
         List.of(
            new Config.Setting("style", "Style", new String[]{"Cross", "Dot", "Circle", "Square", "Diamond"}, 0, 0, 0),
            new Config.Setting("color", "Color", new String[]{"Theme", "White", "Red", "Rainbow"}, 0, 0, 0),
            new Config.Setting("target", "Red On Target", onOff(), 0, 0, 1),
            new Config.Setting("outline", "Outline", onOff(), 0, 0, 1),
            new Config.Setting("dynamic", "Spread On Move", onOff(), 0, 0, 1),
            new Config.Setting("size", "Size", null, 2, 20, 8),
            new Config.Setting("gap", "Gap", null, 0, 12, 4),
            new Config.Setting("thickness", "Thickness", null, 1, 6, 2)
         )
      ),
      Map.entry(
         "hands",
         List.of(
            new Config.Setting("x", "Main: Left / Right", null, -50, 50, 0),
            new Config.Setting("y", "Main: Down / Up", null, -50, 50, 0),
            new Config.Setting("z", "Main: Far / Close", null, -50, 50, 0),
            new Config.Setting("scale", "Main: Size", null, 50, 150, 100),
            new Config.Setting("ox", "Off: Left / Right", null, -50, 50, 0),
            new Config.Setting("oy", "Off: Down / Up", null, -50, 50, 0),
            new Config.Setting("oz", "Off: Far / Close", null, -50, 50, 0),
            new Config.Setting("oscale", "Off: Size", null, 50, 150, 100)
         )
      ),
      Map.entry(
         "hitcolor",
         List.of(
            new Setting("fullbody", "Full body + armor", onOff(), 0, 0, 1),
            new Config.Setting("color", "Color", new String[]{"Red", "Theme", "White", "Rainbow", "Custom", "Gradient"}, 0, 0, 0),
            new Setting("red", "Red", null, 0, 255, 255),
            new Setting("green", "Green", null, 0, 255, 0),
            new Setting("blue", "Blue", null, 0, 255, 0),
            new Setting("fade", "Fade", onOff(), 0, 0, 1),
            new Config.Setting("strength", "Strength", null, 10, 100, 100),
            new Config.Setting("duration", "Duration", null, 100, 800, 350)
         )
      ),
      Map.entry(
         "nametags",
         List.of(
            new Setting("players", "Players", onOff(), 0, 0, 1),
            new Setting("mobs", "Mobs", onOff(), 0, 0, 0),
            new Setting("animals", "Animals", onOff(), 0, 0, 0),
            new Setting("tags", "Nametags", onOff(), 0, 0, 1),
            new Setting("box", "Box", new String[]{"Off", "Full", "Corners"}, 0, 0, 0),
            new Setting("espcolor", "Box color", new String[]{"Theme", "RGB", "Rainbow"}, 0, 0, 0),
            new Setting("espred", "Red", null, 0, 255, 255),
            new Setting("espgreen", "Green", null, 0, 255, 255),
            new Setting("espblue", "Blue", null, 0, 255, 255),
            new Setting("fill", "Fill %", null, 0, 80, 0),
            new Setting("line", "Line width", null, 1, 4, 1),
            new Setting("bar", "Health bar", onOff(), 0, 0, 1),
            new Setting("distance", "Distance", onOff(), 0, 0, 0),
            new Config.Setting("health", "Health", onOff(), 0, 0, 1),
            new Config.Setting("items", "Armor & Items", onOff(), 0, 0, 1),
            new Config.Setting("scaling", "Distance Scale", onOff(), 0, 0, 1),
            new Config.Setting("self", "Show Own (F5)", onOff(), 0, 0, 0),
            new Config.Setting("size", "Size", null, 60, 160, 100),
            new Config.Setting("range", "Range", null, 16, 128, 64)
         )
      ),
      Map.entry(
         "jumpcircles",
         List.of(new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow"}, 0, 0, 0), new Config.Setting("size", "Size", null, 5, 30, 14))
      ),
      Map.entry(
         "chinahat",
         List.of(
            new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow"}, 0, 0, 0),
            new Config.Setting("self", "On Me", onOff(), 0, 0, 1),
            new Config.Setting("others", "On Others", onOff(), 0, 0, 1),
            new Config.Setting("size", "Size", null, 6, 16, 10)
         )
      ),
      Map.entry("dmgnum", List.of(new Config.Setting("range", "Range", null, 8, 48, 24), new Config.Setting("size", "Size", null, 60, 160, 100))),
      Map.entry(
         "hitsound",
         List.of(
            new Config.Setting("type", "Sound", new String[]{"Ding", "Arrow", "Crystal", "Level", "Pop"}, 0, 0, 0),
            new Config.Setting("volume", "Volume", null, 1, 10, 6),
            new Config.Setting("pitch", "Pitch", null, 5, 20, 12)
         )
      ),
      Map.entry(
         "blockoutline",
         List.of(new Setting("color","Color",new String[]{"Theme","Rainbow","Custom","Gradient","Sunset"},0,0,0), new Setting("mode","Mode",new String[]{"Classic","Solid","Plasma","Cobweb","Aurora","Rainbow","Galaxy","Liquid","Pulse","Hologram","Crystal","Matrix","Stars","Nebula","Hex","Circuit","Black Hole","Lava","Lightning","Water","Noise","Fractal","Scan","Ripple","Void"},0,0,0), new Setting("fill","Fill",onOff(),0,0,1), new Setting("red","Red",null,0,255,120), new Setting("green","Green",null,0,255,180), new Setting("blue","Blue",null,0,255,255), new Setting("fillcolor","Fill Color",new String[]{"Match","Custom"},0,0,0), new Setting("fr","Fill Red",null,0,255,0), new Setting("fg","Fill Green",null,0,255,0), new Setting("fb","Fill Blue",null,0,255,0), new Setting("opacity","Fill Opacity",null,0,100,18), new Setting("speed","Speed",null,0,300,100), new Setting("r2","Gradient Red",null,0,255,170), new Setting("g2","Gradient Green",null,0,255,80), new Setting("b2","Gradient Blue",null,0,255,255), new Setting("detail","Detail",null,1,32,12), new Setting("stops","Gradient Colors",null,2,7,2), new Setting("r3","Color 3 Red",null,0,255,120), new Setting("g3","Color 3 Green",null,0,255,180), new Setting("b3","Color 3 Blue",null,0,255,255), new Setting("r4","Color 4 Red",null,0,255,120), new Setting("g4","Color 4 Green",null,0,255,180), new Setting("b4","Color 4 Blue",null,0,255,255), new Setting("r5","Color 5 Red",null,0,255,120), new Setting("g5","Color 5 Green",null,0,255,180), new Setting("b5","Color 5 Blue",null,0,255,255), new Setting("r6","Color 6 Red",null,0,255,120), new Setting("g6","Color 6 Green",null,0,255,180), new Setting("b6","Color 6 Blue",null,0,255,255), new Setting("r7","Color 7 Red",null,0,255,120), new Setting("g7","Color 7 Green",null,0,255,180), new Setting("b7","Color 7 Blue",null,0,255,255),
            new Setting("full","Full",onOff(),0,0,0),
            new Setting("edge","Outline opacity",null,0,100,100),
            new Setting("width","Thickness × 0.1",null,5,50,15),
            new Setting("glow","Glow",onOff(),0,0,1),
            new Setting("power","Glow strength",null,0,200,95),
            new Setting("brightness","Brightness",null,0,200,100),
            new Setting("scale","Scale × 0.1",null,1,50,10),
            new Setting("smooth","Smooth transition",onOff(),0,0,1),
            new Setting("quality","Quality",new String[]{"Low","Medium","High","Ultra"},0,0,2))
      ),
      Map.entry("customtime", List.of(new Config.Setting("hour", "Hour", null, 0, 23, 12))),
      Map.entry("customweather", List.of(new Config.Setting("type", "Weather", new String[]{"Clear", "Rain", "Thunder"}, 0, 0, 0))),
      Map.entry("hud_target", List.of(new Setting("gear","Hands and armor",onOff(),0,0,1),new Setting("activity","Action",onOff(),0,0,1),new Setting("layout","Layout",new String[]{"Classic","Pulse"},0,0,1),new Config.Setting("mode", "Position", new String[]{"Fixed", "Follow"}, 0, 0, 0))),
      Map.entry("zoom", List.of(new Config.Setting("fov", "Zoom FOV", null, 10, 60, 30), new Config.Setting("scroll", "Scroll Zoom", onOff(), 0, 0, 1))),
      Map.entry("grasstint", List.of(new Config.Setting("color", "Color", new String[]{"Default", "Autumn", "Gold", "Pink", "Purple", "Blue", "Cyan", "Theme"}, 0, 0, 1))),
      Map.entry("foliagetint", List.of(new Config.Setting("color", "Color", new String[]{"Default", "Autumn", "Gold", "Pink", "Purple", "Blue", "Cyan", "Theme"}, 0, 0, 1))),
      Map.entry("chunkborders", List.of(new Config.Setting("range", "Range", null, 1, 3, 1))),
      Map.entry("saturation",List.of(new Setting("amount","Saturation %",null,0,200,125))),
      Map.entry("toolsaver",List.of(new Setting("limit","Durability %",null,1,30,8))),
      Map.entry("soundmix",List.of(new Setting("rain","Rain",null,0,100,45),new Setting("portal","Portal",null,0,100,35),new Setting("blast","Explosions",null,0,100,60),new Setting("mobs","Mobs",null,0,100,75))),
      Map.entry("prismforge", List.of(
         new Setting("style","Material",new String[]{"Polar Silk","Solar Veins","Ghost Flame","Eclipse","Sakura"},0,0,0),
         new Setting("strength","Strength",null,5,100,85),
         new Setting("speed","Speed",null,0,100,48),
         new Setting("color","Palette",new String[]{"Aurora","Theme","Ice","Rose","Solar"},0,0,0))),
      Map.entry("shulkerpeek",List.of(new Setting("trigger","Show",new String[]{"Hover","Shift"},0,0,0))),
      Map.entry("glintfx",List.of(new Setting("weave","Перелив",new String[]{"Classic","Opal Silk","Stardust","Molten Gold","Prism Cut"},0,0,1),
         new Setting("strength","Strength %",null,0,100,58),new Setting("speed","Speed %",null,0,100,50),
         new Setting("color","Palette",new String[]{"Aurora","Theme","Ice","Rose","Solar"},0,0,0))),
      Map.entry("itemstage",List.of(new Setting("speed","Вращение %",null,0,100,38),new Setting("tilt","Наклон",null,0,35,12))),
      Map.entry("flightloot",List.of(new Setting("duration","Полёт мс",null,240,1200,610))),
      Map.entry("slotmotion",List.of(new Setting("duration","Движение мс",null,90,450,205))),
      Map.entry("auroraarmor",List.of(
         new Setting("style","Style",new String[]{"Aurora","Pulse","Galaxy","Crystal","Ember","Void","Scan","Reflection"},0,0,0),
         new Setting("detail","Detail",null,4,14,10),
         new Setting("color","Color",fxColors(),0,0,0),
         new Setting("alpha","Opacity",null,5,100,98),new Setting("speed","Speed",null,0,200,100),
         new Setting("strength","Intensity",null,10,150,100),
         new Setting("head","Helmet",onOff(),0,0,1),new Setting("chest","Chest",onOff(),0,0,1),
         new Setting("legs","Legs",onOff(),0,0,1),new Setting("feet","Boots",onOff(),0,0,1))),
      Map.entry("hud_warn",List.of(new Setting("threshold","Below %",null,1,50,10))),
      Map.entry("footprints",List.of(new Setting("style","Trail",new String[]{"Natural","Ice","Runes","Flame","Sakura"},0,0,0))),
      Map.entry("galaxyhand", material(78, 50)),
      Map.entry("crystalweapons", material(68, 45)),
      Map.entry("liquidglass", material(85, 40)),
      Map.entry("dynamicsky", List.of(
         new Config.Setting("system", "Cycle", new String[]{"World", "Fast", "Sunset", "Midnight"}, 0, 0, 0),
         new Config.Setting("intensity", "Strength", null, 10, 100, 90))),
      Map.entry("weaponglow", List.of(
         new Config.Setting("style", "Style", new String[]{"Sakura", "Theme", "Pulse", "Frost", "Ember", "Prism"}, 0, 0, 0),
         new Config.Setting("width", "Width", null, 1, 8, 4),
         new Config.Setting("bloom", "Bloom", null, 0, 100, 38),
         new Config.Setting("tint", "Tint", null, 0, 50, 14))),
      Map.entry("hitsparks", List.of()),
      Map.entry("camshake", List.of(new Config.Setting("strength", "Strength", null, 1, 10, 5))),
      Map.entry("cambreath", List.of()),
      Map.entry("sprintfov", List.of(new Config.Setting("amount", "Amount", null, 2, 30, 10))),
      Map.entry("companion", List.of(new Config.Setting("style", "Style", new String[]{"Light", "Fire", "Frost"}, 0, 0, 0))),
      Map.entry("pollen", List.of()),
      Map.entry("stepfx", List.of(new Config.Setting("style", "Particle", new String[]{"Hearts", "Notes", "Flames", "Snow", "Stars"}, 0, 0, 0))),
      Map.entry("freelook", List.of(new Config.Setting("f5", "Auto F5", onOff(), 0, 0, 1))),
      Map.entry("cinematic", List.of()),
      Map.entry("camdist", List.of(new Config.Setting("distance", "Distance", null, 2, 16, 4))),
      Map.entry("watertint", List.of(new Config.Setting("color", "Color", new String[]{"Default", "Cyan", "Blue", "Purple", "Pink", "Green", "Theme"}, 1, 0, 0))),
      Map.entry("hud_inventory", List.of(new Config.Setting("pos", "Position", new String[]{"Top Left", "Top Right", "Bottom Left", "Bottom Right"}, 0, 0, 2))),
      Map.entry("hud_graph", List.of(new Config.Setting("mode", "Graph", new String[]{"FPS", "Ping"}, 0, 0, 0), new Config.Setting("pos", "Position", new String[]{"Top Left", "Top Right", "Bottom Left", "Bottom Right"}, 0, 0, 1))),
      Map.entry("hud_minimap", List.of(
         new Config.Setting("size", "Size", new String[]{"Small", "Medium", "Large"}, 0, 0, 1),
         new Config.Setting("zoom", "Zoom", new String[]{"1x", "2x", "3x"}, 0, 0, 1),
         new Config.Setting("pos", "Position", new String[]{"Top Left", "Top Right", "Bottom Left", "Bottom Right"}, 0, 0, 1))),
      Map.entry("chatfx", List.of(
         new Config.Setting("time", "Timestamps", onOff(), 0, 0, 1),
         new Config.Setting("mention", "Highlight Mentions", onOff(), 0, 0, 1),
         new Config.Setting("friends", "Highlight Friends", onOff(), 0, 0, 1))),
      Map.entry("ring", List.of(new Config.Setting("radius", "Ring Radius", null, 4, 16, 8))),
      Map.entry("edge_glow", List.of(new Config.Setting("power", "Intensity", null, 10, 100, 50))),
      Map.entry(
         "hitbox",
         List.of(
            new Config.Setting("target", "Show", new String[]{"Players", "Mobs", "All"}, 0, 0, 0),
            new Config.Setting("color", "Color", colors(), 0, 0, 0),
            new Config.Setting("alpha", "Opacity", null, 20, 100, 100),
            new Config.Setting("range", "Range", null, 8, 64, 32)
         )
      ),
      Map.entry(
         "target_esp",
         List.of(
            new Config.Setting("style", "Style", new String[]{"Ghosts", "Diamond", "Diamonds", "Halo", "Orbs", "Dashed Box", "Solid Box", "Ghost V2", "Blades", "Eclipse", "Helix", "Shard Crown", "Serpent", "Solar Eclipse", "Chains", "Saturn", "Butterflies", "Dragon", "Shards", "Singularity", "Playing Cards", "Scan", "Casino", "Clockwork", "Nine Tails", "Paper Storm", "Samurai Seal", "Cyber Snake", "Fallen Angel", "Rose Garden", "Golden Chains", "Mirror Fragments", "Hologram", "Aurora Veil", "Combat Portal", "Plasma Orbit", "Crystal Orbit", "Health Ring", "Neon Cage", "Lightning Prison", "DNA", "Rune Circle", "Pendulum"}, 0, 0, 8),
            new Setting("radiance","Свечение %",null,0,100,78),
            new Setting("response","Отклик на удар %",null,0,100,62),
            new Setting("pearl","Перелив %",null,0,100,65),
            new Config.Setting("color", "Color", espColors(), 0, 0, 0),
            new Setting("thickness","Pendulum thickness",null,1,10,5),
            new Setting("bloom","Pendulum glow %",null,0,100,78),
            new Setting("arc","Pendulum angle",null,15,180,74),
            new Setting("cards","Card count",null,4,20,10),
            new Setting("scanwidth","Scan width %",null,3,40,18),
            new Config.Setting("dust", "Floating Dots", onOff(), 0, 0, 1),
            new Config.Setting("size", "Size", null, 5, 20, 10),
            new Config.Setting("speed", "Speed", null, 0, 20, 8),
            new Config.Setting("dash", "Box Dash Length", null, 4, 30, 14)
         )
      ),
      Map.entry(
         "hit_fx",
         List.of(
            new Config.Setting("type", "Style", new String[]{"Sparks", "Ring Pop", "Embers", "Shockwave", "Lightning", "Crescent Slash", "Cross Slash", "Glass Break", "Electric Burst", "Energy Explosion", "Sakura Slash", "Rune Impact", "Black Hole Impact", "Plasma Burst", "Crystal Break", "Star Explosion", "Pixel Dissolve"}, 0, 0, 0),
            new Config.Setting("color", "Color", new String[]{"Theme", "Rainbow", "White", "Red"}, 0, 0, 0),
            new Config.Setting("count", "Amount", null, 1, 12, 6)
         )
      ),
      Map.entry("sprint", List.of(new Config.Setting("water", "Sprint In Water", onOff(), 0, 0, 0))),
      Map.entry(
         "norender",
         List.of(
            new Config.Setting("fire", "Fire Overlay", hideKeep(), 0, 0, 0),
            new Config.Setting("hurt", "Hurt Shake", hideKeep(), 0, 0, 0),
            new Config.Setting("fov", "FOV Effects", hideKeep(), 0, 0, 0),
            new Config.Setting("nausea", "Nausea / Portal", hideKeep(), 0, 0, 0),
            new Config.Setting("bob", "View Bobbing", hideKeep(), 0, 0, 1)
         )
      ),
      Map.entry("hud_keys", List.of(new Config.Setting("extra", "Mouse & Space", onOff(), 0, 0, 1))),
      Map.entry("scorestyle",List.of(new Setting("mode","Style",new String[]{"Glass","Compact","Stripe"},0,0,0),
         new Setting("scores","Scores",onOff(),0,0,1),new Setting("width","Width",null,120,260,180))),
      Map.entry("hud_watermark", List.of(new Setting("ping","Show Ping",onOff(),0,0,0),new Setting("music","Music HUD",onOff(),0,0,0),new Setting("logo","Watermark Icon",onOff(),0,0,1), new Config.Setting("name", "Show Nickname", onOff(), 0, 0, 1))),
      Map.entry(
         "hud_arraylist", List.of(new Config.Setting("gradient", "Gradient", onOff(), 0, 0, 1), new Config.Setting("bg", "Background", onOff(), 0, 0, 1))
      ),
      Map.entry("hud_clock", List.of(new Config.Setting("fmt", "Format", new String[]{"24h", "12h"}, 0, 0, 0))),
      Map.entry("hud_speed", List.of(new Config.Setting("unit", "Units", new String[]{"blocks/s", "km/h"}, 0, 0, 0))),
      Map.entry(
         "optimize",
         List.of(
            new Setting("budget","Effect budget %",null,20,100,45),
            new Config.Setting("rd", "Render Distance", null, 2, 16, 4),
            new Config.Setting("sim", "Simulation Dist.", null, 5, 12, 6),
            new Config.Setting("particles", "Particles", new String[]{"Keep", "Fewer", "Minimal"}, 0, 0, 0),
            new Config.Setting("clouds", "Clouds", offKeep(), 0, 0, 0),
            new Config.Setting("shadows", "Entity Shadows", offKeep(), 0, 0, 0),
            new Config.Setting("blend", "Biome Blend", offKeep(), 0, 0, 0),
            new Config.Setting("gfx", "Graphics", new String[]{"Fast", "Keep"}, 0, 0, 0),
            new Config.Setting("fps", "FPS Limit", new String[]{"Unlimited", "Keep"}, 0, 0, 0),
            new Config.Setting("vsync", "VSync", offKeep(), 0, 0, 0)
         )
      )
   ));
   private static final Set<String> DEFAULT_ON = Set.of(
      "qvwindflutes","qvsoftbanks","qvfirn","qvdiamonddust","qvrimeferns","qvbluecavities","qvspindrift","qvalpenglow","qvicelenses","qvsuncups",
      "emotes","dancecam","dancequeue","dancetimer","beatrings","dancefloor","musicorbit",
      "deathmarker","dynamicmenu","friendalerts","fightsummary","beyond",
      "invsearch","shulkerpeek","toolsaver","invfull","slotlock","calculator","chatcopy","chatsearch","portalcalc","quickbind","smartprofiles","gallery","spotlight",
      "hotbarplus", "liquidui", "island", "uisounds", "uifont", "menustyle",
      "zoom",
      "hud_fps",
      "hud_coords",
      "hud_armor",
      "hud_effects",
      "hud_keys",
      "christmas",
      "hud_watermark",
      "hud_arraylist",
      "hud_notify",
      "nametags",
      "jumpcircles",
      "dmgnum",
      "mainmenu",
      "killfx",
      "waypoints",
      "friends",
      "pvpsafe",
      "configs",
      "alerts",
      "seeinblocks",
      "scene_loading","scene_death","scene_wake","scene_biome","scene_frost","scene_nether","scene_sleep","scene_water","scene_respawn","surprise_salute","surprise_constellation","surprise_garland",
      "dmgtracker",
      "wheelbind",
      "totempops",
      "crosshairhp",
      "combattimer",
      "hudscale",
      "alts"
   );
   private static final Map<String, Boolean> ON = new HashMap<>();
   private static final Map<String, Integer> VAL = new HashMap<>();
   public static final Map<String, double[]> HUD_POS = new HashMap<>();
   static final Map<String,Integer> inks=new HashMap<>();
   static final int[] gradients={0xff7462ff,0xff51eeee,0xffff5588,0xffffc05c,0xff43dfab,0xff2582ff};
   public static final Map<String, Float> HUD_SCALE = new HashMap<>();
   private static int theme = 6;
   private static final class Storage { static final Path FILE=FabricLoader.getInstance().getConfigDir().resolve("quarry_client.json"); }
   public static final String VERSION = "1.16.0-rc.25";

   private static List<Setting> material(int strength, int speed) {
      return List.of(new Setting("strength", "Strength", null, 5, 100, strength),
         new Setting("speed", "Speed", null, 0, 100, speed),
         new Setting("color", "Palette", new String[]{"Aurora", "Theme", "Ice", "Rose", "Solar"}, 0, 0, 0));
   }

   private static String[] fxColors() {
      return new String[]{"Theme", "Rainbow", "White", "Red", "Gold", "Cyan", "Black"};
   }

   private static List<Setting> viewSettings(){
      var result=new java.util.ArrayList<Setting>();
      for(String side:List.of("main","off"))for(String op:List.of("translate","rotate"))for(String axis:List.of("x","y","z")){
         int max=op.equals("translate")?200:180;
         result.add(new Setting(side+op+axis,side+" "+op+" "+axis,null,-max,max,0));
      }
      return List.copyOf(result);
   }
   private static String[] onOff() {
      return new String[]{"Off", "On"};
   }

   private static String[] colors() {
      return new String[]{"Theme", "White", "Red", "Green"};
   }

   private static String[] espColors() {
      int n = THEME_NAMES.length;
      String[] out = new String[n + 4];
      out[0] = "Theme";
      System.arraycopy(THEME_NAMES, 0, out, 1, n);
      out[n + 1] = "White";
      out[n + 2] = "Rainbow";
      out[n + 3] = "Health";
      return out;
   }

   private static String[] offKeep() {
      return new String[]{"Disable", "Keep"};
   }

   private static String[] hideKeep() {
      return new String[]{"Hide", "Keep"};
   }

   public static boolean get(String id) {
      if (BetaSystem.safe && !BetaSystem.allowed(id)) return false;
      Map<String,Boolean> preview = StudioScreen.preview;
      if (preview != null && preview.containsKey(id)) return preview.get(id);
      if(id.startsWith("hud_")&&!Hud.editing()&&SessionTools.hidden(id))return false;
      return SessionTools.trying(id)?SessionTools.value():saved(id);
   }

   static boolean saved(String id) {
      return ON.getOrDefault(id, DEFAULT_ON.contains(id));
   }

   static void scene(Map<String,Boolean> changes){
      for(var e:changes.entrySet())if(e.getKey().startsWith("nova"))ON.put(e.getKey(),e.getValue());
      save();
   }

   public static void toggle(String id) {
      boolean enable = !saved(id);
      if(enable && id.equals("prismforge")){
         ON.put("galaxyhand",false);ON.put("liquidglass",false);ON.put("crystalweapons",false);
      }
      if(enable && (id.equals("galaxyhand") || id.equals("liquidglass") || id.equals("crystalweapons")))ON.put("prismforge",false);
      if (enable && id.equals("galaxyhand")) ON.put("liquidglass", false);
      if (enable && id.equals("liquidglass")) ON.put("galaxyhand", false);
      if (enable && id.equals("dynamicsky")) ON.put("skyfx", false);
      if (enable && id.equals("skyfx")) ON.put("dynamicsky", false);
      ON.put(id, enable);
      save();
   }

   static void applyLayers(Map<String,Boolean> changes){
      ON.putAll(changes);
      save();
   }
   private static Runnable restoreLayout;
   static void preset(String mode){
      if(mode.equals("undo")){
         if(restoreLayout!=null){restoreLayout.run();restoreLayout=null;save();}
         return;
      }
      var flags=new HashMap<String,Boolean>();
      for(String[] f:FEATURES)if(f[1].startsWith("hud_") || f[1].startsWith("pvp") || Set.of("island","targetmodel","islandstats","streamer").contains(f[1]))flags.put(f[1],saved(f[1]));
      var positions=new HashMap<>(HUD_POS);var scales=new HashMap<>(HUD_SCALE);
      int layout=setting("hud_armor","orientation");
      if(restoreLayout==null)restoreLayout=()->{
         ON.putAll(flags);HUD_POS.clear();HUD_POS.putAll(positions);HUD_SCALE.clear();HUD_SCALE.putAll(scales);
         setSettingQuiet("hud_armor","orientation",layout);
      };
      boolean pvp=mode.equals("pvp"),full=mode.equals("premium"),stream=mode.equals("streamer");
      if(!pvp && !full && !stream && !mode.equals("minimal"))throw new IllegalArgumentException();
      for(String[] f:FEATURES)if(f[1].startsWith("hud_"))ON.put(f[1],false);
      for(String key:List.of("watermark","fps","notify"))ON.put("hud_"+key,true);
      if(pvp||full)for(String key:List.of("armor","keys","target","ping","effects","cps"))ON.put("hud_"+key,true);
      for(String id:List.of("pvppace","pvpwindow","pvpbest","pvpburst","pvpsupply","pvpshield","pvpguard","pvpfriend"))ON.put(id,pvp);
      if(full || stream){ON.put("hud_clock",true);ON.put("hud_speed",true);}
      if(stream)ON.put("streamer",true);
      ON.put("targetmodel",full);ON.put("islandstats",full||pvp);
      ON.put("island",true);
      setSettingQuiet("hud_armor","orientation",pvp?0:1);
      HUD_POS.clear();HUD_SCALE.clear();
      save();
   }
   public static int budget(int full) {
      if(full<=0)return 0;
      if(get("fpsbudget"))full=Math.max(1,full*setting("fpsbudget","count")/100);
      full=FieldKit.budget(full);
      if (!get("optimize")) return full;
      return Math.min(full,Math.max(8,full*setting("optimize","budget")/100));
   }

   static final Set<String> favorites=new java.util.HashSet<>();
   static void favorite(String id) {
      if (!favorites.add(id)) favorites.remove(id);
      save();
   }

   private static final JsonObject[] outfits=new JsonObject[3];
   static boolean hasOutfit(int slot) { return outfits[slot]!=null; }

   static void outfit(int slot,boolean store) {
      JsonObject set=store?new JsonObject():outfits[slot];
      if (set==null) return;
      for (String id:List.of("cosmetics","wings","collectionfx","capedesign")) {
         if ((id.equals("wings")||id.equals("capedesign")) && store) set.addProperty(id,saved(id));
         else if ((id.equals("wings")||id.equals("capedesign")) && set.has(id)) ON.put(id,set.get(id).getAsBoolean());
         for (Setting option:SETTINGS.get(id)) {
            String key=id+"."+option.key();
            if (store) set.addProperty(key,setting(id,option.key()));
            else setSettingQuiet(id,option.key(),set.has(key)?set.get(key).getAsInt():option.def());
         }
      }
      if (store) outfits[slot]=set;
      save();
   }

   public static int setting(String feature, String key) {
      List<Config.Setting> list = SETTINGS.get(feature);
      if (list == null) {
         return 0;
      } else {
         for (Config.Setting s : list) {
            if (s.key().equals(key)) {
               int v = VAL.getOrDefault(feature + "." + key, s.def());
               if (s.choices() != null) {
                  return Math.max(0, Math.min(s.choices().length - 1, v));
               }

               return Math.max(s.min(), Math.min(s.max(), v));
            }
         }

         return 0;
      }
   }

   public static void setSettingQuiet(String feature, String key, int v) {
      VAL.put(feature + "." + key, v);
   }

   public static void setSetting(String feature, String key, int v) {
      setSettingQuiet(feature, key, v);
      save();
   }

   // Keep the two palette anchors stable for effects and saved color choices.
   public static int accent() {
      return theme == CUSTOM ? customA : THEME_COLORS[theme];
   }

   public static int accent2() {
      return theme == CUSTOM ? customB : THEME_COLORS2[theme];
   }

   static double themePhase() {
      return (System.nanoTime() % 6400000000L) * (Math.PI * 2 / 6400000000.0);
   }

   static int gradient(int a,int m,int b,float f){
      return m==0?Ui.lerp(a,b,f):f<.5F?Ui.lerp(a,m,2*f):Ui.lerp(m,b,2*f-1);
   }
   static int themeColor(int index, double phase) {
      float blend = .5F - .5F * (float)Math.cos(phase);
      if(index==CUSTOM)return Spectrum.sample(Spectrum.active,blend);
      return Ui.lerp(THEME_COLORS[index], THEME_COLORS2[index], blend);
   }

   public static int uiAccent() {
      return themeColor(theme, themePhase());
   }

   public static int uiAccent2() {
      return themeColor(theme, themePhase() + Math.PI);
   }

   public static int theme() {
      return theme;
   }

   static void previewTheme(int t){theme=t;}
   public static void setTheme(int t) {
      theme = Math.max(0, Math.min(CUSTOM, t));
      save();
   }

   public static Path file() {
      return Storage.FILE;
   }

   public static void load() {
      try {
         if (!Files.exists(file())) {
            return;
         }

         apply(read(file()));
         try { BetaSystem.checkpoint(snapshot()); } catch (java.io.IOException ignored) { /* Read-only storage. */ }
      } catch (Exception invalid) {
         BetaSystem.recover();
      }
   }

   static JsonObject read(Path path) throws java.io.IOException {
      if (Files.size(path)>1048576) throw new java.io.IOException("Config too large");
      JsonObject o = new Gson().fromJson(Files.readString(path),JsonObject.class);
      if (o==null || (!o.has("theme") && !o.has("hud_armor"))) throw new java.io.IOException("Unknown config");
      return o;
   }

   static void apply(JsonObject o) {
      Map<String,Boolean> flags = new HashMap<>();
      Map<String,Integer> values = new HashMap<>();
      if(o.has("liquidarmor") && !o.has("auroraarmor")){
         o=o.deepCopy();
         o.add("auroraarmor",o.get("liquidarmor"));
         for(Setting setting:SETTINGS.get("auroraarmor")){
            String old="s_liquidarmor."+setting.key(), key="s_auroraarmor."+setting.key();
            if(o.has(old)&&!o.has(key))o.add(key,o.get(old));
         }
      }
      if(o.has("s_blockoutline.pattern")&&!o.has("s_blockoutline.mode")){
         int i=Math.clamp(o.get("s_blockoutline.pattern").getAsInt(),0,5);
         int fill=o.has("s_blockoutline.fill")?o.get("s_blockoutline.fill").getAsInt():1;
         values.put("blockoutline.mode",new int[]{12,3,13,14,15,2}[i]);
         values.put("blockoutline.full",fill==2?1:0);
         values.put("blockoutline.opacity",fill==2?100:25);
      }
      Map<String,double[]> positions = new HashMap<>();
      Map<String,Float> scales = new HashMap<>();

      for (String[] f : FEATURES) {
         if (o.has(f[1])) {
            if (!o.get(f[1]).isJsonPrimitive() || !o.getAsJsonPrimitive(f[1]).isBoolean())
               throw new IllegalArgumentException("Invalid module flag");
            flags.put(f[1], o.get(f[1]).getAsBoolean());
         }
      }

      for (Entry<String, List<Config.Setting>> e : SETTINGS.entrySet()) {
         for (Config.Setting s : e.getValue()) {
            String k = "s_" + e.getKey() + "." + s.key();
            if (o.has(k)) {
               values.put(e.getKey() + "." + s.key(), o.get(k).getAsInt());
            }
         }
      }


      for (Entry<String, JsonElement> en : o.entrySet()) {
         if (en.getKey().startsWith("scale.")) {
            scales.put(en.getKey().substring(6), (float)en.getValue().getAsDouble());
         }
      }

      for (Entry<String, JsonElement> enx : o.entrySet()) {
         String k = enx.getKey();
         if (k.startsWith("pos.") && k.endsWith(".x")) {
            String id = k.substring(4, k.length() - 2);
            String ky = "pos." + id + ".y";
            if (o.has(ky)) {
               positions.put(id, new double[]{enx.getValue().getAsDouble(), o.get(ky).getAsDouble()});
            }
         }
      }

      int first = o.has("customA") ? o.get("customA").getAsInt() | 0xFF000000 : 0xFF9768FF;
      int second = o.has("customB") ? o.get("customB").getAsInt() | 0xFF000000 : 0xFF4ADDEC;
      int selected = o.has("theme") ? Math.clamp(o.get("theme").getAsInt(),0,CUSTOM) : 6;
      if (scales.values().stream().anyMatch(v -> !Float.isFinite(v) || v<=0)
         || positions.values().stream().anyMatch(v -> !Double.isFinite(v[0]) || !Double.isFinite(v[1])))
         throw new IllegalArgumentException("Invalid HUD geometry");
      Set<String> stars=new java.util.HashSet<>();
      for (String[] f:FEATURES) if (o.has("fav."+f[1]) && o.get("fav."+f[1]).getAsBoolean()) stars.add(f[1]);
      JsonObject[] next=new JsonObject[3];
      for (int i=0;i<3;i++) if (o.has("outfit"+i)) {
         JsonObject set=o.getAsJsonObject("outfit"+i);
         for (var entry:set.entrySet()) {
            if (!entry.getValue().isJsonPrimitive()) throw new IllegalArgumentException("Invalid outfit");
            if (entry.getKey().contains(".")) entry.getValue().getAsInt();
         }
         next[i]=set;
      }
      if(o.has("lanterns") && o.get("lanterns").getAsBoolean())flags.put("skylanterns",true);
      // Preserve the current kill style and any additional legacy overlays.
      String[] legacy={"realitybreak","timefracture","soulstealer","origami"};
      for(int i=0;i<legacy.length;i++){
         String id=legacy[i];
         if(!o.has(id) || !o.get(id).getAsBoolean())continue;
         if(!flags.getOrDefault("killfx",DEFAULT_ON.contains("killfx"))){
            flags.put("killfx",true);
            values.put("killfx.style",9+i);
         }else values.put("killfx."+id,1);
         if(o.has("fav."+id) && o.get("fav."+id).getAsBoolean())stars.add("killfx");
      }
      // Old builds had separate Halo and Cosmetics modules. Keep the original hat slot.
      if(o.has("halo") && o.get("halo").getAsBoolean())values.put("cosmetics.hat",3);
      if(o.has("s_halo.color"))values.put("cosmetics.haloColor",o.get("s_halo.color").getAsInt());
      if(o.has("cosmetics") && !o.get("cosmetics").getAsBoolean() && !o.has("s_cosmetics.wear")){
         for(String key:List.of("mask","pet","sword","cape","hat"))values.put("cosmetics."+key,0);
         if(o.has("halo") && o.get("halo").getAsBoolean())values.put("cosmetics.hat",3);
      }
      if(o.has("collectionfx") && !o.get("collectionfx").getAsBoolean())
         for(String slot:CollectionFX.keys)values.put("collectionfx."+slot,0);
      System.arraycopy(next,0,outfits,0,3);
      favorites.clear();
      favorites.addAll(stars);
      ON.clear();
      ON.putAll(flags);
      VAL.clear();
      VAL.putAll(values);
      if(!o.has("vesperWallpaper")){
         if(VAL.getOrDefault("mainmenu.wall",0)==2 || ON.getOrDefault("universe",false))VAL.put("mainmenu.wall",0);
         ON.put("universe",false);
      }
      HUD_POS.clear();
      HUD_POS.putAll(positions);
      inks.clear();
      for(var e:o.entrySet()) if(e.getKey().startsWith("ink.") && e.getValue().isJsonPrimitive() && e.getValue().getAsJsonPrimitive().isNumber())
         inks.put(e.getKey().substring(4),Math.clamp(e.getValue().getAsInt(),0,6));
      for(int i=0;i<6;i++) if(o.has("gradient"+i) && o.get("gradient"+i).isJsonPrimitive() && o.get("gradient"+i).getAsJsonPrimitive().isNumber()) gradients[i]=o.get("gradient"+i).getAsInt()|0xff000000;
      HUD_SCALE.clear();
      HUD_SCALE.putAll(scales);
      customMid=o.has("customMid") && o.get("customMid").isJsonPrimitive() && o.get("customMid").getAsJsonPrimitive().isNumber()?o.get("customMid").getAsInt():0;
      Spectrum.apply(Spectrum.read(o,"stop",customMid==0?new int[]{first,second}:new int[]{first,customMid,second}));
      for(int i=0;i<3;i++)Spectrum.slots[i]=Spectrum.read(o,"slot"+i+"_",null);
      theme=selected;
   }

   static JsonObject snapshot() {
      JsonObject o = new JsonObject();

      for (String[] f : FEATURES) {
         o.addProperty(f[1], saved(f[1]));
      }

      for (Entry<String, List<Config.Setting>> e : SETTINGS.entrySet()) {
         for (Config.Setting s : e.getValue()) {
            o.addProperty("s_" + e.getKey() + "." + s.key(), setting(e.getKey(), s.key()));
         }
      }

      for(int i=0;i<3;i++) if(outfits[i]!=null) o.add("outfit"+i,outfits[i]);
      for (String id:favorites) o.addProperty("fav."+id,true);
      o.addProperty("vesperWallpaper",true);
      o.addProperty("theme", FrostDesk.globalTheme(theme));
      inks.forEach((id,n)->o.addProperty("ink."+id,n));
      for(int i=0;i<6;i++) o.addProperty("gradient"+i,gradients[i]);
      Spectrum.write(o,"stop",Spectrum.active);
      for(int i=0;i<3;i++)Spectrum.write(o,"slot"+i+"_",Spectrum.slots[i]);
      o.addProperty("customA", customA);o.addProperty("customMid",customMid);
      o.addProperty("customB", customB);

      for (Entry<String, Float> e : HUD_SCALE.entrySet()) {
         o.addProperty("scale." + e.getKey(), e.getValue());
      }

      for (Entry<String, double[]> e : HUD_POS.entrySet()) {
         o.addProperty("pos." + e.getKey() + ".x", e.getValue()[0]);
         o.addProperty("pos." + e.getKey() + ".y", e.getValue()[1]);
      }

      return o;
   }

   public static void save() {
      try {
         var next=snapshot();BetaSystem.write(file(),next.toString());ConfigHistory.remember(next);
         try { BetaSystem.checkpoint(next); } catch (java.io.IOException ignored) { /* Primary config already saved. */ }
      } catch (java.io.IOException error) {
         Hud.notice("Cannot save Quarry settings");
      }
   }

   @Environment(EnvType.CLIENT)
   public static record Setting(String key, String label, String[] choices, int min, int max, int def) {
   }
}
