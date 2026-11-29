# GameStageManager 编写建议

## 1. 模型

`stages` 用 `NavigableMap<Integer, IStageRunner>`，key 是 stage 的**身份**，不是数组下标。

- 第一个 stage：`firstEntry()`
- 下一个 stage：`higherEntry(currentStageId)`
- 没有更大的 key：整局结束
- 中间缺号是合法的，会直接跳到下一个更大的 id
- 不要用 `ceilingEntry`，它会返回当前 id，导致原地打转
- 不要用 `HashMap`，它没有顺序
- 不要用 `currentStageId + 1`，那要求 key 从 0 开始连续

## 2. 字段

```java
private final NavigableMap<Integer, IStageRunner> stages;

private Integer currentStageId;      // null = 还没进入
private IStageRunner currentStage;
private boolean finished;
private boolean busy;                // 所有会触发回调的操作都要占用
private boolean acceptingRequests;   // 只有 tick 期间允许排队

private Integer pendingJumpId;
private boolean pendingAbort;
```

`busy` 和 `acceptingRequests` 分开的原因是：

- `busy` 防止任何重入；
- `acceptingRequests` 只允许在 `tick` 的回调里排队 `jumpTo` / `abort`；
- 在 `abort` / `reset` / `jumpTo` 的 `onEnd`、`reset` 回调里再调用 manager，直接抛异常。

## 3. 构造

```java
public GameStageManager(@NotNull Map<Integer, ? extends IStageRunner> stages) {
    Objects.requireNonNull(stages, "stages");
    if (stages.isEmpty()) {
        throw new IllegalArgumentException("no stages");
    }

    TreeMap<Integer, IStageRunner> copy = new TreeMap<>();
    for (Map.Entry<Integer, ? extends IStageRunner> entry : stages.entrySet()) {
        Integer id = Objects.requireNonNull(entry.getKey(), "stage id");
        if (id < 0) {
            throw new IllegalArgumentException("negative stage id: " + id);
        }
        copy.put(id, Objects.requireNonNull(entry.getValue(), "stage " + id));
    }
    this.stages = Collections.unmodifiableNavigableMap(copy);
}
```

规则：

- 用 `TreeMap`，顺序按整数自然序，不依赖调用方传入 Map 的顺序。
- 空 map 直接拒绝。没有 stage 的游戏是配置错误，不是“立即结束”。
- id 建议非负；不需要的话可以去掉这个检查。
- 值不能为 null。
- 构造后不再增删。模块要注册 stage，就在构造 manager 之前完成。
- 同一个 `IStageRunner` 实例不要注册到两个 id，否则 `reset` 一个会影响另一个。需要防的话，用 `IdentityHashMap` 做一次去重校验。

## 4. 核心循环

```java
public boolean tick(AbstractGame game) {
    if (finished) return false;
    if (busy) throw new IllegalStateException("reentrant tick");

    busy = true;
    acceptingRequests = true;
    boolean running;
    try {
        running = doTick(game);
    } catch (RuntimeException e) {
        finished = true;
        throw e;
    } finally {
        acceptingRequests = false;
        busy = false;
    }

    try {
        applyPending(game);
    } catch (RuntimeException e) {
        finished = true;
        throw e;
    }
    return running && !finished;
}

private boolean doTick(AbstractGame game) {
    if (currentStage == null && !enterNextStage(null, game)) {
        return false;
    }

    boolean done;
    try {
        done = currentStage.tick(game);
    } catch (RuntimeException e) {
        abortCurrent(game, e);
        throw e;
    }

    if (!done) {
        return true;
    }

    if (pendingAbort || pendingJumpId != null) {
        return true;
    }

    Integer previous = currentStageId;
    currentStage = null;
    currentStageId = null;
    if (!enterNextStage(previous, game)) {
        return false;
    }

    try {
        currentStage.tick(game);
    } catch (RuntimeException e) {
        abortCurrent(game, e);
        throw e;
    }
    return true;
}
```

`tick` 的返回值含义是：

- `true`：时间轴还没结束
- `false`：已经走完或被中止

注意这和 `IStageRunner.tick` 相反：`IStageRunner.tick` 返回 `true` 表示“这个 stage 结束了”。不要照搬。

推进时机：

- 第一次 `tick` 才进入第一个 stage，构造时不 `reset`。
- 当前 stage 完成后，同一 tick 进入下一个，并调一次 `tick` 让新 stage 的 `onStart` 生效。
- 这次 `tick` 的返回值忽略，防止一个 tick 连跳多个 stage。
- 如果回调里已经请求 `abort` / `jumpTo`，不要先进入下一个，交给 `applyPending`。

## 5. 进入下一个 stage

