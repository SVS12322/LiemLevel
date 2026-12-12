# LiemLevel

Hệ thống **Cấp độ + Điểm thuộc tính** dùng thanh XP vanilla, cộng chỉ số qua **EcoSkills** dưới dạng *bonus modifier* (giống EcoPets) — không ghi đè base stat.

- Java 21, Paper 1.20.4 – 1.21.x
- EcoSkills 3.67.x + eco 6.77.x (đúng bản đang chạy trên server)
- SQLite mặc định, MySQL tuỳ chọn
- PlaceholderAPI

---

## Y?u c?u

- Paper/Purpur 1.20.4 - 1.21.x
- Java 21
- EcoSkills 3.67.x
- eco 6.77.x
- PlaceholderAPI (tuy chon)

## C?i ??t

1. T?i `LiemLevel-1.0.0.jar` t? m?c **Releases** (ho?c build ? d??i).
2. B? v?o th? m?c `plugins/`.
3. Kh?i ??ng l?i server.
4. Ch?nh `plugins/LiemLevel/config.yml` n?u c?n r?i `/reload confirm`.

## 1. Build

### Cách A — Maven (khuyến nghị)

```bash
cd LiemLevel
mvn clean package
# -> target/LiemLevel-1.0.0.jar (đã shade sqlite-jdbc + mysql-connector)
```

### Cách B — Không cần Maven/Gradle

```bat
set JAVA_HOME=C:\Program Files\Java\jdk-21
build-jar.bat
```

`build-jar.bat` biên dịch bằng `javac` rồi đóng gói `build/LiemLevel-1.0.0.jar`.
Lưu ý: cách này **không nhúng** driver SQLite — cần copy `sqlite-jdbc.jar` vào `plugins/` hoặc dùng Maven. (Bản jar đã tạo sẵn trong `build/` có nhúng sẵn.)

---

## 2. Cài đặt

1. Copy `LiemLevel-1.0.0.jar` vào `plugins/`
2. Khởi động server → sinh ra `plugins/LiemLevel/config.yml`
3. Sửa config (xem mục 4) → `/lladmin reload`

Yêu cầu: **EcoSkills** phải có ít nhất 1 stat trong `plugins/EcoSkills/stats/`
(mặc định đã có `strength`, `health`, `defense`, `crit_chance`...).

---

## 3. Lệnh

| Lệnh | Quyền | Mô tả |
|---|---|---|
| `/ll` hoặc `/liemlevel` | `liemlevel.use` | Mở menu nâng chỉ số |
| `/lladmin setlevel <player> <level>` | `liemlevel.admin` | Đặt cấp |
| `/lladmin reset <player>` | `liemlevel.admin` | Reset cấp + xoá điểm + gỡ toàn bộ bonus |
| `/lladmin givepoints <player> <amount>` | `liemlevel.admin` | Cộng điểm thuộc tính |
| `/lladmin addxp <player> <amount>` | `liemlevel.admin` | Cộng XP trực tiếp |
| `/lladmin info [player]` | `liemlevel.admin` | **Chẩn đoán**: cấp, XP, điểm, bonus, EcoSkills, nguồn XP |
| `/lladmin reload` | `liemlevel.admin` | Reload config |

Placeholder:

```
%liemlevel_level%        %liemlevel_points%
%liemlevel_xp%           %liemlevel_xp_required%
%liemlevel_xp_progress%  %liemlevel_max_level%
%liemlevel_bonus_<stat>%   (vd: %liemlevel_bonus_strength%)
```

---

## 4. Config — các điểm quan trọng

### 4.0 Nguồn XP — QUAN TRỌNG NHẤT

```yaml
leveling:
  xp-sources:
    vanilla: true        # XP orb vanilla (quái, fishing, furnace...)
    ecoskills: true      # XP skill EcoSkills (khoangsan, thosan...)
    ratio: 1.0           # 1 XP EcoSkills = ? XP LiemLevel
    skills:
      - khoangsan
      - thosan
      - tieuphu
      - cauca
      - nongdan
      - luyenkim
      - xatien
```

**Vì sao cần cái này:** server skyblock dùng mine custom (CataMines / CustomMineFarm)
nên đào quặng **không sinh XP orb vanilla** → `PlayerExpChangeEvent` không bao giờ chạy.
Nguồn XP thật sự là skill `khoangsan` của EcoSkills.

