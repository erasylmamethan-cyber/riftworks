#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Второй заход: изолируем фазу дронов, проверяем причину непобедимости
и подбираем числа, при которых бой становится боем, а не казнью.

Числа, которые задал пользователь, трогать нельзя:
  босс 50 сердец, его заряд 4 сердца, дрон 5 сердец, пуля дрона полсердца.
Крутим только то, что придумал я сам: темп стрельбы, уровни регенерации
и сопротивления, броню босса и источник урона.
"""

import random
import statistics
from dataclasses import dataclass, replace

TPS = 20


def after_armor(damage, armor, toughness):
    f = 2.0 + toughness / 4.0
    reduction = min(max(armor - damage / f, armor * 0.2), 20.0)
    return damage * (1.0 - reduction / 25.0)


def after_resistance(damage, amplifier):
    if amplifier is None:
        return damage
    return max(damage * (25 - (amplifier + 1) * 5) / 25.0, 0.0)


def regen_period(amplifier):
    return max(50 >> amplifier, 1)


ARMOR_SETS = {
    "без брони": (0.0, 0.0),
    "железо": (15.0, 0.0),
    "алмаз": (20.0, 8.0),
}


@dataclass(frozen=True)
class Config:
    # --- зафиксировано пользователем
    boss_hp: float = 100.0
    boss_bolt_damage: float = 8.0
    drone_hp: float = 10.0
    drone_slug_damage: float = 1.0
    drone_count: int = 4

    # --- моё, можно крутить
    boss_armor: float = 8.0
    boss_toughness: float = 4.0
    boss_resist_amp: int = 1
    boss_regen_amp: int = 2
    boss_bolt_interval: int = 35
    boss_melee_damage: float = 7.0
    melee_chance_per_sec: float = 0.08
    drone_interval: int = 30
    drone_burst: int = 3
    drone_burst_gap: int = 4
    guard_threshold: float = 0.35

    bypass_armor: bool = True
    reset_iframes: bool = True


CURRENT = Config()

PROPOSED = Config(
    boss_armor=4.0,
    boss_resist_amp=0,        # сопротивление I вместо II
    boss_regen_amp=1,         # регенерация II вместо III
    boss_bolt_interval=55,
    drone_interval=40,
    bypass_armor=False,       # броня снова работает в обе стороны
    reset_iframes=False,
)

PLAYER_HP = 20.0
PLAYER_IFRAMES = 10
HIT_PLAYER_SHOT = 0.75
HIT_BOSS_BOLT = 0.55
HIT_DRONE_SLUG = 0.45


def blaster_damage(power):
    return power * 4.0


def blaster_cooldown(power):
    return 8 + power * 5


def fight(cfg, power, armor, toughness, rng, start_boss_fraction=1.0, max_ticks=20 * 600):
    boss_hp = cfg.boss_hp * start_boss_fraction
    player_hp = PLAYER_HP
    damage_taken = 0.0

    boss_bolt_timer = cfg.boss_bolt_interval
    boss_regen_timer = regen_period(cfg.boss_regen_amp)
    shot_timer = 0
    player_regen_timer = 80
    iframe = 0

    drones = []
    spawned = False
    d_timer, d_burst, d_gap = [], [], []

    def hurt_player(raw):
        nonlocal player_hp, damage_taken, iframe
        if iframe > 0:
            return
        dealt = raw if cfg.bypass_armor else after_armor(raw, armor, toughness)
        player_hp -= dealt
        damage_taken += dealt
        iframe = 0 if cfg.reset_iframes else PLAYER_IFRAMES

    for tick in range(max_ticks):
        if iframe > 0:
            iframe -= 1

        boss_regen_timer -= 1
        if boss_regen_timer <= 0:
            boss_regen_timer = regen_period(cfg.boss_regen_amp)
            boss_hp = min(cfg.boss_hp, boss_hp + 1.0)

        if not spawned and boss_hp < cfg.boss_hp * cfg.guard_threshold:
            spawned = True
            drones = [cfg.drone_hp] * cfg.drone_count
            d_timer = [cfg.drone_interval + i * 5 for i in range(cfg.drone_count)]
            d_burst = [0] * cfg.drone_count
            d_gap = [0] * cfg.drone_count

        shot_timer -= 1
        if shot_timer <= 0:
            shot_timer = blaster_cooldown(power)
            if rng.random() < HIT_PLAYER_SHOT:
                raw = blaster_damage(power)
                target = next((i for i, hp in enumerate(drones) if hp > 0), None)
                if target is not None:
                    drones[target] -= raw
                else:
                    dealt = raw if cfg.bypass_armor else after_armor(raw, cfg.boss_armor, cfg.boss_toughness)
                    boss_hp -= after_resistance(dealt, cfg.boss_resist_amp)

        if boss_hp <= 0:
            return True, tick / TPS, damage_taken

        boss_bolt_timer -= 1
        if boss_bolt_timer <= 0:
            boss_bolt_timer = cfg.boss_bolt_interval
            if rng.random() < HIT_BOSS_BOLT:
                hurt_player(cfg.boss_bolt_damage)

        if rng.random() < cfg.melee_chance_per_sec / TPS:
            hurt_player(cfg.boss_melee_damage)

        for i, hp in enumerate(drones):
            if hp <= 0:
                continue
            if d_burst[i] > 0:
                d_gap[i] -= 1
                if d_gap[i] <= 0:
                    d_burst[i] -= 1
                    d_gap[i] = cfg.drone_burst_gap
                    if rng.random() < HIT_DRONE_SLUG:
                        hurt_player(cfg.drone_slug_damage)
            else:
                d_timer[i] -= 1
                if d_timer[i] <= 0:
                    d_timer[i] = cfg.drone_interval
                    d_burst[i] = cfg.drone_burst
                    d_gap[i] = 0

        player_regen_timer -= 1
        if player_regen_timer <= 0:
            player_regen_timer = 80
            player_hp = min(PLAYER_HP, player_hp + 1.0)

        if player_hp <= 0:
            return False, tick / TPS, damage_taken

    return False, max_ticks / TPS, damage_taken


def run(cfg, power, armor_name, trials=400, start=1.0):
    armor, toughness = ARMOR_SETS[armor_name]
    rng = random.Random(99)
    wins, times, taken = 0, [], []
    for _ in range(trials):
        won, seconds, damage = fight(cfg, power, armor, toughness, rng, start_boss_fraction=start)
        wins += won
        times.append(seconds)
        taken.append(damage)
    return wins / trials, statistics.mean(times), statistics.mean(taken)


def table(title, rows, header):
    print("=" * 74)
    print(title)
    print("=" * 74)
    print(header)
    for row in rows:
        print(row)
    print()


# ---------------------------------------------------------------- 1. фаза дронов отдельно

rows = []
for label, cfg in (("как сейчас", CURRENT), ("без сброса i-frames", replace(CURRENT, reset_iframes=False))):
    win, time_s, taken = run(cfg, power=3, armor_name="алмаз", start=0.34)
    rows.append("%-24s %-10s %-14s %-16s" % (
        label, "%.0f%%" % (win * 100), "%.1f с" % time_s, "%.1f сердец" % (taken / 2)))

table("1. ФАЗА ДРОНОВ ОТДЕЛЬНО (босс стартует на 34%, алмаз, мощность 3)",
      rows, "%-24s %-10s %-14s %-16s" % ("вариант", "победы", "длит.", "урон получен"))

# ---------------------------------------------------------------- 2. почему 0%

print("=" * 74)
print("2. ГОНКА УРОНА: КТО КОГО УСПЕВАЕТ")
print("=" * 74)

for name, cfg in (("текущий", CURRENT), ("предложенный", PROPOSED)):
    regen = TPS / regen_period(cfg.boss_regen_amp)
    print("\n  %s баланс:" % name)
    print("    регенерация босса            %.2f HP/с" % regen)

    armor, tough = ARMOR_SETS["алмаз"]
    raw = blaster_damage(5)
    dealt = raw if cfg.bypass_armor else after_armor(raw, cfg.boss_armor, cfg.boss_toughness)
    per_shot = after_resistance(dealt, cfg.boss_resist_amp)
    dps = per_shot / (blaster_cooldown(5) / TPS) * HIT_PLAYER_SHOT
    print("    урон игрока на мощности 5    %.2f HP/с (чистыми %.2f)" % (dps, dps - regen))
    ttk = cfg.boss_hp / max(dps - regen, 0.01)
    print("    убить босса                  %.0f с" % ttk)

    bolt = cfg.boss_bolt_damage if cfg.bypass_armor else after_armor(cfg.boss_bolt_damage, armor, tough)
    melee = cfg.boss_melee_damage if cfg.bypass_armor else after_armor(cfg.boss_melee_damage, armor, tough)
    incoming = bolt * HIT_BOSS_BOLT / (cfg.boss_bolt_interval / TPS) + melee * cfg.melee_chance_per_sec
    print("    урон по игроку в алмазе      %.2f HP/с" % incoming)
    print("    убить игрока                 %.0f с" % (PLAYER_HP / max(incoming - 0.25, 0.01)))

print()

# ---------------------------------------------------------------- 3. предложенный баланс

rows = []
for power in range(1, 6):
    win, time_s, taken = run(PROPOSED, power=power, armor_name="алмаз")
    rows.append("%-10d %-10s %-14s %-16s" % (
        power, "%.0f%%" % (win * 100), "%.1f с" % time_s, "%.1f сердец" % (taken / 2)))

table("3. ПРЕДЛОЖЕННЫЙ БАЛАНС ПО МОЩНОСТЯМ (алмазная броня)",
      rows, "%-10s %-10s %-14s %-16s" % ("мощность", "победы", "длит. боя", "урон получен"))

rows = []
for name in ARMOR_SETS:
    win, time_s, taken = run(PROPOSED, power=4, armor_name=name)
    rows.append("%-14s %-10s %-14s %-16s" % (
        name, "%.0f%%" % (win * 100), "%.1f с" % time_s, "%.1f сердец" % (taken / 2)))

table("4. ТЕПЕРЬ БРОНЯ ЧТО-ТО ЗНАЧИТ (мощность 4)",
      rows, "%-14s %-10s %-14s %-16s" % ("комплект", "победы", "длит. боя", "урон получен"))

with open("/home/claude/build/balance.txt", "w") as f:
    cur = [run(CURRENT, p, "алмаз")[0] * 100 for p in range(1, 6)]
    new = [run(PROPOSED, p, "алмаз")[0] * 100 for p in range(1, 6)]
    f.write(",".join("%.0f" % v for v in cur) + "\n")
    f.write(",".join("%.0f" % v for v in new) + "\n")
print("сохранено в build/balance.txt")