```java
private boolean enterNextStage(Integer afterId, AbstractGame game) {
    Map.Entry<Integer, IStageRunner> next =
            afterId == null ? stages.firstEntry() : stages.higherEntry(afterId);

    if (next == null) {
        currentStage = null;
        currentStageId = null;
        finished = true;
        return false;
    }

    IStageRunner stage = next.getValue();
    stage.reset();
    currentStageId = next.getKey();
    currentStage = stage;
    return true;
}
```

`afterId` 作为参数传入，而不是直接读字段，是为了保证 `stage.reset()` 期间：

- `currentStage()` 为 null
- `currentStageId()` 为 null

不会出现“current 为空但 id 还是上一个”的中间态。

`stage.reset()` 失败时不要推进 `currentStageId`；异常向上抛，由 `tick` 把 `finished` 置为 true。

## 6. 跳转

```java
public void jumpTo(int stageId, AbstractGame game) {
    if (!stages.containsKey(stageId)) {
        throw new IllegalArgumentException("unknown stage: " + stageId);
    }
    if (busy) {
        if (acceptingRequests) {
            pendingJumpId = stageId;
            return;
        }
        throw new IllegalStateException("reentrant jumpTo");
    }

    busy = true;
    try {
        doJump(stageId, game);
    } finally {
        busy = false;
    }
}

private void doJump(int stageId, AbstractGame game) {
    IStageRunner next = stages.get(stageId);
    if (next == null) {
        throw new IllegalArgumentException("unknown stage: " + stageId);
    }

    IStageRunner old = currentStage;
    try {
        if (old != null) {
            old.abort(game);
        }
        currentStage = null;
        currentStageId = null;
        next.reset();
    } catch (RuntimeException e) {
        currentStage = null;
        currentStageId = null;
        finished = true;
        throw e;
    }

    currentStageId = stageId;
    currentStage = next;
    finished = false;
}
```

行为：

- 向前跳：中间 stage 不执行，之后也不会自动补上。
- 向后跳：目标 stage 会 `reset()` 后重跑，从它开始继续往后走。
- 跳到当前 stage：先 `abort` 再 `reset`，等于重开当前 stage。
- 跳转失败：manager 进入 `finished = true`，不会停在半跳转状态。
- 跳转后不立即 `tick` 目标 stage；下一次 `tick` 才 `onStart`。这和正常推进“同一 tick 进下一个”不同，是刻意简化。
- 自然结束或被中止后调用 `jumpTo` 会重新激活 manager；如果不想要这个行为，在 `jumpTo` 开头加 `if (finished) throw ...`。

## 7. 中止

```java
public void abort(AbstractGame game) {
    if (finished) return;
    if (busy) {
        if (acceptingRequests) {
            pendingAbort = true;
            return;
        }
        throw new IllegalStateException("reentrant abort");
    }

    busy = true;
    try {
        finished = true;
        IStageRunner stage = currentStage;
        try {
            if (stage != null) stage.abort(game);
        } finally {
            currentStage = null;
            currentStageId = null;
        }
    } finally {
        busy = false;
    }
}
```

- 只 abort 当前 stage；没开始的 stage 不需要 `onEnd`。
- 已结束直接返回，幂等。
- 回调里调用会排队；`onEnd` 里再调用会抛异常，因为此时 `acceptingRequests = false`。
- `stage.abort` 抛异常时，`currentStage` / `currentStageId` 仍然会被清空，`finished` 保持 true。

## 8. 重置

```java
public void reset() {
    if (busy) throw new IllegalStateException("reentrant reset");
    if (currentStage != null) throw new IllegalStateException("abort(game) before reset()");

    busy = true;
    try {
        finished = true;
        pendingJumpId = null;
        pendingAbort = false;
        for (IStageRunner stage : stages.values()) {
            stage.reset();
        }
        currentStage = null;
        currentStageId = null;
        finished = false;
    } finally {
        busy = false;
    }
}
```

- 只允许在没有 current 时调用：开局前、自然结束后、`abort` 之后。
- 中途重开请用 `jumpTo`。
- `finished = true` 放在重置开始，失败时 manager 不会带病继续跑。
- 重置失败时 `finished` 保持 true，可以再次调用 `reset` 重试。
- `IStageRunner.reset()` 必须能安全地作用于从未启动过的 stage。

## 9. 排队请求

```java
private void applyPending(AbstractGame game) {
    Integer target = pendingJumpId;
    pendingJumpId = null;

    if (pendingAbort) {
        pendingAbort = false;
        abort(game);
        return;
    }
    if (target != null) {
        jumpTo(target, game);
    }
}
```