`EcoSkillsXpBridge` bắt `PlayerSkillXPGainEvent` và quy đổi sang XP LiemLevel.
Đã xác minh trong bytecode EcoSkills 3.67: `SkillLevelMap.gainXP()` có gọi
`Bukkit.getPluginManager().callEvent(new PlayerSkillXPGainEvent(...))` ở dòng 87.

Nếu muốn XP chỉ đến từ XP orb, đặt `ecoskills: false`.
Nếu muốn XP chỉ đến từ đào quặng, đặt `vanilla: false`.

### 4.1 Công thức XP

```yaml
leveling:
  formula: quadratic   # quadratic | exponential | linear
  base: 100.0
  factor: 45.0
  exponent: 2.0
  max-level: 200
  points-per-level: 1
```

- `quadratic`: `XP = base + factor × level^exponent`
  → cấp 0→1: 100 XP, cấp 5: 1.225 XP, cấp 10: 4.600 XP, cấp 50: 112.600 XP
- `exponential`: `XP = base × factor^level` (tăng rất nhanh)
- `linear`: `XP = base + factor × level`

### 4.2 Thanh XP & chống dupe

```yaml
vanilla-xp:
  use-xp-bar: true
  block-xp-spend: true    # chặn tiêu XP (anvil, enchant, bottle)
  block-anvil: false      # true = khoá luôn anvil
  render-interval-ticks: 2
```

**Cơ chế chống dupe:**
`PlayerExpChangeEvent` bị set `amount = 0` ngay khi có XP vào → XP gốc không bao giờ tích luỹ.
XP được cộng vào hệ thống riêng; thanh XP luôn được **vẽ lại từ dữ liệu plugin** mỗi 2 tick.
→ Không thể lợi dụng anvil/enchant/bottle để giữ hay nhân level.

### 4.3 Bảng giá chỉ số

```yaml
stats:
  strength:
    cost: 2                # 2 điểm / +1 strength
    max: 500               # trần bonus
    amount-per-purchase: 1
    icon: player_head texture:<base64>
    display-name: '&#db0000Sức Mạnh'
```

Thêm/bớt chỉ số = thêm/bớt block trong `stats:`. `id` phải trùng tên file
`plugins/EcoSkills/stats/<id>.yml`. Nếu id không tồn tại, GUI báo lỗi và bỏ qua.

### 4.4 Lưu trữ

```yaml
storage:
  type: SQLITE     # hoặc MYSQL
  sqlite:
    file: 'data.db'
  mysql:
    host: 127.0.0.1
    port: 3306
    database: liemlevel
    username: root
    password: ''
    table-prefix: 'liemlevel_'
```

Bảng: `liemlevel_players` gồm `uuid, name, level, xp, points, upgrades`.
Cột `upgrades` lưu dạng `strength:10;health:5` — dễ đọc, dễ migrate.

---

## 5. Kiến trúc — vì sao bonus không đè base

### 5.1 Cơ chế EcoSkills

EcoSkills lưu **2 lớp giá trị** cho mỗi stat:

```
getStatLevel(player, stat)
  ├─ nếu player online  → StatModifiers.getModifiedValue(stat)
  │                        = base + Σ(modifier)
  └─ nếu offline        → getBaseStatLevel(stat)   ← chỉ base
```

`StatModifier` là object độc lập gắn theo `UUID`:

```java
StatModifier(uuid, stat, amount, ModifierOperation.ADD)
```

→ Nhiều plugin có thể cùng cộng vào 1 stat, mỗi plugin giữ UUID riêng.
EcoPets làm đúng như vậy; LiemLevel làm y hệt.

### 5.2 UUID xác định (deterministic)

```java
UUID.nameUUIDFromBytes(("liemlevel:" + playerUuid + ":" + statId).getBytes())
```

Cùng player + cùng stat → **luôn cùng 1 UUID**.
Nhờ vậy:

- `addStatModifier` gọi lại nhiều lần → vẫn chỉ 1 modifier (không cộng dồn)
- `removeStatModifier` gỡ chính xác tuyệt đối
- Không cần lưu UUID vào DB — tính lại được bất cứ lúc nào

### 5.3 Vòng đời dữ liệu

