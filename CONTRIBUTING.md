# 一起改

**繁體中文** | [English](CONTRIBUTING.en.md)

## 回報問題

到 [Issues](https://github.com/laqian2/RandomEvents/issues/new/choose) 照表單填。有錯誤訊息的話，請附上 `logs/latest.log` 裡的那一段。

## 自己編譯

需要 JDK 25 和 Maven。

```
mvn package
```

做好的檔案在 `target/RandomEvents.jar`。

## 檔案在哪

| 位置 | 內容 |
| --- | --- |
| `src/main/java/me/qian2/events/` | 程式 |
| `src/main/java/me/qian2/events/api/` | 給其他插件用的 |
| `src/main/java/me/qian2/shared/` | 四個 Random 插件共用的，**這裡是正本**，改了要到另外三個跑 `bash .github/shared.sh` |
| `src/main/resources/` | 預設的設定檔 |
| `dev/models.py` | 產生 `models.yml`，改造型請改這裡 |
| `dev/list.py` | 產生事件總表 |
| `dev/real/` | 只在測試伺服器用的假玩家，**不要放進正式伺服器** |
| `release/` | 自動更新讀這裡，請不要手動改 |

## 改之前

- 只用 Paper 和 Spigot 都有的功能。目前沒有任何平台專用的程式，之後需要的話請集中在一個檔案。
- 不放、不拆方塊。生出來的實體都要經過 `Model.Puppet`，這樣才有標記、不存檔、會被收掉。
- 新文字寫成「中文 | English」。
- 送出的內容會採用 [GPL v3](LICENSE)。
- 說明文件中英分頁，改了一邊，另一邊也要改。