- `applyPending` 在 `busy = false` 之后执行，所以它调用的 `abort` / `jumpTo` 会真正执行。
- `tick` 抛异常时不执行 `applyPending`，排队的请求随整局一起丢弃。
- 同一 tick 里 `abort` 和 `jump` 同时存在：`abort` 赢。
- 同一 tick 多次 `jumpTo`：最后一次赢。

## 10. 异常清理

```java
private void abortCurrent(AbstractGame game, RuntimeException failure) {
    IStageRunner stage = currentStage;
    try {
        if (stage != null) stage.abort(game);
    } catch (RuntimeException cleanup) {
        failure.addSuppressed(cleanup);
    } finally {
        currentStage = null;
        currentStageId = null;
    }
}
```

当前 stage 的 `tick` 抛异常时：

1. `abortCurrent` 清理当前 stage；
2. 异常原样向上抛；
3. `tick` 的 catch 把 `finished` 置为 true。

不要把异常吞掉，也不要让 manager 在异常后继续推进。

## 11. 边界

- 第一个 stage 是 `firstEntry()`，不要求 id 为 0。
- 最后一个 stage 是最大 key；它结束后 `higherEntry` 为 null，整局结束。
- 中间缺号会跳过，不会提前结束。
- 空 map、负 id、null 值在构造时拒绝。
- `stages` 不可变，运行中不能增删。
- 单线程使用，只在 Bukkit 主线程调用。
- `currentStage == null` 时 `currentStageId` 也必须为 null。
- `abort` 只处理当前 stage；已完成 stage 的 `onEnd` 不会重复调用。
- `reset` 会重置所有 stage，包括从未启动过的。
- 同一个 `IStageRunner` 不要注册到两个 id。

## 12. 测试清单

1. `{10, 20, 30}`：第一次进入 10，顺序 10 → 20 → 30。
2. `{0, 2}`：0 结束后进入 2，不能提前结束。
3. `{5}`：第一个 stage 是 5，不是 0。
4. 最后一个 stage 结束后：`tick` 返回 false，`isFinished` 为 true。
5. 当前 id 为 10 时，下一个必须是 20，不能又是 10。
6. 向前跳 10 → 30：20 的 `onStart` 不被调用。
7. 向后跳 30 → 10：10 的 `onStart` 再次被调用。
8. 回调里 `jumpTo`：当前 tick 正常结束，下一次 tick 才进入目标。
9. 回调里 `abort`：当前 stage 收到 `onEnd`，`tick` 返回 false。
10. stage 抛异常：当前 stage 被 abort，异常原样抛出，`isFinished` 为 true。
11. 回调里调 `tick`：抛 `IllegalStateException`。
12. 空 map、负 id、null 值：构造时抛异常。
13. `stages().put(...)`：抛 `UnsupportedOperationException`。

## 13. 参考实现

