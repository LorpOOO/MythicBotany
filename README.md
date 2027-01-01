# MythicBotany для NeoForge 1.21.1

Неофіційний порт [MythicBotany](https://github.com/noeppi-noeppi/MythicBotany) від noeppi_noeppi, зібраний під нашу збірку Botania.

За основу взято [порт derrrene](https://github.com/derrrene/MythicBotany-1.21.1) на Botania Revived. Що змінено відносно нього:

- перехід на API, предмети й теги нашої Botania (458);
- виправлено генерацію світу Альвгейму та рецепти рунічного вівтаря, які не завантажувалися;
- квіти, мана-наситник і пілон сплять, доки не станеться потрібна подія (`WakeHandler`);
- розділ у лексиконі перенесено до `lexica_botania`;
- додано українську локалізацію;
- альвсталеве спорядження можна зачаровувати.

## Збірка

Спершу опублікуйте нашу Botania в локальний Maven (у теці Botania):

```bash
./gradlew :NeoForge:publishToMavenLocal
```

Потім у цій теці:

```bash
./gradlew build
./gradlew runClient
./gradlew runGameTestServer
```

`runClient` використовує теку гри з `pack_dir` у `gradle.properties` і додає ExtraBotany, якщо її зібрано поруч.

## Ліцензія

Apache License 2.0, див. [LICENSE](LICENSE). Автори оригіналу не причетні до цього порту; не повідомляйте їм про його помилки.