```
Join   → DB.load() → cache RAM → reapplyAll() (add modifier cho mọi stat đã mua)
                    → render() (vẽ thanh XP)
Chơi   → PlayerExpChangeEvent → addExp() → lên cấp → +points → render()
Mua    → purchase() → trừ điểm → cộng bonus → apply() → DB.save() → refresh()
Quit   → DB.save() → xoá cache
Reset  → removeAll() → wipe() → DB.save() → render()
```

EcoSkills tự xoá modifier khi player quit (`StatModifierListener.onLeave`),
nên phải `reapplyAll()` khi join — điều này đã nằm trong `LevelManager.handleJoin`.

### 5.4 Refresh hiển thị

Sau mỗi lần thêm/bớt modifier:

```java
HolderProviderKt.refreshHolders(player);  // tính lại holder
HolderProviderKt.updateEffects(player);   // áp effect (máu, damage...)
```

Nhờ vậy tăng `health` là thanh máu tăng ngay, không cần relog.

---

## 6. Cấu trúc source

```
src/main/java/vn/liem/liemlevel/
├── LiemLevelPlugin.java        # main, wiring
├── config/
│   ├── PluginConfig.java       # đọc config.yml
│   └── StatDefinition.java     # 1 stat: cost/max/icon
├── data/
│   ├── Database.java           # interface
│   ├── SqlDatabase.java        # JDBC chung + pool đơn giản
│   ├── SqliteDatabase.java     # SQLite (pool=1, WAL)
│   ├── MySqlDatabase.java      # MySQL (ON DUPLICATE KEY)
│   └── PlayerData.java         # level/xp/points/upgrades
├── level/
│   ├── ExpFormula.java         # công thức XP
│   └── LevelManager.java       # addExp, level-up, render, purchase, reset
├── hook/
│   └── EcoSkillsHook.java      # add/remove StatModifier + refresh
├── gui/
│   └── UpgradeGui.java         # GUI + Manager (1 listener duy nhất)
├── command/
│   ├── PlayerCommand.java      # /ll
│   └── AdminCommand.java       # /lladmin
├── listener/
│   ├── PlayerConnectionListener.java
│   ├── ExpListener.java        # bắt XP, chặn tiêu XP
│   └── XpGuardListener.java    # chặn anvil/enchant làm lệch level
├── placeholder/
│   └── LiemLevelExpansion.java
└── util/
    ├── Text.java               # & màu + &#RRGGBB
    ├── ItemBuilder.java        # icon material / player_head texture
    └── Tasks.java              # scheduler helper
```

---

## 7. Ghi chú vận hành

- **Không cần Vault** — điểm thuộc tính là tiền tệ nội bộ, không phải tiền server.
- **Không sửa base stat** — nếu admin dùng `/ecoskills give <player> strength 10`,
  đó là base; LiemLevel cộng thêm bên trên, hai bên không giẫm chân.
- **Reset offline**: `/lladmin reset` với player offline chỉ xoá DB.
  Lần join sau, `reapplyAll()` không còn dữ liệu → modifier không được tạo lại.
  Nếu player đang online, modifier bị gỡ ngay lập tức.
- **Nhiều server (MySQL)**: mỗi server giữ cache riêng. Nếu chạy proxy nhiều server
  cùng DB, cần gọi `/lladmin reload` hoặc để player relog để đồng bộ.
- **EcoSkills disabled-in-worlds**: nếu world nằm trong `disabled-in-worlds` của
  EcoSkills, effect không chạy — đó là hành vi của EcoSkills, không phải LiemLevel.

---

## 8. Ví dụ tích hợp

### Mở menu từ MagicMenu

```yaml
LV_BUTTON:
  Material: EXPERIENCE_BOTTLE
  Slot: 22
  Name: '&e&l✦ Nâng chỉ số'
  Lore:
    - '&7Cấp: &e%liemlevel_level%'
    - '&7Điểm: &a%liemlevel_points%'
    - ''
    - '&e▸ Bấm để mở'
  Command:
    - '[player] liemlevel'
```

### Hiện trên tab / scoreboard

```
&7Cấp: &e%liemlevel_level% &8| &7Điểm: &a%liemlevel_points%
&7XP: &b%liemlevel_xp%&7/&f%liemlevel_xp_required%
```

## Build

```bash
mvn -q package
```

Maven se tai dependency tu repo cong khai; thu muc `libs/` va `build/` khong duoc
dua len repo (xem `.gitignore`).
