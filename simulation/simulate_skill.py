#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Развёртка по скиллу на ИСХОДНОМ боссе (регенерация III, сопротивление II,
броня 8, заряд каждые 35 тиков, снаряды игнорируют броню).

Вопрос простой: есть ли уровень игры, при котором исходный босс проходится.
"""

import random
import statistics

TPS = 20

BOSS_HP = 100.0
BOSS_REGEN_PERIOD = 12          # регенерация III
BOSS_RESIST_MULT = 0.6          # сопротивление II
BOSS_BOLT_DAMAGE = 8.0
BOSS_BOLT_INTERVAL = 35
BOSS_MELEE_DAMAGE = 7.0
DRONE_HP = 10.0
DRONE_COUNT = 4
DRONE_INTERVAL = 30
DRONE_BURST = 3
DRONE_BURST_GAP = 4
DRONE_SLUG = 1.0
GUARD_THRESHOLD = 0.35
PLAYER_HP = 20.0


def fight(power, accuracy, dodge, melee_per_sec, rng, max_ticks=20 * 600):
    """dodge — доля атак босса и дронов, которые игрок уводит в молоко."""
    boss = BOSS_HP
    hp = PLAYER_HP
    bolt_t = BOSS_BOLT_INTERVAL
    regen_t = BOSS_REGEN_PERIOD
    shot_t = 0
    pregen_t = 80

    drones, spawned = [], False
    d_t, d_b, d_g = [], [], []

    boss_hit = 0.55 * (1.0 - dodge)
    slug_hit = 0.45 * (1.0 - dodge)

    for tick in range(max_ticks):
        regen_t -= 1
        if regen_t <= 0:
            regen_t = BOSS_REGEN_PERIOD
            boss = min(BOSS_HP, boss + 1.0)

        if not spawned and boss < BOSS_HP * GUARD_THRESHOLD:
            spawned = True
            drones = [DRONE_HP] * DRONE_COUNT
            d_t = [DRONE_INTERVAL + i * 5 for i in range(DRONE_COUNT)]
            d_b = [0] * DRONE_COUNT
            d_g = [0] * DRONE_COUNT

        shot_t -= 1
        if shot_t <= 0:
            shot_t = 8 + power * 5
            if rng.random() < accuracy:
                raw = power * 4.0
                tgt = next((i for i, d in enumerate(drones) if d > 0), None)
                if tgt is not None:
                    drones[tgt] -= raw
                else:
                    boss -= raw * BOSS_RESIST_MULT

        if boss <= 0:
            return True, tick / TPS

        bolt_t -= 1
        if bolt_t <= 0:
            bolt_t = BOSS_BOLT_INTERVAL
            if rng.random() < boss_hit:
                hp -= BOSS_BOLT_DAMAGE

        if rng.random() < melee_per_sec / TPS:
            hp -= BOSS_MELEE_DAMAGE

        for i, d in enumerate(drones):
            if d <= 0:
                continue
            if d_b[i] > 0:
                d_g[i] -= 1
                if d_g[i] <= 0:
                    d_b[i] -= 1
                    d_g[i] = DRONE_BURST_GAP
                    if rng.random() < slug_hit:
                        hp -= DRONE_SLUG
            else:
                d_t[i] -= 1
                if d_t[i] <= 0:
                    d_t[i] = DRONE_INTERVAL
                    d_b[i] = DRONE_BURST
                    d_g[i] = 0

        pregen_t -= 1
        if pregen_t <= 0:
            pregen_t = 80
            hp = min(PLAYER_HP, hp + 1.0)

        if hp <= 0:
            return False, tick / TPS

    return False, max_ticks / TPS


def run(power, accuracy, dodge, melee, trials=400):
    rng = random.Random(7)
    wins, times = 0, []
    for _ in range(trials):
        won, t = fight(power, accuracy, dodge, melee, rng)
        wins += won
        if won:
            times.append(t)
    return wins / trials, (statistics.mean(times) if times else float("nan"))


PROFILES = [
    ("новичок",        0.55, 0.00, 0.25),
    ("средний",        0.75, 0.00, 0.08),
    ("уверенный",      0.85, 0.35, 0.02),
    ("кайтит хорошо",  0.90, 0.60, 0.00),
    ("кайтит идеально", 0.95, 0.85, 0.00),
    ("бот без промахов", 1.00, 1.00, 0.00),
]

print("=" * 78)
print("ИСХОДНЫЙ БОСС ПРОТИВ РАЗНОГО УРОВНЯ ИГРЫ (мощность 5)")
print("=" * 78)
print("%-18s %-9s %-9s %-10s %-12s" % ("профиль", "точность", "уклон", "победы", "время боя"))

for name, acc, dodge, melee in PROFILES:
    win, t = run(5, acc, dodge, melee)
    print("%-18s %-9s %-9s %-10s %-12s" % (
        name, "%.0f%%" % (acc * 100), "%.0f%%" % (dodge * 100),
        "%.0f%%" % (win * 100),
        "—" if win == 0 else "%.0f с" % t))

print()
print("=" * 78)
print("ГДЕ ПРОХОДИТ ГРАНИЦА (мощность 5, порог 50% побед)")
print("=" * 78)
print("%-10s %s" % ("уклон", "нужная точность для 50% побед"))

for dodge in (0.0, 0.2, 0.4, 0.6, 0.8):
    found = None
    for acc_pct in range(50, 101, 5):
        win, _ = run(5, acc_pct / 100.0, dodge, 0.02, trials=200)
        if win >= 0.5:
            found = acc_pct
            break
    print("%-10s %s" % ("%.0f%%" % (dodge * 100),
                        "недостижимо" if found is None else "%d%%" % found))

print()
print("=" * 78)
print("ПОТОЛОК УРОНА: МОЖНО ЛИ ВООБЩЕ ПЕРЕБИТЬ РЕГЕНЕРАЦИЮ")
print("=" * 78)
regen = TPS / BOSS_REGEN_PERIOD
print("регенерация босса: %.2f HP/с\n" % regen)
print("%-10s %-16s %-16s %-14s" % ("мощность", "DPS при 100%", "чистыми", "минимум секунд"))
for power in range(1, 6):
    dps = power * 4.0 * BOSS_RESIST_MULT / ((8 + power * 5) / TPS)
    net = dps - regen
    print("%-10s %-16s %-16s %-14s" % (
        power, "%.2f HP/с" % dps, "%.2f HP/с" % net,
        "никогда" if net <= 0 else "%.0f с" % (BOSS_HP / net)))
