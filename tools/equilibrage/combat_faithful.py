"""Combat de gardien fidèle aux règles du moteur Android.

Ce module complète `balance_sim.simulate` avec les mécaniques du pack
Gardiens 2.0 :

- pression à deux paliers (2/3 PV puis 50 % PV) ;
- ATQ du gardien multipliée par 1,40 puis 1,18 ;
- heal cut 50 % puis 75 % sur le vol de vie et la régénération ;
- ondes de choc télégraphiées (13 % puis 18 % des PV max, DR à moitié) ;
- heal lock de 3 s après une capacité ou une onde ;
- auto-ration à 40 % des PV (30 % au palier 81 et plus), réduite à 33,75 % PV sous pression pleine, une fois par combat ;
- potions de soin avec cooldown global de 3 s, élixir à 15 s et heal cut
  plafonné à 40 % pour les soins manuels ;
- phases du gardien 100 (+15 % ATQ à 66 % et 33 %) ;
- phases du boss final 500 (+8 %/+12 % ATQ, capacités plus rapides).

Le module est volontairement séparé de `balance_sim.py` : les anciens
résultats et la CLI de calibration restent comparables, tandis que
`progression_sim_500.py` utilise ce modèle pour mesurer la progression.

Hypothèses de modélisation encore simplifiées :

- la ferveur part à 100 et n'est pas modélisée hors combat ;
- une potion de soin représente 30 % des PV max (Potion de soin) ;
- un élixir représente 100 % des PV max ;
- le joueur utilise ses soins selon une politique simple (élixir sous 28 %,
  potion sous 40 %, cooldowns respectés) ;
- les buffs de consommables (ATQ, VIT, critique, vol de vie) ne sont pas
  simulés, seuls les soins et l'attaque de départ le sont.
"""

from __future__ import annotations

import random

from balance_constants import TARGET
from balance_sim import (
    Build,
    Enemy,
    Result,
    Rule,
    _apply_build_modifiers,
    merge_results,
)

FINAL_FLOOR = int(TARGET["ENDGAME_FINAL_FLOOR"])
PRESSURE_THRESHOLD = TARGET["BOSS_PRESSURE_THRESHOLD"]
PRESSURE_RAMP_END = int(TARGET["BOSS_PRESSURE_RAMP_END"])
PRESSURE_ATK = TARGET["BOSS_PRESSURE_ATK_MULT"]
PRESSURE_HEAL_CUT = TARGET["BOSS_PRESSURE_HEAL_CUT"]
PRESSURE_STAGE2_THRESHOLD = TARGET["BOSS_PRESSURE_STAGE2_THRESHOLD"]
PRESSURE_STAGE2_ATK = TARGET["BOSS_PRESSURE_STAGE2_ATK_MULT"]
PRESSURE_STAGE2_HEAL_CUT = TARGET["BOSS_PRESSURE_STAGE2_HEAL_CUT"]
PRESSURE_BURST_1 = TARGET["BOSS_PRESSURE_BURST_1"]
PRESSURE_BURST_2 = TARGET["BOSS_PRESSURE_BURST_2"]
BURST_DELAY = TARGET["BOSS_BURST_DELAY_MS"] / 1000.0
HEAL_LOCK = TARGET["BOSS_HEAL_LOCK_MS"] / 1000.0
AUTO_RATION_THRESHOLD = TARGET["AUTO_RATION_THRESHOLD"]
AUTO_RATION_THRESHOLD_FULL = TARGET["AUTO_RATION_THRESHOLD_FULL"]
AUTO_RATION_FULL_FLOOR = int(TARGET["BOSS_PRESSURE_RAMP_END"])
AUTO_RATION_HEAL = TARGET["AUTO_RATION_HEAL"]
AUTO_RATION_PRESSURE = TARGET["AUTO_RATION_PRESSURE_MULT"]
HEAL_COOLDOWN = TARGET["HEAL_COOLDOWN_MS"] / 1000.0
ELIXIR_COOLDOWN = TARGET["ELIXIR_COOLDOWN_MS"] / 1000.0
POTION_HEAL_CUT_CAP = TARGET["POTION_HEAL_CUT_CAP"]
POTION_HEAL = 0.30
ELIXIR_HEAL = 1.0
LIFESTEAL_CAP = TARGET["LIFESTEAL_PER_SECOND_CAP"]
CRIT_CAP = TARGET["CRIT_CAP"]
HERO_MIN_INTERVAL = TARGET["HERO_MIN_INTERVAL_MS"] / 1000.0
DAMAGE_REDUCTION_CAP = TARGET["DAMAGE_REDUCTION_CAP"]


