#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
Проверка логики RiftPortal.transport на зацикливание.

Воспроизводим ровно то, что делает код:
  - портал имеет хитбокс 2 x 3 и стоит в центре своего блока;
  - точка прибытия = Vec3.atBottomCenterOf(targetPos) + (0, 0.3, 0);
  - после прыжка сущности ставится кулдаун gameTime + 60 тиков;
  - каждый тик портал собирает всех в своём хитбоксе и телепортирует тех,
    у кого кулдаун истёк.
"""

COOLDOWN = 60
PORTAL_W = 2.0
PORTAL_H = 3.0


class Portal:
    def __init__(self, name, pos):
        self.name = name
        self.pos = pos                      # (x, y, z) блока
        self.target = None

    def centre(self):
        return (self.pos[0] + 0.5, self.pos[1], self.pos[2] + 0.5)

    def contains(self, point):
        cx, cy, cz = self.centre()
        half = PORTAL_W / 2.0 + 0.3         # inflate(0.3) как в коде
        return (abs(point[0] - cx) <= half
                and cy - 0.3 <= point[1] <= cy + PORTAL_H + 0.3
                and abs(point[2] - cz) <= half)

    def arrival(self):
        """Куда код кладёт сущность: центр блока-цели плюс 0.3 по Y."""
        return (self.target[0] + 0.5, self.target[1] + 0.3, self.target[2])


class Entity:
    def __init__(self, name, pos, walks_away=False):
        self.name = name
        self.pos = pos
        self.cooldown_until = 0
        self.walks_away = walks_away
        self.jumps = 0


def simulate(entity, portals, ticks, refresh_cooldown):
    """refresh_cooldown=True — предлагаемая правка: пока сущность внутри, кулдаун продлевается."""
    log = []
    for tick in range(ticks):
        for portal in portals:
            if portal.target is None:
                continue
            if not portal.contains(entity.pos):
                continue

            if tick < entity.cooldown_until:
                if refresh_cooldown:
                    entity.cooldown_until = tick + COOLDOWN
                continue

            entity.pos = portal.arrival()
            entity.cooldown_until = tick + COOLDOWN
            entity.jumps += 1
            log.append((tick, portal.name))
            break

        # ходячие уходят из портала через секунду после прибытия
        if entity.walks_away and entity.jumps > 0 and tick % 97 == 0:
            entity.pos = (entity.pos[0] + 4.0, entity.pos[1], entity.pos[2])

    return log


def report(title, entity_factory, refresh):
    a = Portal("A", (100, 64, 100))
    b = Portal("B", (-200, 70, 350))
    a.target = b.pos
    b.target = a.pos

    entity = entity_factory()
    log = simulate(entity, [a, b], ticks=20 * 30, refresh_cooldown=refresh)

    print("  %-34s прыжков за 30 с: %-4d" % (title, entity.jumps), end="")
    if log:
        first = ", ".join("%.1fс->%s" % (t / 20.0, p) for t, p in log[:6])
        print("  [%s%s]" % (first, " ..." if len(log) > 6 else ""))
    else:
        print("  [ни одного]")


print("=" * 74)
print("ПОВЕДЕНИЕ СЕЙЧАС (кулдаун не продлевается)")
print("=" * 74)
report("брошенный предмет (не двигается)", lambda: Entity("item", (100.5, 64.0, 100.5)), refresh=False)
report("игрок стоит на месте", lambda: Entity("player", (100.5, 64.0, 100.5)), refresh=False)
report("игрок отходит от портала", lambda: Entity("player", (100.5, 64.0, 100.5), walks_away=True), refresh=False)

print()
print("=" * 74)
print("С ПРЕДЛАГАЕМОЙ ПРАВКОЙ (кулдаун продлевается, пока сущность внутри)")
print("=" * 74)
report("брошенный предмет (не двигается)", lambda: Entity("item", (100.5, 64.0, 100.5)), refresh=True)
report("игрок стоит на месте", lambda: Entity("player", (100.5, 64.0, 100.5)), refresh=True)
report("игрок отходит от портала", lambda: Entity("player", (100.5, 64.0, 100.5), walks_away=True), refresh=True)

print()
print("Точка прибытия = центр блока портала-напарника, то есть ровно внутри")
print("его хитбокса 2x3. Пока кулдаун не продлевается, всё, что не отошло")
print("в сторону за 3 секунды, улетает обратно — и так по кругу.")
