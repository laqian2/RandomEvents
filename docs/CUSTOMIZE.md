# 自訂說明

**繁體中文** | [English](CUSTOMIZE.en.md)

改完存檔，打 `/event reload` 就生效。寫錯的那一項會略過，後台會說是哪裡。

## 加一個自己的事件

在 `events` 資料夾新增一個檔案，例如 `mine.yml`：

```yaml
my_dogs:
  name: "一群狗 | A pack of dogs"
  type: walk
  size: road
  weight: 10
  when: [day]
  units: ["dog 3~5"]
  speed: 3
  tell: ["{when}一群狗往{dir}跑了，沒有人在追。 | A pack of dogs ran {dir} {when}. Nobody was chasing them."]
```

打 `/event come my_dogs` 馬上看。

聲音要擺出人，就在 `units` 寫 `模型 數量 大小 at 左右 上下 前後 face 角度`。

| 寫法 | 意思 |
| --- | --- |
| `type` | 種類，看下面 |
| `size` | 多久一次照哪一類算：`big` `road` `small` `sound` `weather`，`later` 是只會接在別的事件後面 |
| `weight` | 同類裡的比重 |
| `when` | `dawn` `day` `dusk` `night`、`clear` `rain` `thunder` `before-rain` `after-rain`、`cave` `cold` `hot`、`nether` `end`。沒寫天氣就是不下雨才有，寫了 `nether` 或 `end` 就只在那個世界 |
| `biomes`、`not-in` | 只在、不在哪些生態域，`*` 代表任何字 |
| `dates` | 現實的日期，`12-24~12-26` |
| `absurd` | 算離譜的 |
| `indoors` | 聲音在屋裡聽不聽得到。沒寫的話，有 `units` 的就聽得到 |
| `poof` | 淡掉時冒什麼粒子，`none` 就不冒 |
| `units` | 出現什麼：`模型 數量 大小` |
| `variants` | 變化，裡面寫到的會蓋過外面的 |
| `then` | 接著發生：`事件 幾天後 機率` |
| `tell`、`see`、`missed` | 別人事後說的、當下說的、沒人看到時說的 |

數字都可以寫成 `3~7`，每次隨機。

## 種類

| type | 是什麼 | 常用的設定 |
| --- | --- | --- |
| `fly` | 從天上經過 | `form`（v、loose、line）`gap` `speed` `height` `aside` `wave` `bend` `lean` |
| `walk` | 在地上經過 | `speed` `gap` `pass`（離人多近）`say` `speaker` |
| `perch` | 停在附近，走近就跑 | `spots`（停在哪些方塊）`shy` `flee`（fly、run、dive）`flies` |
| `flutter` | 在一小塊地方飛 | `spots` `roam` `pace` |
| `still` | 放在地上 | `distance` `minutes` `vanish`（多近會消失） |
| `sound` | 遠處的聲音 | `steps` 或 `tune` `repeat` `pause` `distance` `shy` `lasts`、`units`（聲音那裡有什麼） |
| `air` | 只有粒子 | `shape`（around、column、whirl、burst）`particles` `over` |
| `wind` | 一陣一陣的大風 | `units`（被吹著跑的）`particles` `speed` `count` |
| `meteor`、`arc` | 流星、彩虹 | `gap` `huge`、`bands` `span` |

## 做自己的模型

在 `models.yml` 加一段，一行是一片：

```yaml
my_box:
  parts:
    - "oak_planks; at 0 0.5 0; size 1 1 1"
    - "lantern; at 0 1.2 0; size 0.6 0.6 0.6; glow"
```

`at` 是中心，y 0 是地面，+z 是前面。片數越少越省，大場面也盡量在 40 片以內。

## 其他插件

最近發生過什麼：

```java
for (Happening h : EventsApi.recent()) h.name();
String line = EventsApi.gossip(npc.getLocation()); // 挑一句來講，可能是 null
```

想擋掉某些事件就聽 `HappeningEvent` 然後取消。

想讓自己插件的人物也會聊天，只要在他身上加標記，再把標記寫進 `advanced.yml` 的 `talk.tags`。
