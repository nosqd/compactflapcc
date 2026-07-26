# Compact Flap Bearing 1.0.4.1: reverse-engineering notes

Цель документа — дать минимальный, но достаточный контракт для отдельного
аддона CC:Tweaked. Здесь рассматривается только обычный Compact Flap Bearing,
не analog- и не swivel-варианты.

## Исходные данные

- Minecraft: `1.21.1`
- loader: NeoForge `21.1.219+`
- Compact Flap: `1.0.4.1` (в метаданных самого JAR указана версия `1.0.4`)
- Create: `6.0.9+`; унаследованное поведение проверено по `6.0.10-280`
- JAR: `compactflap-neoforge-1.21.1-1.0.4.1.jar`
- SHA-256 JAR:
  `69e9be30cfb28b7a24b0c31c0e2ae270989405cc646eef94351bbc0968e81a32`
- Декомпилятор: Vineflower `1.12.0`

Декомпиляция критичных методов сверена с выводом `javap -p -c`.

Вложенный `LICENSE.md` разделяет лицензирование: код указан как MIT, а
ресурсы в перечисленных `assets`-каталогах — All Rights Reserved. Для
отдельного peripheral-мода копировать модели, текстуры и прочие ассеты
Compact Flap не требуется.

## BlockEntity

Registry ID блока и BlockEntity совпадает:

```text
compactflap:compact_flap_bearing
```

Полное имя класса:

```java
dev.qwxon.compactflap.content.blocks.compact_flap_bearing.CompactFlapBearingBlockEntity
```

Иерархия:

```text
CompactFlapBearingBlockEntity
  -> MechanicalBearingBlockEntity (Create)
  -> GeneratingKineticBlockEntity
  -> KineticBlockEntity
  -> SmartBlockEntity
```

Важные члены класса:

```java
public ScrollValueBehaviour angleInput;
protected int leftSignal;
protected int rightSignal;

public void scheduleAssembly();
public void onRedstoneChanged();
public boolean isRunning();              // унаследован
public float getInterpolatedAngle(float); // унаследован
public void setAngle(float);              // унаследован, использовать не надо
```

Тип BlockEntity доступен через:

```java
CompactFlapBlockEntityTypes.COMPACT_FLAP_BEARING.get()
```

## Как задаётся угол

При создании BlockEntity поведение угла регистрируется так:

```java
behaviours.add(angleInput =
    new CompactFlapAngleValueBehaviour(this).between(1, 180));
angleInput.setValue(90);
```

Следовательно:

- настраиваемое значение — `bearing.angleInput.getValue()`;
- штатный setter — `bearing.angleInput.setValue(degrees)`;
- допустимый диапазон — `1..180`;
- значение по умолчанию — `90`;
- `setValue()` зажимает аргумент в диапазон, то есть `0` станет `1`, а `200`
  станет `180`;
- если итоговое значение не изменилось, setter сразу возвращается;
- при изменении setter сам вызывает `setChanged()` и `sendData()`.

Корректный серверный код:

```java
CompactFlapBearingBlockEntity bearing = ...;
bearing.angleInput.setValue(requestedDegrees);
int storedDegrees = bearing.angleInput.getValue();
```

Дополнительные `bearing.setChanged()` и `bearing.sendData()` не нужны.
Вызов должен выполняться на server/main thread. Для метода CC:Tweaked это
проще всего обеспечить аннотацией `@LuaFunction(mainThread = true)`.

Не следует использовать унаследованный `bearing.setAngle(float)`. Он напрямую
перезаписывает текущий физический угол механизма, не меняет лимит
`angleInput`, не вызывает сохранение и не синхронизирует состояние. Это не API
настройки flap bearing.

### Что произойдёт после `angleInput.setValue()`

У `angleInput` не установлен пользовательский callback. Поэтому setter только
сохраняет и синхронизирует новый лимит:

- если bearing уже собран и работает, новая цель начнёт применяться на
  следующем tick;
- setter сам по себе не собирает остановленный bearing;
- `scheduleAssembly()` повторяет действие пустой рукой по блоку: выставляет
  `assembleNextTick = true`;
- для метода с семантикой «только настроить угол» вызывать
  `scheduleAssembly()` не следует.

Если компьютеру также нужен запуск, лучше сделать отдельный Lua-метод
`assemble()`, а не прятать запуск внутри `setAngle()`.

## Как вычисляется реальная цель

Каждый server tick BlockEntity считывает два redstone-входа. Названия
`leftSignal` и `rightSignal` относятся к сторонам, вычисляемым самим блоком с
учётом `FACING`, `axis_along_first` и render tuning.

Для каждой стороны берётся максимум из:

```text
level.getSignal
level.getDirectSignal
sourceState.getSignal
sourceState.getDirectSignal
```

Направление выбирается сравнением силы сигналов:

```java
int directionModifier;
if (leftSignal == rightSignal)
    directionModifier = 0;
else if (leftSignal > rightSignal)
    directionModifier = 1;
else
    directionModifier = -1;

float targetAngle = directionModifier == 0
    ? 0.0f
    : angleInput.getValue() * directionModifier;
```

Итоговая таблица:

| Redstone | Целевой угол |
|---|---:|
| левый сильнее правого | `+angleInput` |
| правый сильнее левого | `-angleInput` |
| сигналы равны, включая оба `0` | `0°` |

