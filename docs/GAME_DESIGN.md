# Habit System — Game Design

Every habit is a **Daily Quest**. Clearing quests earns XP and stat points. XP raises your **Level**; Level sets your **Rank** (E → S). Missing quests costs **HP**. **MP** buys guilt-free rest days.

## 1. Quests (habits)

| Field | Options |
|---|---|
| Difficulty | Easy / Normal / Hard / Extreme |
| Linked stat | STR, VIT, AGI, INT, SEN |
| Target | 1 (tap once) or a count, e.g. 8 glasses of water |
| Active days | any set of weekdays (default: every day) |

Base XP per completion: **Easy 10 · Normal 25 · Hard 50 · Extreme 100**

### Stat growth (earned, proportional)
Each difficulty has a **weekly stat gain**: **Easy +1 · Normal +1 · Hard +2 · Extreme +3**. Every clear pays out that gain **divided by the number of sessions scheduled per week**, so a full week earns the whole amount and a partial week earns the matching fraction:

| Quest | Schedule | Per clear | 4 of 5 done | Full week |
|---|---|---|---|---|
| Gym, Hard | Mon–Fri | +0.4 STR | +1.6 | +2.0 |
| Drink water, Easy | every day | +0.14 VIT | — | +1.0 |
| Deep work, Hard | every day | +0.29 INT | — | +2.0 |

Stats are shown with one decimal. Undoing a clear takes its fraction back. Missing a session earns nothing for that session (and costs HP and the XP streak, below).

### Streak multiplier (per quest)
| Streak | Multiplier |
|---|---|
| 0–6 days | ×1.00 |
| 7–29 | ×1.25 |
| 30–99 | ×1.50 |
| 100+ | ×2.00 |

Missing a quest on an active day resets that quest's streak to 0.

### Daily Clear (perfect day)
Complete every active quest in a day → bonus XP = **25% of that day's base XP** (minimum 20), boosted by STR. Also restores **+20 HP** and **+10 MP** and extends your Perfect-Day streak.

## 2. Levels and ranks

XP needed to go from level L to L+1:

```
xp(L) = 50 + 25·L + 5·L²
```

| Level | XP to next | Cumulative |
|---|---|---|
| 1 | 80 | 0 |
| 5 | 300 | 600 |
| 10 | 800 | 3,000 |
| 20 | 2,550 | 18,050 |
| 30 | 5,300 | 55,100 |
| 40 | 9,050 | 124,150 |

At a typical ~250–300 XP/day (6 quests + clear bonus + streaks): Level 10 in ~10 days, 20 in ~2 months, 30 in ~6 months, 40 in ~14 months.

| Rank | Levels | Name | Emblem | Accent |
|---|---|---|---|---|
| E | 1–4 | Novice | diamond core | blue-grey |
| D | 5–9 | Initiate | + inner diamond | blue |
| C | 10–19 | Adept | + wings | cyan |
| B | 20–29 | Veteran | + hexagon frame | green |
| A | 30–39 | Elite | + eight-point star | gold |
| S | 40+ | Sovereign | + spoked ring and crown | violet |

Pips on the emblem's outer ring mark levels gained inside the current rank. Level-ups play a sequence: headline flicker, level count-up, emblem spin-in with a particle burst and pulse rings, and a one-line message from the System (rank-up lines are rank-specific).

Every level-up grants **+1 free stat point** to allocate on the Status screen. Kept low so earned points stay the main source of growth.

## 3. Stats (all start at 10.0)

| Stat | Passive effect |
|---|---|
| STR | Daily Clear bonus +1% per point above 10 (cap +50%) |
| VIT | Max HP = 100 + 2 × (VIT − 10) |
| AGI | Penalty damage −1% per point above 10 (cap −50%) |
| INT | Max MP = 50 + 2 × (INT − 10) |
| SEN | All quest XP +0.5% per point above 10 (cap +50%) |

## 4. HP, penalties, and the Penalty Zone

At day end, each **missed** active quest deals damage: **Easy 10 · Normal 15 · Hard 20 · Extreme 25** (reduced by AGI).
HP reaches 0 → **Penalty Zone**: you drop one level (XP in the current level is lost), HP refills, and the event is logged. You can't go below Level 1.

## 5. MP and Rest

Spend **30 MP** to mark a quest as **Rested** for today: it counts toward the Daily Clear, keeps its streak, but gives no XP or stat points. MP regenerates +10 per Daily Clear.

## 6. Titles (equip one on the Status screen)

| Title | Unlock |
|---|---|
| Awakened | Starting title |
| Early Bird | 10 completions before 8:00 |
| Night Owl | 10 completions after 22:00 |
| Streak Keeper | Any quest streak of 7 |
| Iron Will | Any quest streak of 30 |
| Unbreakable | Any quest streak of 100 |
| Perfectionist | 7 Daily Clears in a row |
| Relentless | 30 Daily Clears total |
| Grinder | 250 total completions |
| Survivor | Survive a Penalty Zone |
| Ascendant | Reach Level 20 |
| Monarch | Reach Level 40 |

## 7. Day boundary

The game day rolls over at a configurable hour (default 00:00; set 04:00 if you're a night owl so 1 AM still counts as "today"). On app open, every unprocessed day is settled: misses dealt, streaks reset, Penalty Zone applied if HP hit 0.

## 8. Reminders

Two optional notifications: morning ("Daily quests have arrived") and evening ("3 quests remaining, 2h left"). Android 13+ asks for notification permission once.