```java
package com.hydrokarbs.game.stage;

import com.hydrokarbs.game.AbstractGame;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.Map;
import java.util.NavigableMap;
import java.util.Objects;
import java.util.TreeMap;

public final class GameStageManager {

    private final NavigableMap<Integer, IStageRunner> stages;

    private Integer currentStageId;
    private IStageRunner currentStage;
    private boolean finished;
    private boolean busy;
    private boolean acceptingRequests;

    private Integer pendingJumpId;
    private boolean pendingAbort;

    public GameStageManager(@NotNull Map<Integer, ? extends IStageRunner> stages) {
        Objects.requireNonNull(stages, "stages");
        if (stages.isEmpty()) {
            throw new IllegalArgumentException("no stages");
        }

        TreeMap<Integer, IStageRunner> copy = new TreeMap<>();
        for (Map.Entry<Integer, ? extends IStageRunner> entry : stages.entrySet()) {
            Integer id = Objects.requireNonNull(entry.getKey(), "stage id");
            if (id < 0) {
                throw new IllegalArgumentException("negative stage id: " + id);
            }
            copy.put(id, Objects.requireNonNull(entry.getValue(), "stage " + id));
        }
        this.stages = Collections.unmodifiableNavigableMap(copy);
    }

    public boolean tick(AbstractGame game) {
        if (finished) return false;
        if (busy) throw new IllegalStateException("reentrant tick");

        busy = true;
        acceptingRequests = true;
        boolean running;
        try {
            running = doTick(game);
        } catch (RuntimeException e) {
            finished = true;
            throw e;
        } finally {
            acceptingRequests = false;
            busy = false;
        }

        try {
            applyPending(game);
        } catch (RuntimeException e) {
            finished = true;
            throw e;
        }
        return running && !finished;
    }

    private boolean doTick(AbstractGame game) {
        if (currentStage == null && !enterNextStage(null, game)) {
            return false;
        }

        boolean done;
        try {
            done = currentStage.tick(game);
        } catch (RuntimeException e) {
            abortCurrent(game, e);
            throw e;
        }

        if (!done) {
            return true;
        }

        if (pendingAbort || pendingJumpId != null) {
            return true;
        }

        Integer previous = currentStageId;
        currentStage = null;
        currentStageId = null;
        if (!enterNextStage(previous, game)) {
            return false;
        }

        try {
            currentStage.tick(game);
        } catch (RuntimeException e) {
            abortCurrent(game, e);
            throw e;
        }
        return true;
    }

    private boolean enterNextStage(Integer afterId, AbstractGame game) {
        Map.Entry<Integer, IStageRunner> next =
                afterId == null ? stages.firstEntry() : stages.higherEntry(afterId);

        if (next == null) {
            currentStage = null;
            currentStageId = null;
            finished = true;
            return false;
        }

        IStageRunner stage = next.getValue();
        stage.reset();
        currentStageId = next.getKey();
        currentStage = stage;
        return true;
    }

    private void abortCurrent(AbstractGame game, RuntimeException failure) {
        IStageRunner stage = currentStage;
        try {
            if (stage != null) stage.abort(game);
        } catch (RuntimeException cleanup) {
            failure.addSuppressed(cleanup);
        } finally {
            currentStage = null;
            currentStageId = null;
        }
    }

    public void abort(AbstractGame game) {
        if (finished) return;
        if (busy) {
            if (acceptingRequests) {
                pendingAbort = true;
                return;
            }
            throw new IllegalStateException("reentrant abort");
        }

        busy = true;
        try {
            finished = true;
            IStageRunner stage = currentStage;
            try {
                if (stage != null) stage.abort(game);
            } finally {
                currentStage = null;
                currentStageId = null;
            }
        } finally {
            busy = false;
        }
    }

    public void reset() {
        if (busy) throw new IllegalStateException("reentrant reset");
        if (currentStage != null) throw new IllegalStateException("abort(game) before reset()");

        busy = true;
        try {
            finished = true;
            pendingJumpId = null;
            pendingAbort = false;
            for (IStageRunner stage : stages.values()) {
                stage.reset();
            }
            currentStage = null;
            currentStageId = null;
            finished = false;
        } finally {
            busy = false;
        }
    }

    public void jumpTo(int stageId, AbstractGame game) {
        if (!stages.containsKey(stageId)) {
            throw new IllegalArgumentException("unknown stage: " + stageId);
        }
        if (busy) {
            if (acceptingRequests) {
                pendingJumpId = stageId;
                return;
            }
            throw new IllegalStateException("reentrant jumpTo");
        }

        busy = true;
        try {
            doJump(stageId, game);
        } finally {
            busy = false;
        }
    }

    private void doJump(int stageId, AbstractGame game) {
        IStageRunner next = stages.get(stageId);
        if (next == null) {
            throw new IllegalArgumentException("unknown stage: " + stageId);
        }

        IStageRunner old = currentStage;
        try {
            if (old != null) {
                old.abort(game);
            }
            currentStage = null;
            currentStageId = null;
            next.reset();
        } catch (RuntimeException e) {
            currentStage = null;
            currentStageId = null;
            finished = true;
            throw e;
        }

        currentStageId = stageId;
        currentStage = next;
        finished = false;
    }

    private void applyPending(AbstractGame game) {
        Integer target = pendingJumpId;
        pendingJumpId = null;

        if (pendingAbort) {
            pendingAbort = false;
            abort(game);
            return;
        }
        if (target != null) {
            jumpTo(target, game);
        }
    }

    public IStageRunner currentStage() {
        return currentStage;
    }

    public Integer currentStageId() {
        return currentStageId;
    }

    public boolean isFinished() {
        return finished;
    }

    public NavigableMap<Integer, IStageRunner> stages() {
        return stages;
    }

    @Override
    public String toString() {
        return "GameStageManager[current=" + currentStageId + ", finished=" + finished + "]";
    }
}
```

## 14. 与当前文件的差异

当前 `GameStageManager.java` 已经有：

- `NavigableMap<Integer, IStageRunner> stages`
- `Integer currentStageId`
- `IStageRunner currentStage`
- `boolean finished`

还需要补：

- `boolean busy`
- `boolean acceptingRequests`
- `Integer pendingJumpId`
- `boolean pendingAbort`
- `tick` / `doTick`
- `enterNextStage`
- `abortCurrent` / `abort`
- `reset`
- `jumpTo` / `doJump`
- `applyPending`
- `currentStage()` / `currentStageId()` / `isFinished()` / `stages()`

另外，当前文件末尾有一个未完成的 `private`，补全时直接删掉或替换成上面的完整实现。