Сила сигнала не масштабирует угол. Например, `15` против `14` даёт полный
положительный угол, а `1` против `15` — полный отрицательный. Два одинаковых
ненулевых сигнала закрывают flap в `0°`.

### Движение к цели

`getAngularSpeed()` берёт базовый угловой шаг Create, но использует только его
абсолютную величину:

```java
float difference = AngleHelper.getShortestAngleDiff(currentAngle, targetAngle);

if (Math.abs(difference) < 0.5f)
    return 0;

float step = Math.abs(baseAngularSpeed) * Math.signum(difference);
return Math.abs(step) > Math.abs(difference) ? difference : step;
```

Таким образом:

- направление вращения кинетической сети не выбирает сторону открытия;
  сторону определяют redstone-входы;
- скорость кинетической сети определяет скорость движения;
- используется кратчайшая угловая разница;
- имеется dead zone `0.5°`;
- последний шаг ограничивается остатком, поэтому цель не перелетается.

При изменении redstone bearing планирует сборку/пересборку, если кинетическая
скорость не равна нулю и цель ненулевая либо bearing уже работает:

```java
if (getSpeed() != 0 && (getTargetAngle() != 0 || isRunning()))
    assembleNextTick = true;
```

## Сохранение и синхронизация

Значения пишутся непосредственно в корневой CompoundTag BlockEntity:

| NBT key | Тип | Значение |
|---|---|---|
| `ScrollValue` | int | настроенный лимит `angleInput` |
| `LeftSignal` | int | последняя сила левого входа |
| `RightSignal` | int | последняя сила правого входа |
| `Angle` | float | текущий физический угол Create |
| `Running` | boolean | собран ли bearing |

`ScrollValueBehaviour.read()` загружает `ScrollValue` напрямую, без clamp.
При нормальной игре это безопасно, потому что UI и `setValue()` соблюдают
диапазон. Периферии не нужно читать или изменять NBT вручную: прямое изменение
NBT обойдёт normal dirty/sync lifecycle.

## Минимальный CC:Tweaked peripheral

Это каркас API, а не полный мод. Он намеренно использует публичные классы
Compact Flap напрямую. В Gradle JAR Compact Flap должен быть compile/runtime
dependency, а в `neoforge.mods.toml` зависимости `compactflap` и
`computercraft` должны быть обязательными.

```java
package your.mod.compat;

import dan200.computercraft.api.lua.LuaFunction;
import dan200.computercraft.api.peripheral.IPeripheral;
import dev.qwxon.compactflap.content.blocks.compact_flap_bearing
    .CompactFlapBearingBlockEntity;
import org.jetbrains.annotations.Nullable;

public final class CompactFlapPeripheral implements IPeripheral {
    private final CompactFlapBearingBlockEntity bearing;

    public CompactFlapPeripheral(CompactFlapBearingBlockEntity bearing) {
        this.bearing = bearing;
    }

    @Override
    public String getType() {
        return "compact_flap_bearing";
    }

    @Override
    public Object getTarget() {
        return bearing;
    }

    @LuaFunction(mainThread = true)
    public int getAngle() {
        return bearing.angleInput.getValue();
    }

    @LuaFunction(mainThread = true)
    public int setAngle(int degrees) {
        bearing.angleInput.setValue(degrees);
        return bearing.angleInput.getValue();
    }

    @LuaFunction(mainThread = true)
    public double getCurrentAngle() {
        // partialTicks=0 возвращает сохранённый физический angle на сервере.
        return bearing.getInterpolatedAngle(0.0f);
    }

    @LuaFunction(mainThread = true)
    public boolean isRunning() {
        return bearing.isRunning();
    }

    @LuaFunction(mainThread = true)
    public void assemble() {
        bearing.scheduleAssembly();
    }

    @Override
    public boolean equals(@Nullable IPeripheral other) {
        return other instanceof CompactFlapPeripheral peripheral
            && peripheral.bearing == bearing;
    }
}
```

Регистрация capability для NeoForge 1.21.1:

```java
package your.mod.compat;

import dan200.computercraft.api.peripheral.PeripheralCapability;
import dev.qwxon.compactflap.index.CompactFlapBlockEntityTypes;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

@EventBusSubscriber(modid = YourMod.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class CompactFlapCapabilities {
    private CompactFlapCapabilities() {}

    @SubscribeEvent
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(
            PeripheralCapability.get(),
            CompactFlapBlockEntityTypes.COMPACT_FLAP_BEARING.get(),
            (bearing, side) -> new CompactFlapPeripheral(bearing)
        );
    }
}
```

Пример Lua:

```lua
local flap = peripheral.find("compact_flap_bearing")
assert(flap, "compact flap bearing not found")

print("configured:", flap.getAngle())
print("actual:", flap.getCurrentAngle())

-- Будет сохранено 135.
print("new configured:", flap.setAngle(135))
```

## Рекомендуемый публичный API

Минимальный полезный набор:

```text
getAngle()        -> configured degrees (1..180)
setAngle(degrees) -> stored/clamped degrees
getCurrentAngle() -> actual signed physical angle
isRunning()       -> assembly state
assemble()        -> request assembly on next tick
```

Не стоит называть `setAngle()` методом мгновенной установки физического угла:
он меняет целевой лимит. Реальная signed target зависит от redstone и может
быть `-angle`, `0` или `+angle`.
