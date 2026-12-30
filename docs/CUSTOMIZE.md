# 自訂說明

**繁體中文** | [English](CUSTOMIZE.en.md)

改完存檔，打 `/event reload` 就生效。寫錯的那一項會略過，後台會說是哪裡。打 `/event menu` 可以馬上點來看。

- [三分鐘加一個事件](#三分鐘加一個事件)
- [每種事件都能寫的](#每種事件都能寫的)
- [各種類自己的參數](#各種類自己的參數)
- [units、聲音、粒子怎麼寫](#units聲音粒子怎麼寫)
- [做自己的模型](#做自己的模型)
- [其他設定](#其他設定)
- [其他插件](#其他插件)

## 三分鐘加一個事件

在 `events` 資料夾新增一個檔案，例如 `mine.yml`。一個檔案可以寫很多種，也可以開子資料夾整理。代號跟內建的一樣，就用你的：

```yaml
my_geese:
  name: "一群鵝 | A gaggle of geese"
  type: walk
  size: road
  weight: 10
  when: [day]
  units: ["goose_walk 3~5"]
  speed: 3
  tell: ["{when}一群鵝往{dir}跑了，沒有人在追。 | A gaggle of geese ran {dir} {when}. Nobody was chasing them."]
```

存檔、`/event reload`、`/event come my_geese`，馬上看得到。測試箱子也會自己多出這一項。

最快的學法是抄：`events` 資料夾裡內建的全部是用同樣的寫法做的。

## 每種事件都能寫的

| 參數 | 意思 | 沒寫的話 |
| --- | --- | --- |
| `name` | 名字，寫「中文 \| English」，只寫一種也可以 | 代號 |
| `type` | 種類：`fly` `walk` `drift` `perch` `flutter` `still` `sound` `air` `wind` `rain` `meteor` `arc` | 一定要寫 |
| `size` | 多久一次照哪一類算：`big` `road` `small` `sound` `weather`。`later` 是只會接在別的事件後面 | `small` |
| `weight` | 同一類裡的比重，越大越常出現 | 10 |
| `absurd` | `true` 算離譜的，機率看 `config.yml` | 否 |
| `when` | 什麼時候，見下表 | 都可以 |
| `town` | `true` 只在城鎮裡，看四周有沒有人蓋的東西 | 否 |
| `biomes`、`not-in` | 只在、不在哪些生態域，`*` 代表任何字，例如 `"*forest*"` | 都可以 |
| `dates` | 現實的日期：`12-24~12-26` 每年、`2027-02-20~2027-02-22` 只有那年。`big` 和 `road` 的在當天每晚一定有一次 | 每天 |
| `variants` | 變化。每個變化自己取代號，裡面寫到的會蓋過外面的，可以有自己的 `weight` | 無 |
| `then` | 接著發生：`事件 幾天後 機率`，例如 `chair_owner 1 90` | 無 |
| `tell`、`see`、`missed` | 其他插件的人物怎麼說：事後、當下、沒人看到時 | 不說 |
| `view` | 多遠看得到，1 大約 64 格 | 1.2 |
| `light` | 模型的亮度 1～15，暗處也看得清楚 | 照環境 |
| `scale` | 全部放大幾倍 | 1 |
| `poof` | 淡掉時冒什麼粒子，`none` 就不冒 | 白煙 |
| `notice` | 開始後幾刻，旁邊的人才會說 `see` | 160 |
| `icon` | 測試箱子裡的圖示，寫物品代號 | 自動挑 |
| `enabled` | `false` 就不會出現 | `true` |
| `theme` | 寫 `fantasy` 就跟著 `/event fantasy` 一起開關 | 無 |

數字都可以寫成 `3~7`，每次隨機。時間單位寫「刻」的，20 刻是 1 秒。

`when` 可以寫好幾個，同一欄的符合一個就算：

| 哪一種 | 可以寫 | 沒寫的話 |
| --- | --- | --- |
| 時間 | `dawn` `day` `dusk` `night` | 都可以 |
| 天氣 | `clear` `rain` `thunder` `before-rain` `after-rain` | 不下雨才有 |
| 地方 | `cold` `hot` `cave` | 地面上都可以 |
| 世界 | `nether` `end` | 只在主世界 |
| 月亮 | `full-moon`，`big` 和 `road` 的在滿月那晚一定有一次 | 哪天都可以 |

`tell`、`see`、`missed` 裡可以用 `{when}` 什麼時候、`{dir}` 哪個方向、`{who}` 誰看到了。

## 各種類自己的參數

括號裡是沒寫時的值。

### fly 從天上經過

| 參數 | 意思 |
| --- | --- |
| `units` | 飛過去的東西 |
| `form`、`gap` | 隊形：`v`、`line`、`loose`、`ring`（loose）；彼此隔幾格（2.5） |
| `ring`、`turn`、`tilt` | `form: ring` 才有：半徑幾格（8）、一秒轉幾度（8）、斜幾度（24）。`units` 第一種在外圈，第二種在裡面反著轉，最後會慢慢散開 |
| `speed` | 一秒幾格（4） |
| `height`、`highest` | 離地幾格（20）；比玩家高過這麼多就換方向（62） |
| `aside`、`width` | 從玩家旁邊幾格經過（16）；隊伍多寬，用來避開山（6） |
| `reach` | 從多遠飛來、飛到多遠（104） |
| `bend`、`wave`、`wave-length` | 路線彎多少（6）；上下起伏幾格（0.6）、多長起伏一次（40） |
| `rise`、`sink`、`spin` | 一路升高、一路下沉、自己轉圈（0） |
| `nose` | `true` 會順著起伏抬頭低頭；`form: ring` 的會朝著繞圈的方向 |
| `lean` | 往玩家那側傾斜幾度，飛得高才看得到背（0） |
| `over-water` | `true` 貼著水面走，地獄是岩漿面 |
| `late` | `true` 最後一隻會落後再追上 |
| `trail`、`noise`、`noise-after` | 沿路的粒子；聲音；幾刻後才開始出聲（60） |
| `pace` | 幾刻送一次位置（20），越大越省，轉彎多的才調小 |

### walk 在地上經過

| 參數 | 意思 |
| --- | --- |
| `units`、`gap` | 走過去的隊伍，照順序排；彼此隔幾格（1.8） |
| `spread` | 左右散開幾格（0.25），寬的話每個踩自己腳下的地 |
| `speed` | 一秒幾格（2） |
| `from` | 從多遠開始走（32） |
| `pass`、`keep` | 會走到離人多近；不會比 `keep` 更近（7） |
| `say`、`speaker` | 走近時說的話；說話的人叫什麼 |
| `trail`、`noise` | 沿路的粒子、聲音 |
| `songs` | 會演奏的曲子：`main` 是直接放在 `songs` 底下的全部，也可以寫裡面的資料夾名字或單獨一首。每次抽一首，只奏一遍，見「曲子」。每首都是一種變化，可以 `/event come music canon` |
| `tune`、`pause`、`repeat` | 或是一小段旋律，寫法跟 `sound` 一樣；奏完停幾刻（40）；奏幾遍（3） |
| `players` | `true` 會照曲子用到的樂器湊人。誰會什麼寫在 `advanced.yml` 的 `players`（否，用 `units`） |
| `full` | `players` 的，全部湊齊的機率（0.5）。其他時候只來幾個，拿主旋律的一定在，沒來的樂器不會出聲 |
| `front`、`back` | `players: true` 的隊伍，走在最前面和最後面、不奏樂的，寫法跟 `units` 一樣 |
| `wear` | 指定衣服顏色：`cloth`、`pants`、`cape`、`skin` 各一串方塊，每個人各抽一種 |
| `off-key`、`off-key-chance` | 走音，每個音大約偏幾個半音（0）；多少機率走音（1） |
| `off-key-say` | 走音的時候自己講的話，一場一次。要有 `speaker` |
| `click` | 右鍵他時說的話，不寫就用 `talk.yml` 的 `passing`。要有 `speaker` 才會回話 |
| `hit` | 被打時說的話，不寫就用 `talk.yml` 的 `hit`。被打就不演了，快步走掉 |
| `tall` | 有多高，寫了就挑頭上這麼多格都空著的路（2.2） |
| `climb` | `true` 只走往高處的路，附近沒有坡就不會發生 |

寫了 `stops` 的會走過來停下，演完再走掉：

| 參數 | 意思 |
| --- | --- |
| `stops` | 停下來換成什麼模型，照 `units` 的順序，衣服顏色不變。`same` 是不換 |
| `stop-at` | 停在離玩家幾格的地方（26） |
| `face-each-other` | `true` 面對面，不寫就面向玩家 |
| `stay` | 至少待幾秒（0） |
| `songs`、`tune`、`steps`、`repeat`、`pause`、`lasts`、`mistakes`、`finish` | 停下來才演奏，寫法跟 `sound` 一樣 |
| `burst`、`burst-every`、`bang` | 放煙火：炸開的粒子、幾刻一支（40）、炸開的聲音。會先有一支火箭升空，`launch` 是升空的聲音 |
| `indoors` | 在屋裡聽不聽得到，`size: sound` 的預設聽得到 |

只走天然的地面和街道，不進屋子，也不靠近紅石和機器。哪些方塊算街道看 `advanced.yml` 的 `streets`、`machines`，不想要就把 `config.yml` 的 `walk-in-town` 改成 `false`。隊伍超過 9 格長的，會先在沒人看到的地方排好再走出來。

### drift 順著水面漂

| 參數 | 意思 |
| --- | --- |
| `units`、`gap` | 漂過去的東西；前後大約隔幾格（2.4） |
| `spread` | 左右散開幾格（1.6），太靠岸的會自己往中間靠 |
| `speed` | 一秒幾格（0.9） |
| `faces` | `true` 朝著前進的方向，船用的。沒寫會慢慢打轉 |
| `from`、`pass`、`keep`、`noise` | 跟 `walk` 一樣 |

會跟著河道轉彎，漂到底就淡掉。附近沒有水就不會發生。`when` 寫 `nether` 的漂在岩漿上。

### perch 停在附近，走近就跑

| 參數 | 意思 |
| --- | --- |
| `units` | 停著的樣子 |
| `spots` | 停在哪些方塊上，寫在前面的優先，可以用 `*` |
| `flies` | 飛起來的樣子。寫了就會從遠處飛過來停下 |
| `flee` | 怎麼跑：`fly` `run` `dive`（fly） |
| `shy` | 多近會跑（6），有人衝刺時會更早 |
| `distance`、`minutes` | 出現在幾格外（18）；待幾分鐘（2.5） |
| `swims` | `true` 會在水面游，從水裡浮上來 |
| `ring` | 圍成一圈坐著，半徑幾格，都面向中間（0 是不圍） |
| `startled`、`noise`、`particles` | 嚇到時的聲音；平常的聲音；中間冒的粒子 |

### flutter 在一小塊地方飛

| 參數 | 意思 |
| --- | --- |
| `units`、`spots` | 飛的東西；繞著哪些方塊 |
| `roam`、`low`、`high` | 飛多開（2.6）；離地最低、最高（0.5、1.8） |
| `pace`、`minutes` | 幾刻換一次位置（14）；飛幾分鐘（1.5） |

### still 放在地上

| 參數 | 意思 |
| --- | --- |
| `units`、`distance` | 放什麼；離人幾格（36） |
| `spots` | 要放在哪些方塊上，不寫就是天然地面 |
| `minutes` | 放幾分鐘（12），有人在看就不收 |
| `vanish` | 走到多近會消失，海市蜃樓用的（0 是不會） |
| `ahead` | `true` 只放在前面 |
| `loot` | 右鍵或打一下就撿走，隨機拿到其中一項：`物品 幾個`，例如 `bone 4~8`。只給第一個人 |
| `touch` | 點得到的範圍，`寬 高`，不寫就照大小算 |
| `particles`、`noise` | 一直冒的粒子、聲音 |

### sound 遠處的聲音

| 參數 | 意思 |
| --- | --- |
| `steps` | 照時間響：`第幾刻 聲音 音量 音高` |
| `tune` | 或是寫一首曲子：`樂器 音量 幾刻一個音 : 音 音 . 音`。數字是半音，12 是原本的音高，`.` 休息，`+` 一起彈 |
| `repeat`、`pause` | 響幾次（1）；中間停幾刻（40） |
| `lasts` | 有人在附近時，次數到了還能再響到第幾秒（0） |
| `units`、`room` | 聲音那裡真的有什麼；四周要平幾格（2） |
| `say`、`speaker` | 走近時說的話 |
| `shy` | 多近會停下來，0 是不怕人（10） |
| `distance` | 幾格外（34，山洞 14） |
| `mistakes`、`finish` | `true` 偶爾彈錯重來；結束時的聲音 |
| `indoors` | 在屋裡聽不聽得到。沒寫的話，有 `units` 的就聽得到 |
| `on-trunk` | `true` 停在附近真的樹幹上 |
| `under`、`in-wall` | 從地底幾格傳來（0）；`true` 只從石頭裡傳來 |

### air 只有粒子

| 參數 | 意思 |
| --- | --- |
| `particles` | 冒什麼 |
| `shape` | `around` 玩家四周、`column` 一道煙、`whirl` 小旋風、`burst` 在天上散開（around） |
| `over` | 冒在哪上面：`ground` `water` `leaves` `air`，或方塊代號（ground） |
| `count`、`beat` | 一次幾個（3）；幾刻一次（10） |
| `radius`、`low`、`high` | 範圍幾格（14）；最低、最高（0.5、2.5） |
| `wind` | 被風吹著走的力道（0） |
| `minutes`、`distance` | 幾分鐘（2）；`around` 以外的在幾格外（40） |
| `gap`、`bang` | `burst` 幾刻一次（40）、散開時的聲音 |
| `units`、`noise` | 煙底下真的有什麼；聲音 |

### wind 一波一波的大風

從上風處吹過來：遠的樹先掉葉子，再輪到玩家身邊，然後過去。位置固定在世界上，不會跟著人跑。

| 參數 | 意思 |
| --- | --- |
| `units`、`from` | 被吹走的東西，最多同時幾個，建議 32 以內；從哪些方塊上飛出來，例如 `*_leaves`。葉子會用那棵樹的樣子。沒寫 `from` 就從上風處的遠方來 |
| `particles`、`count` | 貼著地的粒子；一次幾個（3） |
| `over`、`particle-high` | 粒子只出現在哪些方塊上，不寫就都可以；離地最高幾格（跟 `high` 一樣） |
| `speed` | 一秒幾格（7） |
| `radius`、`high` | 範圍（38，最多 48）；最高幾格（6） |
| `calm` | 兩波之間停幾秒（7） |
| `steady` | 兩波之間還剩多少風，0 到 1（0）。沙塵暴、風雪才需要 |
| `gust`、`noise` | 風到的聲音，會先從遠處聽到；風大時一直有的聲音 |
| `minutes` | 幾分鐘（2.5） |

### rain 太陽雨

附近的人看得到遊戲原本的小雨，伺服器的天氣不會變。真的下雨時會自己讓開。

| 參數 | 意思 |
| --- | --- |
| `rain` | 雨多大，0 到 1（0.3）。0.2 以下沒有雨聲，太大會看不到太陽 |
| `minutes` | 幾分鐘（1.5） |

### meteor 流星、arc 彩虹

| 參數 | 意思 |
| --- | --- |
| `model` | 流星用哪個模型（meteor） |
| `gap`、`huge`、`up` | 平均幾刻一顆（90）；特別大的佔百分之幾（6）；`true` 往上飛 |
| `bands`、`span` | 彩虹從外到內的方塊；半徑幾格（42） |
| `minutes` | 幾分鐘（流星 5，彩虹 2.5） |

### stage 舞台

管理員站在舞台上，面向觀眾，打 `/event stage`。晚上有人在 40 格內，樂團就從外面走進來，門關著也可以。位置存在 `stages.yml`，最多 16 個。樂團寫在 `events/stage.yml`。

想自己排位置就打 `/event stage pick`：看著地板點一下就站一個人，遠遠的也點得到，再點一次拿掉。第一個是主唱，後面照 `band` 再 `more` 的順序，點幾個來幾個。點完站到觀眾的位置蹲下，全部的人都面向你。

| 參數 | 意思 |
| --- | --- |
| `band` | 誰會來，名字照 `advanced.yml` 的 `players`。第一個坐中間，坐不下的不來 |
| `chance` | 每晚來的機會（100） |
| `set` | 沒人點歌時演幾首（6） |
| `pause` | 兩首之間停幾刻（80） |
| `carry` | 傳多遠，1 是 16 格（2） |
| `arrange` | `true` 把鋼琴版的歌分給整團演奏（`false`） |
| `more` | 用 `/event stage pick` 點超過 `band` 的人數時，後面依序是誰 |
| `petals` | 奏完一首灑的粒子，`[]` 是不要 |
| `crowd`、`guests` | 最多幾個人過來聽（0）；長什麼樣，寫 `走路 停著聽 拍手` 三個模型 |
| `each`、`line` | 一個人最多排幾首（2）；總共最多排幾首（12） |
| `next`、`wish`、`bye` | 換歌、有人點歌、收工時說的話。`{song}` 是歌名，`{player}` 是點歌的人 |

每個人都能右鍵樂手點歌，不想開放就把權限 `event.request` 關掉。樂團沒有的樂器，會換成在場最像的。

## units、聲音、粒子怎麼寫

| 哪裡 | 寫法 | 例子 |
| --- | --- | --- |
| `units` | `模型 數量 大小` | `goose_walk 3~5`、`leaf 20 1.3~1.8` |
| `units` 指定位置 | `模型 數量 大小 at 左右 上下 前後 face 角度` | `sit_warm at 1.9 0 0 face 90` |
| `noise` | `聲音 音量 音高 每隔幾刻` | `minecraft:entity.wolf.ambient 0.8 1 80~160` |
| 其他聲音 | `聲音 音量 音高` | `minecraft:block.bell.use 2 0.8` |
| `particles` | `粒子 數量 x y z 速度`，後面可以省略 | `smoke 2 0.3 0.2 0.3 0.01` |
| 有顏色的粒子 | `dust:#色碼:大小`、`block:方塊` | `dust:#d9c690:2.2` |

指定位置只有 `fly`、`sound`、`air` 能用。模型的名字在 `models/`。

## 曲子

自己的歌直接放在 `songs`，路上的樂手都會。內建的收在 `songs/example`，不想聽哪首就刪掉，不會再長回來。

| 位置 | 誰演奏 |
| --- | --- |
| `songs/` | 路上的樂手，坐下來奏的和邊走邊奏的 |
| `songs/wedding/` | 迎親隊伍 |
| `songs/nether/` | 地獄的鼓隊 |
| `songs/end/` | 終界看星星的人 |

後面三個沒有就自己開。想開別的資料夾整理也可以，裡面的一樣算進路上的樂手。跟內建的同名時，用你的。

### 用網址加歌

`/event song add <網址> [歌名]`，抓好就會有人過來演奏給你聽。

- 收 `.mid`（MIDI）和 `.nbs`（Note Block Studio），網址要直接連到檔案，最大 2 MB。GitHub、Dropbox、Google 雲端硬碟的分享網址也可以
- 要登入才能下載的網站抓不到。先自己下載，傳到 Discord，再複製檔案的連結
- YouTube、Spotify、mp3 不行，那些只有聲音，沒有音符。搜「歌名 midi」找檔案
- 用一樣的歌名再加一次，就會換掉舊的。`/event song rename <歌名> <新名字>` 改名
- 不喜歡就 `/event song remove <歌名>`，檔案會真的刪掉。`/event song remove all` 把自己加的全部刪掉，會再問一次

抓下來的歌只放在你的伺服器。別人的歌要不要公開播放，請自己注意版權。

### 自己放檔案（.mid、.nbs）

1. 丟進 `songs`，打 `/event reload`，就會演奏
2. `.mid` 會換成同名的 `.nbs`，只換一次。想重新換，把那個 `.nbs` 刪掉
3. 旁邊會多一個同名的 `.yml`，想調再改，改完再打一次 `/event reload`

最長 6 分鐘，同一刻最多 8 個音。太高太低的音會移八度。自訂音色叫得出名字的照用，例如 `Trumpet`，其他變成豎琴。

### MIDI 怎麼換

| MIDI 的樂器 | 換成 |
| --- | --- |
| 鋼琴、豎琴 | `bass`、`harp`、`bell`，照音高 |
| 吉他；三味線、箏、班卓琴 | `guitar`、`banjo` |
| 貝斯 | `bass` |
| 弦樂、合唱、風琴 | 高音 `flute`，低音 `harp`、`bass` |
| 木管、薩克斯風 | `flute`，低音 `didgeridoo` |
| 銅管 | `trumpet`，低音 `didgeridoo` |
| 電子音 | `pling` |
| 鐘琴、木琴、鐵琴 | `bell`、`xylophone`、`iron_xylophone` |
| 鼓的聲道 | `basedrum`、`snare`、`hat` |

弦樂這類拉長的音會輕輕補幾下。笛子和小號一次只吹一個音，其他的交給鋼琴。太擠的地方先留主旋律、低音和大聲的。遊戲一秒只有 20 刻，有些歌會調快或調慢最多 6%，節奏才會平均。猜錯主旋律就改 `.yml` 的 `lead`。

### 設定

音符盒檔的 `.yml` 和自己寫的曲子都能用，全部可以不寫：

| 參數 | 意思 | 不寫是 |
| --- | --- | --- |
| `name` | `/event song` 顯示的名字，可以寫「中文 \| English」 | 檔名 |
| `enabled` | `false` 不演奏 | `true` |
| `when` | 什麼時段：`day`、`night`、`dusk`、`dawn` | 都可以 |
| `months` | 只在幾月，例如 `[12]` | 都可以 |
| `weight` | 多常抽到 | 10 |
| `speed` | 快慢，`2` 是兩倍快 | 1 |
| `transpose` | 升降幾個半音 | 0 |
| `volume` | 音量，也是傳多遠 | 1 |
| `off-key` | 走音幾個半音。`0` 永遠不走音，`-1` 照事件，走音樂隊才會走音。寫 `0` 的歌走音樂隊不會奏 | -1 |
| `players` | `all` 全部湊齊、`mixed` 有時少幾個、`alone` 只來拿主旋律的 | `mixed` |
| `meter` | 幾拍子，舞台上的鼓會用：3、4，1 是不分，0 是自己判斷 | 0 |
| `lead` | 主旋律是哪個樂器，例如 `flute`。拿它的人一定會來 | 自己判斷 |

### 自己寫一首

把 `songs/example/example.yml` 複製到 `songs`，檔名就是曲子的代號：

```yaml
enabled: true
name: "我的曲子 | My song"
beat: 10          # 一拍幾刻，20 刻是一秒
parts:            # 每一行是一個樂器，同時開始，第一行是主旋律
  - "harp 3 : c4 e4 g4:2 . c4+e4+g4:2"
  - "bass 2 : c2:4 g2:3"
```

- 一行是 `樂器 音量 : 音符`。音符寫 `音名八度:幾拍`，一拍可以不寫，例如 `c4`、`f#4:0.5`、`bb3:2`。`.` 休息，`+` 一起彈，`|` 只是隔開好讀，`@8` 是從這裡開始一拍 8 刻
- 樂器：`piano`（自己照音高換）、`harp`、`bass`、`guitar`、`flute`、`bell`、`chime`、`xylophone`、`iron_xylophone`、`cow_bell`、`didgeridoo`、`bit`、`banjo`、`pling`、`trumpet`。每種只有兩個八度，超出的會翻八度。鼓是 `basedrum`、`snare`、`hat`，音符寫 `x`

### 誰會什麼樂器

寫在 `advanced.yml` 的 `players`，名字是趕路時的模型：

| 參數 | 意思 | 不寫是 |
| --- | --- | --- |
| `plays` | 會的樂器，會得越少的越優先 | 一定要寫 |
| `sits` | 停下來演奏的模型，`none` 是那時候不來 | 站著 |
| `marches` | 邊走邊奏的模型，`none` 是那時候不來 | 趕路的模型 |
| `sounds` | 把哪種聲音換成他手上那種，例如 `{harp: guitar}` | 不換 |
| `turn` | 演奏時側身幾度，鋼琴這種大的才不會擋住人 | 0 |

一個人就奏得完的歌多半只來一個人。有人沒來時，他的部分由在場能彈和弦的人補上。`.mid` 和 `.nbs` 裡佔一成以上的樂器一定會來。

## 做自己的模型

在 `models/` 新增一個檔案，一行是一片：

```yaml
my_bird:
  beat: 6
  colors:
    body: [white_wool, gray_wool]
  joints:
    wing: {pivot: "0.1 0.3 0", axis: "z", swing: 35, every: 8}
  parts:
    - "$body; at 0 0.25 0; size 0.25 0.25 0.5"
    - "$body; at 0.35 0.3 0; size 0.5 0.05 0.3; on wing"
```

| 寫在哪 | 參數 | 意思 |
| --- | --- | --- |
| 模型 | `beat` | 幾刻動一次關節，越大越省（10） |
| 模型 | `colors` | 每次隨機挑一個方塊，在 `parts` 用 `$名字` |
| `joints` | `pivot`、`axis` | 轉的中心；繞哪個軸 `x` `y` `z` |
| `joints` | `swing`、`rest`、`every`、`phase` | 擺幾度；平常的角度；幾刻擺一次；先後 0～1 |
| `joints` | `in` | 接在哪個關節上，會跟著一起動 |
| `parts` | `at`、`size`、`turn` | 中心位置；寬 高 長；轉幾度 |
| `parts` | `on` | 跟著哪個關節動 |
| `parts` | `glow`、`kite` | 自己發亮；壓成菱形，適合翅膀和尾巴 |

面向 z 的正方向，y 0 是地面。方塊寫 `item:apple` 就是用物品。片數越少越省，大的也盡量在 40 片以內。

## 其他設定

| 檔案 | 裡面有什麼 |
| --- | --- |
| `config.yml` | 語言、多久一次、離譜的機率、不要哪些事件（`never`，`/event off` 會寫在這裡）、哪些世界（`worlds`）、地獄和終界（`nether-and-end`）、屋裡的聲音（`indoors-sounds`）、白氣和滴水（`cold-breath`、`dripping`）、人物聊天（`npc-talk`）、可以撿的提示（`hints`）、更新（`updates`） |
| `advanced.yml` | 同時最多幾件、幾片（`most-at-once`、`most-pieces`）、掛機判定（`idle-minutes`）、音量（`sound`）、聊天頻率（`talk`）、天然地面（`ground`、`ground-nether-end`）、怎樣算有人住（`built`、`built-count`）、全部文字（`messages`） |
| `talk.yml` | 其他插件的人物通用的台詞：`seen` 有人看到、`missed` 沒人看到、`replies` 接話、`hit` 路上的人被打、`passing` 路上的人被右鍵 |

每一項的說明都寫在檔案裡，中英對照。

## 其他插件

最近發生過什麼：

```java
for (Happening h : EventsApi.recent()) h.name();
String line = EventsApi.gossip(npc.getLocation()); // 挑一句來講，可能是 null
```

想擋掉某些事件就聽 `HappeningEvent` 然後取消。

想讓自己插件的人物也會聊天，只要在他身上加標記，再把標記寫進 `advanced.yml` 的 `talk.tags`。

## 做事件時的原則

- 會站在地上的東西，自然發生時只會從沒人看到的地方出現，用 `/event come` 叫的不受限
- 這個插件放「經過的、飛過的、動物、天氣」。停在一個地方、可以互動的，請做在[路上奇遇](https://github.com/laqian2/RandomEncounters)
- 不要用會打人的怪物的聲音，同一種聲音不要一直重複
