# RandomEvents 世界日常

**繁體中文** | [English](README.en.md)

Minecraft 伺服器插件，支援 Paper、Spigot 26.3

[下載](https://github.com/laqian2/RandomEvents/raw/main/release/RandomEvents.jar) | [回報問題](https://github.com/laqian2/RandomEvents/issues/new/choose)

作者：qian2

![示意圖，不是遊戲截圖](docs/cover.png)

世界自己在過日子。鯨魚從頭頂游過、一家人扛著衣櫃搬家、籬笆上的麻雀在你走近時飛走。沒有公告、沒有任務、沒有獎勵，沒抬頭就會錯過。

全部用原版機制做成，玩家不用裝任何東西。

## 特色

- **144 種事件、237 種變化**：天上的、路過的、身邊的小動物、遠方的聲音、大風和風雪、有人來過的痕跡
- **奇幻世界**：飛龍、獅鷲騎士、浮空城、散步的樹人、下工的矮人。預設關閉，打 `/event fantasy` 打開
- **地獄和終界有自己的事**：岩漿裡的大蛇、石頭渡船、虛空上的帆船、坐在浮石上釣魚的人
- **不會突然消失**：有人看著就不收，真的要走也是慢慢淡掉
- **有因果**：快下雨會起風，風會吹走別人的衣服，後面有人在追；雨停了樹還在滴水，有時有彩虹；流星夜的隔天，野外可能多一顆隕石
- **有人記得**：[旅行商團](https://github.com/laqian2/RandomCaravan)的商人、[路上奇遇](https://github.com/laqian2/RandomEncounters)的人、[釣魚插件](https://github.com/laqian2/RandomFishing)的漁夫，會聊到這幾天發生的事。沒裝也能單獨運作
- **聽到的都找得到**：循著琴聲走過去，真的有人在彈
- **駐唱樂團**：設一個舞台，晚上樂團自己走進來演奏，每個人都可以右鍵點歌
- **跟著現實日期**：天燈和煙火平常晚上就看得到，跨年、元宵、中秋當天每晚一定有
- **離譜的很少見**：國王是一隻雞

## 不影響原版機制

- 不改方塊、天氣、時間、生怪、作物和交易，不碰村民和任何生物
- 只用展示實體、粒子和聲音：沒有碰撞、不會觸發壓力板和絆線、不會驚動伏聆感測器、不佔生怪上限
- 不會載入區塊。掛機時什麼都不會發生
- 重開、當機、斷線都不會留下東西

## 安裝

1. [下載 RandomEvents.jar](https://github.com/laqian2/RandomEvents/raw/main/release/RandomEvents.jar)，放進伺服器的 `plugins` 資料夾
2. 重開伺服器

預設是繁體中文。想換英文就把 `config.yml` 的 `language` 改成 `en_us`。

## 指令

| 指令 | 用途 |
| --- | --- |
| `/event sound` | 關掉或打開這些聲音，只影響自己 |

管理員（權限 `event.admin`，預設是 OP）：

| 指令 | 用途 |
| --- | --- |
| `/event list` | 看有哪些 |
| `/event menu [關鍵字]` | 打開測試箱子，點一件事馬上發生 |
| `/event come [事件] [變化]` | 馬上發生一個，按 Tab 有清單 |
| `/event song <網址>` | 加一首歌，貼 `.mid` 或 `.nbs` 的網址 |
| `/event song [歌名]` | 叫人來演奏這首，不寫就看有哪些歌 |
| `/event stage` | 站在舞台上面向觀眾打，那裡就有駐唱樂團。`pick` 自己點每個人站哪裡，`come` 馬上叫來，`skip` 換下一首，`remove` 拿掉 |
| `/event tour [類別]` | 一個一個演一遍 |
| `/event today` | 今天還會發生什麼 |
| `/event recent` | 最近發生過什麼、誰看到了 |
| `/event off <事件>`、`on <事件>` | 關掉或打開一種事件，中文名字也可以。`off` 後面不寫就看關掉了哪些。測試箱子裡 Shift 加點一下也行 |
| `/event fantasy` | 開關奇幻世界的事件，預設關閉 |
| `/event status`、`clear`、`reload`、`update` | 看現在的、收掉、重讀設定、更新（其他 Random 系列一起，加 `only` 就只更新這個） |

## 設定檔

| 檔案 | 內容 |
| --- | --- |
| `config.yml` | 多常發生、離譜的機率、關掉不要的。看這個就夠了 |
| `events/` | 每一種事件，可以自己加 |
| `models/` | 每個東西的樣子 |
| `songs/` | 路上的人會演奏的曲子。自己的 MIDI（`.mid`）和音符盒檔（`.nbs`）丟進去就好，內建的在 `example` 裡 |
| `talk.yml` | 其他插件的人怎麼聊起來 |
| `advanced.yml` | 上限、音量、訊息文字 |

更多說明：[事件總表（會劇透）](docs/EVENTS.md)、[自訂說明](docs/CUSTOMIZE.md)、[更新紀錄](CHANGELOG.md)

## 給開發者

- 發生前會呼叫 `HappeningEvent`，可以取消。`EventsApi` 可以問最近發生過什麼，寫法在[自訂說明](docs/CUSTOMIZE.md#其他插件)
- 自己編譯：裝好 JDK 25 和 Maven，打 `mvn package`

授權：[GPL v3](LICENSE)