def simulate(
    build: Build,
    enemy: Enemy,
    runs: int = 200,
    max_seconds: float = 180.0,
    seed: int = 42,
    potion: str = "",
    rule: Rule = Rule(),
    start_hp: float | None = None,
    boss_floor: int = 0,
    heal_potions: int = 0,
    elixirs: int = 0,
    potion_policy: bool = True,
    pressure_model: bool = True,
    potion_cooldowns: bool = True,
    pressure_ramp_end: int = PRESSURE_RAMP_END,
) -> Result:
    build = _apply_build_modifiers(build, rule, potion)
    rng = random.Random(seed)
    wins = 0
    times: list[float] = []
    hp_left: list[float] = []
    rations: list[int] = []
    damage_taken: list[float] = []
    hero_hits: list[int] = []
    enemy_hits: list[int] = []
    win_times: list[float] = []
    loss_times: list[float] = []
    heal_potions_used: list[int] = []
    elixirs_used: list[int] = []

    pressure_enabled = (
        pressure_model and enemy.is_boss and boss_floor > 0
    )
    chapter_boss = pressure_model and boss_floor == 100
    final_boss = boss_floor >= FINAL_FLOOR
    if not pressure_enabled:
        pressure_ramp = 0.0
    elif pressure_ramp_end > 1:
        pressure_ramp = min(
            1.0,
            max(0.0, (boss_floor - 1) / (pressure_ramp_end - 1)),
        )
    else:
        pressure_ramp = 1.0
    p_atk_1 = 1.0 + (PRESSURE_ATK - 1.0) * pressure_ramp
    p_atk_2 = 1.0 + (PRESSURE_STAGE2_ATK - 1.0) * pressure_ramp
    p_cut_1 = PRESSURE_HEAL_CUT * pressure_ramp
    p_cut_2 = PRESSURE_STAGE2_HEAL_CUT * pressure_ramp
    p_burst_1 = PRESSURE_BURST_1 * pressure_ramp
    p_burst_2 = PRESSURE_BURST_2 * pressure_ramp
    p_lock = HEAL_LOCK * pressure_ramp
    p_ration = 1.0 - (1.0 - AUTO_RATION_PRESSURE) * pressure_ramp
    ration_threshold = (
        AUTO_RATION_THRESHOLD_FULL
        if boss_floor >= AUTO_RATION_FULL_FLOOR
        else AUTO_RATION_THRESHOLD
    )

    for _ in range(runs):
        hp = build.hp if start_hp is None else min(start_hp, build.hp)
        enemy_hp = enemy.hp
        ferveur = build.ferveur
        t = 0.0
        hero_timer = 0.0
        enemy_timer = enemy.interval
        ability_timer = enemy.ability_first
        shield_until = -1.0
        vulnerable_until = -1.0
        vit_until = -1.0
        ration_used = False
        taken = 0.0
        hero_swings = 0
        enemy_swings = 0
        lifesteal_budget = 0.0

        # État de pression, phases et soins.
        pressure_triggered = False
        pressure_stage2 = False
        heal_cut = 0.0
        pressure_atk = 1.0
        phase = 0
        phase_atk = 1.0
        burst_pending = False
        burst_delay = 0.0
        burst_pct = 0.0
        heal_lock = 0.0
        heal_cd = 0.0
        elixir_cd = 0.0
        potions_left = max(0, heal_potions)
        elixirs_left = max(0, elixirs)
        heal_used = 0
        elixir_used = 0

        def crit_chance() -> float:
            return min(CRIT_CAP / 100.0, (build.crit + ferveur * 0.02) / 100.0)

        def attack_interval() -> float:
            vit = build.vit * (0.75 if t < vit_until else 1.0)
            return max(
                HERO_MIN_INTERVAL,
                1.0 / (vit * (1.0 + 0.004 * ferveur)),
            )

        def enemy_damage(multiplier: float) -> float:
            steps = 0
            if enemy.enrage_after > 0 and t >= enemy.enrage_after:
                steps = int((t - enemy.enrage_after) / enemy.enrage_step) + 1
            enrage = 1.0 + min(enemy.enrage_cap, steps * enemy.enrage_pct)
            raw = (
                enemy.atk
                * multiplier
                * pressure_atk
                * phase_atk
                * enrage
                * (0.9 + rng.random() * 0.1)
            )
            return raw * (1.0 - build.damage_reduction) * (
                1.0 + build.damage_taken + (0.15 if t < vulnerable_until else 0.0)
            )

        def record_loss() -> None:
            loss_times.append(t)
            times.append(t)
            hp_left.append(0.0)
            rations.append(1 if ration_used else 0)
            damage_taken.append(taken)
            hero_hits.append(hero_swings)
            enemy_hits.append(enemy_swings)
            heal_potions_used.append(heal_used)
            elixirs_used.append(elixir_used)

        def record_win() -> None:
            nonlocal wins
            wins += 1
            win_times.append(t)
            times.append(t)
            hp_left.append(hp)
            rations.append(1 if ration_used else 0)
            damage_taken.append(taken)
            hero_hits.append(hero_swings)
            enemy_hits.append(enemy_swings)
            heal_potions_used.append(heal_used)
            elixirs_used.append(elixir_used)

        def use_heals() -> None:
            nonlocal hp, potions_left, elixirs_left, heal_cd, elixir_cd
            nonlocal heal_used, elixir_used
            if not potion_policy or hp <= 0.0:
                return
            factor = 1.0 - min(heal_cut, POTION_HEAL_CUT_CAP)
            if (
                elixirs_left > 0
                and (
                    not potion_cooldowns
                    or (heal_cd <= 0.0 and elixir_cd <= 0.0)
                )
                and hp < build.hp * 0.28
            ):
                hp = min(build.hp, hp + build.hp * ELIXIR_HEAL * factor)
                elixirs_left -= 1
                elixir_used += 1
                if potion_cooldowns:
                    elixir_cd = ELIXIR_COOLDOWN
                    heal_cd = max(heal_cd, HEAL_COOLDOWN)
            elif (
                potions_left > 0
                and (not potion_cooldowns or heal_cd <= 0.0)
                and hp < build.hp * 0.40
            ):
                hp = min(build.hp, hp + build.hp * POTION_HEAL * factor)
                potions_left -= 1
                heal_used += 1
                if potion_cooldowns:
                    heal_cd = HEAL_COOLDOWN

        def check_phase() -> None:
            nonlocal phase, phase_atk, ability_timer
            if not enemy.is_boss or enemy_hp <= 0.0:
                return
            if chapter_boss:
                if phase == 0 and enemy_hp < enemy.hp * 0.66:
                    phase = 1
                    phase_atk *= 1.15
                elif phase == 1 and enemy_hp < enemy.hp * 0.33:
                    phase = 2
                    phase_atk *= 1.15
            elif final_boss:
                if phase == 0 and enemy_hp < enemy.hp * 0.66:
                    phase = 1
                    phase_atk *= 1.08
                    ability_timer = min(ability_timer, 2.5)
                elif phase == 1 and enemy_hp < enemy.hp * 0.33:
                    phase = 2
                    phase_atk *= 1.12
                    ability_timer = min(ability_timer, 1.5)

        def check_pressure() -> None:
            nonlocal pressure_triggered, pressure_stage2
            nonlocal heal_cut, pressure_atk, burst_pending, burst_delay, burst_pct
            if not pressure_enabled or enemy_hp <= 0.0:
                return
            if not pressure_triggered and enemy_hp < enemy.hp * PRESSURE_THRESHOLD:
                pressure_triggered = True
                heal_cut = p_cut_1
                pressure_atk = p_atk_1
                burst_pending = True
                burst_delay = BURST_DELAY
                burst_pct = p_burst_1
            elif (
                pressure_triggered
                and not pressure_stage2
                and enemy_hp < enemy.hp * PRESSURE_STAGE2_THRESHOLD
            ):
                pressure_stage2 = True
                heal_cut = p_cut_2
                if not final_boss:
                    pressure_atk = p_atk_1 * p_atk_2
                burst_pending = True
                burst_delay = BURST_DELAY
                burst_pct = p_burst_2

        def apply_burst() -> None:
            nonlocal hp, taken, heal_lock, burst_pending
            dmg = (
                build.hp
                * burst_pct
                * (1.0 - build.damage_reduction * 0.5)
                * (1.0 + build.damage_taken)
            )
            hp -= dmg
            taken += dmg
            heal_lock = max(heal_lock, p_lock)
            burst_pending = False

        while t < max_seconds:
            dt = 0.01
            t += dt
            hero_timer -= dt
            enemy_timer -= dt
            ability_timer -= dt
            heal_lock = max(0.0, heal_lock - dt)
            heal_cd = max(0.0, heal_cd - dt)
            elixir_cd = max(0.0, elixir_cd - dt)

            lifesteal_cap = build.hp * LIFESTEAL_CAP * (1.0 - heal_cut)
            lifesteal_budget = min(
                lifesteal_cap, lifesteal_budget + lifesteal_cap * dt
            )

            if enemy.regen_rate > 0 and enemy_hp < enemy.hp:
                enemy_hp = min(
                    enemy.hp, enemy_hp + enemy.hp * enemy.regen_rate * dt
                )

            if burst_pending:
                burst_delay -= dt
                if burst_delay <= 0.0:
                    apply_burst()
                    if hp <= 0.0:
                        record_loss()
                        break
                    use_heals()

            check_phase()
            check_pressure()

            if enemy.ability and ability_timer <= 0.0:
                if enemy.ability == "regen":
                    enemy_hp = min(
                        enemy.hp, enemy_hp + enemy.hp * enemy.ability_heal
                    )
                elif enemy.ability == "shield":
                    shield_until = t + enemy.shield_duration
                else:
                    ability_mult = enemy.ability_mult
                    if enemy.ability in ("verdict", "jugement"):
                        ability_mult = 2.0 if phase == 0 else 1.5 if phase == 1 else 1.8
                    dmg = enemy_damage(ability_mult)
                    hp -= dmg
                    taken += dmg
                    if enemy.ability_leech:
                        enemy_hp = min(
                            enemy.hp, enemy_hp + dmg * enemy.ability_leech
                        )
                    if enemy.ability_heal:
                        enemy_hp = min(
                            enemy.hp, enemy_hp + enemy.hp * enemy.ability_heal
                        )
                    if enemy.ability == "edit":
                        shield_until = t + 2.5
                    if enemy.ability_vulnerable:
                        vulnerable_until = (
                            t + enemy.ability_vulnerable_ms / 1000.0
                        )
                    if enemy.ability_vit:
                        vit_until = t + enemy.ability_vit_ms / 1000.0
                    if enemy.ability_ferveur:
                        ferveur = max(0.0, ferveur - enemy.ability_ferveur)
                    if enemy.ability in ("verdict", "jugement") and phase == 2:
                        enemy_hp = min(
                            enemy.hp, enemy_hp + enemy.hp * 0.015
                        )
                    if hp <= 0.0:
                        record_loss()
                        break
                heal_lock = max(heal_lock, p_lock)
                ability_timer = enemy.ability_period
                if final_boss:
                    ability_timer = (
                        5.8 if phase >= 2 else 6.5 if phase == 1 else ability_timer
                    )
                use_heals()

            if hero_timer <= 0.0:
                hero_swings += 1
                dmg = build.atk * (0.9 + rng.random() * 0.2)
                if enemy.is_boss:
                    dmg *= 1.0 + build.boss_damage
                crit = rng.random() < crit_chance()
                if crit:
                    dmg *= 1.6 + build.crit_damage
                if t < shield_until:
                    dmg *= 1.0 - enemy.shield_reduction
                enemy_hp -= dmg
                if build.lifesteal > 0.0 and heal_lock <= 0.0:
                    heal = min(dmg * build.lifesteal, lifesteal_budget)
                    before = hp
                    hp = min(build.hp, hp + heal)
                    lifesteal_budget = max(
                        0.0, lifesteal_budget - (hp - before)
                    )
                hero_timer += attack_interval()
                if enemy_hp <= 0.0:
                    record_win()
                    break
                check_phase()
                check_pressure()

            if enemy_timer <= 0.0:
                enemy_swings += 1
                dmg = enemy_damage(1.0)
                hp -= dmg
                taken += dmg
                enemy_timer += enemy.interval
                if hp <= 0.0:
                    record_loss()
                    break
                if (
                    not ration_used
                    and build.rations > 0
                    and hp < build.hp * ration_threshold
                ):
                    ration_used = True
                    ration_heal = build.hp * AUTO_RATION_HEAL
                    if heal_cut > 0.0:
                        ration_heal *= p_ration
                    hp = min(build.hp, hp + ration_heal)
                use_heals()

            if heal_lock <= 0.0:
                regen_s = (
                    build.hp * 0.006 * (1.0 + 0.008 * ferveur)
                    + max(0.0, build.regen - 0.6)
                ) / 3.0
                hp = min(build.hp, hp + regen_s * (1.0 - heal_cut) * dt)

        else:
            loss_times.append(max_seconds)
            times.append(max_seconds)
            hp_left.append(hp)
            rations.append(1 if ration_used else 0)
            damage_taken.append(taken)
            hero_hits.append(hero_swings)
            enemy_hits.append(enemy_swings)
            heal_potions_used.append(heal_used)
            elixirs_used.append(elixir_used)

    return Result(
        runs=runs,
        wins=wins,
        avg_time=sum(times) / len(times) if times else 0.0,
        avg_hp_left=sum(hp_left) / len(hp_left) if hp_left else 0.0,
        avg_rations=sum(rations) / len(rations) if rations else 0.0,
        avg_damage_taken=sum(damage_taken) / len(damage_taken) if damage_taken else 0.0,
        avg_hero_hits=sum(hero_hits) / len(hero_hits) if hero_hits else 0.0,
        avg_enemy_hits=sum(enemy_hits) / len(enemy_hits) if enemy_hits else 0.0,
        ttk=sum(win_times) / len(win_times) if win_times else None,
        ttd=sum(loss_times) / len(loss_times) if loss_times else None,
        avg_heal_potions=sum(heal_potions_used) / len(heal_potions_used) if heal_potions_used else 0.0,
        avg_elixirs=sum(elixirs_used) / len(elixirs_used) if elixirs_used else 0.0,
    )


def simulate_mixed(
    build: Build,
    variants: list[tuple[float, Enemy]],
    runs: int,
    potion: str,
    rule: Rule,
    seed: int = 42,
    *,
    boss_floor: int = 0,
    heal_potions: int = 0,
    elixirs: int = 0,
    pressure_model: bool = True,
    potion_cooldowns: bool = True,
    pressure_ramp_end: int = PRESSURE_RAMP_END,
) -> Result:
    results = []
    allocated = 0
    for i, (weight, enemy) in enumerate(variants):
        n = (
            max(1, round(runs * weight))
            if i < len(variants) - 1
            else max(1, runs - allocated)
        )
        allocated += n
        results.append(
            simulate(
                build,
                enemy,
                n,
                seed=seed + i * 17,
                potion=potion,
                rule=rule,
                boss_floor=boss_floor,
                heal_potions=heal_potions,
                elixirs=elixirs,
                pressure_model=pressure_model,
                potion_cooldowns=potion_cooldowns,
                pressure_ramp_end=pressure_ramp_end,
            )
        )
    return merge_results(results)
