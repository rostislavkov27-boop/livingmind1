# Авторство и источники идей

Весь код и скин в этом проекте написаны для Living Mind. Код из других проектов не копировался и не подключён.

Открытые проекты, которые смотрели ради общих принципов:
- Baritone (LGPL-3.0), github.com/cabaletta/baritone: важность плавных поворотов.
- mineflayer-pathfinder (MIT), github.com/PrismarineJS/mineflayer-pathfinder: перестраивать путь только при изменениях.
- SmartBrainLib (MPL-2.0), и «мозг» самой игры: отдельно «куда идти» и «куда смотреть».
- Mindcraft, github.com/mindcraft-bots/mindcraft: модели разрешён только ограниченный набор действий.

## 0.4.0
Поиск пути (`brain/PathFinder.java`) написан заново на Java. Идеи взяты из описания mineflayer-pathfinder
(MIT, github.com/PrismarineJS/mineflayer-pathfinder) и Baritone (LGPL-3.0): A* с ценой каждого движения,
копание и установка блоков как часть пути, не вскрывать жидкости, запрещать ломать чужое. Код не копировался.

## 0.5.0
`brain/Sight.java`: выбор видимой грани блока перенесён на Java из mineflayer, lib/plugins/digging.js.

    MIT License. Copyright (c) 2015 Andrew Kelley and PrismarineJS contributors

    Permission is hereby granted, free of charge, to any person obtaining a copy of this software and associated
    documentation files (the "Software"), to deal in the Software without restriction, including without limitation
    the rights to use, copy, modify, merge, publish, distribute, sublicense, and/or sell copies of the Software, and
    to permit persons to whom the Software is furnished to do so, subject to the following conditions: The above
    copyright notice and this permission notice shall be included in all copies or substantial portions of the
    Software. THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND.

Изучены без копирования кода: Baritone (LGPL-3.0: проверка досягаемости лучом), Carpet (MIT: игрок-бот как ServerPlayer).
