#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Headless-симуляция боевой математики Rift Works.
Формулы брони, сопротивления и регенерации повторяют ванильный Minecraft 1.19.

Что проверяем:
  1. Сколько длится бой с Префектом на каждой мощности бластера.
  2. Влияет ли броня игрока на выживание (мод стреляет indirectMagic).
  3. Что делает строка `living.invulnerableTime = 0` в EnergyBolt.
"""

import random
import statistics

TPS = 20

# ------------------------------------------------------------------ ваниль

def after_armor(damage, armor, toughness):
    """CombatRules.getDamageAfterAbsorb из 1.19."""
    f = 2.0 + toughness / 4.0
    reduction = min(max(armor - damage / f, armor * 0.2), 20.0)
    return damage * (1.0 - reduction / 25.0)


def after_resistance(damage, amplifier):
    """LivingEntity.getDamageAfterMagicAbsorb, ветка сопротивления."""
    if amplifier is None:
        return damage
    k = (amplifier + 1) * 5
    return max(damage * (25 - k) / 25.0, 0.0)


def regen_period(amplifier):
    """MobEffects.REGENERATION: 1 HP каждые (50 >> amplifier) тиков."""
    return max(50 >> amplifier, 1)


# ------------------------------------------------------------------ параметры мода

BOSS_HP = 100.0
BOSS_ARMOR = 8.0
BOSS_TOUGHNESS = 4.0
BOSS_RESIST_AMP = 1          # сопротивление II
BOSS_REGEN_AMP = 2           # регенерация III
BOSS_BOLT_DAMAGE = 8.0       # 4 сердца
BOSS_BOLT_INTERVAL = 35
BOSS_MELEE_DAMAGE = 7.0
GUARD_THRESHOLD = 0.35

DRONE_HP = 10.0
DRONE_COUNT = 4
DRONE_BURST = 3
DRONE_BURST_GAP = 4
DRONE_INTERVAL = 30
DRONE_SLUG_DAMAGE = 1.0

PLAYER_HP = 20.0
PLAYER_IFRAMES = 10          # ванильные тики неуязвимости

ARMOR_SETS = {
    "без брони": (0.0, 0.0),
    "железо": (15.0, 0.0),
    "алмаз": (20.0, 8.0),
    "незерит": (20.0, 12.0),
}

# точность: снаряды летят, цели двигаются
HIT_PLAYER_SHOT = 0.75
HIT_BOSS_BOLT = 0.55
HIT_DRONE_SLUG = 0.45
MELEE_CHANCE_PER_SEC = 0.08


def blaster_damage(power):
    return power * 4.0


def blaster_cooldown(power):
    return 8 + power * 5


# ------------------------------------------------------------------ один бой

def fight(power, armor, toughness, bypass_armor=True, reset_iframes=True,
          rng=random, max_ticks=20 * 600):
    """Возвращает (победа, длительность в секундах, полученный урон)."""

    boss_hp = BOSS_HP
    player_hp = PLAYER_HP
    damage_taken = 0.0

    boss_bolt_timer = BOSS_BOLT_INTERVAL
    boss_regen_timer = regen_period(BOSS_REGEN_AMP)
    player_shot_timer = 0
    player_regen_timer = 80
    player_iframe = 0

    drones = []
    drones_spawned = False
    drone_timers = []
    drone_bursts = []
    drone_burst_delay = []

    def hurt_player(raw):
        """Урон игроку по ванильному конвейеру + поведение i-frames мода."""
        nonlocal player_hp, damage_taken, player_iframe
        if player_iframe > 0:
            return
        dealt = raw if bypass_armor else after_armor(raw, armor, toughness)
        player_hp -= dealt
        damage_taken += dealt
        player_iframe = 0 if reset_iframes else PLAYER_IFRAMES

    for tick in range(max_ticks):
        if player_iframe > 0:
            player_iframe -= 1

        # --- регенерация босса
        boss_regen_timer -= 1
        if boss_regen_timer <= 0:
            boss_regen_timer = regen_period(BOSS_REGEN_AMP)
            boss_hp = min(BOSS_HP, boss_hp + 1.0)

        # --- призыв дронов
        if not drones_spawned and boss_hp < BOSS_HP * GUARD_THRESHOLD:
            drones_spawned = True
            drones = [DRONE_HP] * DRONE_COUNT
            drone_timers = [DRONE_INTERVAL + i * 5 for i in range(DRONE_COUNT)]
            drone_bursts = [0] * DRONE_COUNT
            drone_burst_delay = [0] * DRONE_COUNT

        # --- выстрел игрока: сначала дроны, потом босс
        player_shot_timer -= 1
        if player_shot_timer <= 0:
            player_shot_timer = blaster_cooldown(power)
            if rng.random() < HIT_PLAYER_SHOT:
                raw = blaster_damage(power)
                target = next((i for i, hp in enumerate(drones) if hp > 0), None)
                if target is not None:
                    # у дрона нет ни брони, ни сопротивления
                    drones[target] -= raw
                else:
                    dealt = raw if bypass_armor else after_armor(raw, BOSS_ARMOR, BOSS_TOUGHNESS)
                    boss_hp -= after_resistance(dealt, BOSS_RESIST_AMP)

        if boss_hp <= 0:
            return True, tick / TPS, damage_taken

        # --- энергозаряд босса
        boss_bolt_timer -= 1
        if boss_bolt_timer <= 0:
            boss_bolt_timer = BOSS_BOLT_INTERVAL
            if rng.random() < HIT_BOSS_BOLT:
                hurt_player(BOSS_BOLT_DAMAGE)

        # --- ближний бой босса
        if rng.random() < MELEE_CHANCE_PER_SEC / TPS:
            hurt_player(BOSS_MELEE_DAMAGE)

        # --- дроны
        for i, hp in enumerate(drones):
            if hp <= 0:
                continue
            if drone_bursts[i] > 0:
                drone_burst_delay[i] -= 1
                if drone_burst_delay[i] <= 0:
                    drone_bursts[i] -= 1
                    drone_burst_delay[i] = DRONE_BURST_GAP
                    if rng.random() < HIT_DRONE_SLUG:
                        hurt_player(DRONE_SLUG_DAMAGE)
            else:
                drone_timers[i] -= 1
                if drone_timers[i] <= 0:
                    drone_timers[i] = DRONE_INTERVAL
                    drone_bursts[i] = DRONE_BURST
                    drone_burst_delay[i] = 0

        # --- естественная регенерация игрока
        player_regen_timer -= 1
        if player_regen_timer <= 0:
            player_regen_timer = 80
            player_hp = min(PLAYER_HP, player_hp + 1.0)

        if player_hp <= 0:
            return False, tick / TPS, damage_taken

    return False, max_ticks / TPS, damage_taken


def run(trials, **kwargs):
    rng = random.Random(1234)
    wins, times, taken = 0, [], []
    for _ in range(trials):
        won, seconds, damage = fight(rng=rng, **kwargs)
        wins += won
        times.append(seconds)
        taken.append(damage)
    return {
        "winrate": wins / trials,
        "time": statistics.mean(times),
        "taken": statistics.mean(taken),
    }


# ------------------------------------------------------------------ прогоны

TRIALS = 400

print("=" * 72)
print("1. ВРЕМЯ БОЯ И ВЫЖИВАЕМОСТЬ ПО МОЩНОСТИ БЛАСТЕРА (алмазная броня)")
print("=" * 72)
print("%-10s %-10s %-14s %-16s" % ("мощность", "победы", "длит. боя", "урон получен"))

ttk_by_power = []
for power in range(1, 6):
    armor, toughness = ARMOR_SETS["алмаз"]
    result = run(TRIALS, power=power, armor=armor, toughness=toughness)
    ttk_by_power.append(result["time"])
    print("%-10d %-10s %-14s %-16s" % (
        power,
        "%.0f%%" % (result["winrate"] * 100),
        "%.1f с" % result["time"],
        "%.1f сердец" % (result["taken"] / 2),
    ))

print()
print("=" * 72)
print("2. ВЛИЯЕТ ЛИ БРОНЯ ИГРОКА (мощность 3)")
print("=" * 72)
print("%-14s %-10s %-16s" % ("комплект", "победы", "урон получен"))

for name, (armor, toughness) in ARMOR_SETS.items():
    result = run(TRIALS, power=3, armor=armor, toughness=toughness)
    print("%-14s %-10s %-16s" % (
        name,
        "%.0f%%" % (result["winrate"] * 100),
        "%.1f сердец" % (result["taken"] / 2),
    ))

print()
print("=" * 72)
print("3. ЧТО ДЕЛАЕТ СБРОС I-FRAMES В EnergyBolt (мощность 3, алмаз)")
print("=" * 72)
print("%-28s %-10s %-16s" % ("поведение", "победы", "урон получен"))

armor, toughness = ARMOR_SETS["алмаз"]
for label, reset in (("сброс оставлен (как сейчас)", True), ("сброс убран", False)):
    result = run(TRIALS, power=3, armor=armor, toughness=toughness, reset_iframes=reset)
    print("%-28s %-10s %-16s" % (
        label,
        "%.0f%%" % (result["winrate"] * 100),
        "%.1f сердец" % (result["taken"] / 2),
    ))

print()
print("=" * 72)
print("4. ЕСЛИ УБРАТЬ bypassArmor У СНАРЯДОВ (мощность 3)")
print("=" * 72)
print("%-14s %-10s %-14s %-16s" % ("комплект", "победы", "длит. боя", "урон получен"))

for name in ("без брони", "алмаз"):
    armor, toughness = ARMOR_SETS[name]
    result = run(TRIALS, power=3, armor=armor, toughness=toughness, bypass_armor=False)
    print("%-14s %-10s %-14s %-16s" % (
        name,
        "%.0f%%" % (result["winrate"] * 100),
        "%.1f с" % result["time"],
        "%.1f сердец" % (result["taken"] / 2),
    ))

print()
print("=" * 72)
print("5. ЧИСТАЯ АРИФМЕТИКА УРОНА В СЕКУНДУ ПО БОССУ")
print("=" * 72)
regen_hps = TPS / regen_period(BOSS_REGEN_AMP)
print("регенерация босса: %.2f HP/с (1 HP каждые %d тиков)" % (regen_hps, regen_period(BOSS_REGEN_AMP)))
print()
print("%-10s %-14s %-14s %-14s" % ("мощность", "урон/выстрел", "DPS брутто", "DPS за вычетом регена"))
for power in range(1, 6):
    per_shot = after_resistance(blaster_damage(power), BOSS_RESIST_AMP)
    dps = per_shot / (blaster_cooldown(power) / TPS) * HIT_PLAYER_SHOT
    print("%-10d %-14s %-14s %-14s" % (
        power,
        "%.1f HP" % per_shot,
        "%.2f HP/с" % dps,
        "%.2f HP/с" % (dps - regen_hps),
    ))

with open("/home/claude/build/ttk.txt", "w") as f:
    f.write(",".join("%.1f" % t for t in ttk_by_power))
