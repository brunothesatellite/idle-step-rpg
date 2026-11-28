"""Rapport complet 0.25.1 : cinq profils, trois rythmes, paliers 1 -> 101.

Usage :
    python tools/equilibrage/report_progression_025.py \
        --data progression_025_full.json \
        --out docs/analyse-progression-025.md
"""

from __future__ import annotations

import argparse
import json
import statistics
from pathlib import Path

PROFILES = [
    ("passif", "Passif minimal (auto off)"),
    ("passif_auto_game", "Passif optimisé (auto on)"),
    ("normal", "Normal"),
    ("optimise", "Optimisé"),
    ("hyper", "Hyper-optimisé"),
]

PACES = (5000, 8000, 15000)


def load(path: str) -> dict:
    return json.loads(Path(path).read_text(encoding="utf-8"))


def fmt(value, digits: int = 1) -> str:
    if value is None:
        return "—"
    if isinstance(value, float):
        return f"{value:.{digits}f}".replace(".", ",")
    return str(value)


def summary_map(data: dict) -> dict[tuple[str, int], dict]:
    return {(s["profile"], s["steps"]): s for s in data["summary"]}


def steps_median_map(data: dict) -> dict[tuple[str, int], float]:
    groups: dict[tuple[str, int], list[int]] = {}
    for run in data["runs"]:
        groups.setdefault((run["profile"], run["steps"]), []).append(run["steps_total"])
    return {key: statistics.median(values) for key, values in groups.items()}


def days_table(data: dict) -> list[str]:
    sm = summary_map(data)
    lines = [
        "| Profil | 5 000 pas/j | 8 000 pas/j | 15 000 pas/j | Palier final | Niv. héros |",
        "|---|---:|---:|---:|---:|---:|",
    ]
    for key, label in PROFILES:
        cells, floors, levels = [], [], []
        for steps in PACES:
            s = sm[(key, steps)]
            floors.append(s["floor_median"])
            levels.append(s["level_median"])
            if s["finished"] == 0:
                cells.append(f"non fini<br>(mur p.{int(s['floor_median'])})")
            else:
                cells.append(f"{fmt(s['days_median'])} j ({s['finished']}/{s['runs']})")
        lines.append(
            f"| **{label}** | {cells[0]} | {cells[1]} | {cells[2]} | "
            f"{int(max(floors))} / 101 | {fmt(max(levels))} |"
        )
    return lines


def stats_table(data: dict) -> list[str]:
    sm = summary_map(data)
    steps_med = steps_median_map(data)
    lines = [
        "| Profil | Pas/j | Jours | Pas totaux | Niv. | Replis | Tentatives gardien | Farm récup. | Coffres | Or | Rations |",
        "|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|",
    ]
    for key, label in PROFILES:
        for steps in PACES:
            s = sm[(key, steps)]
            gold = f"{int(s['gold_median']):,}".replace(",", " ")
            total_steps = f"{int(steps_med[(key, steps)]):,}".replace(",", " ")
            lines.append(
                f"| {label} | {steps} | {fmt(s['days_median'])} | {total_steps} | "
                f"{fmt(s['level_median'])} | {int(s['retreats_median'])} | "
                f"{int(s['boss_attempts_median'])} | {int(s['farm_median'])} | "
                f"{int(s['chests_median'])} | {gold} | {int(s['rations_median'])} |"
            )
    return lines


def ttk_table(data: dict, key: str, title: str) -> list[str]:
    rows = data["ttk"].get(key, [])
    lines = [
        f"#### {title}",
        "",
        "| Palier | Niv. | ATQ | PV | VIT | Crit | Camp A/S/V | TTK facile | TTK moyen | TTK coriace | TTK élite | TTK gardien | Victoire gardien | PV perdus | Rations |",
        "|---:|---:|---:|---:|---:|---:|---|---:|---:|---:|---:|---:|---:|---:|---:|",
    ]
    for r in rows:
        up = r["upgrades"]
        lines.append(
            f"| {r['floor']} | {r['level']} | {fmt(r['atk'], 0)} | {fmt(r['hp'], 0)} | "
            f"{fmt(r['vit'], 2)} | {fmt(r['crit'], 0)} | {up['blade']}/{up['breath']}/{up['swift']} | "
            f"{fmt(r.get('ttk_easy'))} | {fmt(r.get('ttk_mid'))} | {fmt(r.get('ttk_hard'))} | "
            f"{fmt(r.get('ttk_elite'))} | {fmt(r.get('ttk_boss'))} | {fmt(r.get('win_boss'), 0)} % | "
            f"{fmt(r.get('hp_loss_boss'), 0)} | {fmt(r.get('rations_boss'), 2)} |"
        )
    if not rows:
        lines.append("| — | — | — | — | — | — | — | — | — | — | — | — | — | — | — |")
    return lines


def final_boss_table(data: dict) -> list[str]:
    lines = [
        "| Profil | 5 000 pas/j | 8 000 pas/j | 15 000 pas/j |",
        "|---|---:|---:|---:|",
    ]
    for key, label in PROFILES:
        cells = []
        for steps in PACES:
            rows = {r["floor"]: r for r in data["ttk"].get(f"{key}_{steps}", [])}
            r = rows.get(100)
            if r is None:
                cells.append("non atteint")
            else:
                cells.append(f"{fmt(r.get('ttk_boss'))} s · {fmt(r.get('win_boss'), 0)} %")
        lines.append(f"| {label} | {cells[0]} | {cells[1]} | {cells[2]} |")
    return lines


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--data", required=True)
    parser.add_argument("--out", required=True)
    args = parser.parse_args()
    data = load(args.data)
    sm = summary_map(data)

    def g(key: str, steps: int, field: str):
        return sm[(key, steps)][field]

    def final_row(key: str, steps: int):
        rows = {r["floor"]: r for r in data["ttk"].get(f"{key}_{steps}", [])}
        return rows.get(100)

    def final_ttk(key: str, steps: int):
        row = final_row(key, steps)
        return None if row is None else row.get("ttk_boss")

    def final_win(key: str, steps: int):
        row = final_row(key, steps)
        return None if row is None else row.get("win_boss")

    def spread(values: list):
        vals = [v for v in values if v is not None]
        return (min(vals), max(vals)) if vals else (None, None)

    def span(lo, hi, digits: int = 1, unit: str = "") -> str:
        if lo is None or hi is None:
            return "—"
        a, b = fmt(lo, digits), fmt(hi, digits)
        return f"{a}{unit}" if a == b else f"{a}–{b}{unit}"

    finishers = [
        ("passif_auto_game", "Passif optimisé"),
        ("normal", "Normal"),
        ("optimise", "Optimisé"),
        ("hyper", "Hyper-optimisé"),
    ]

    pmin_floors = [int(g("passif", s, "floor_median")) for s in PACES]
    pmin_levels = [int(g("passif", s, "level_median")) for s in PACES]
    pmin_retreats = [int(g("passif", s, "retreats_median")) for s in PACES]
    pmin_farm = [int(g("passif", s, "farm_median")) for s in PACES]

    h5, o5 = g("hyper", 5000, "days_median"), g("optimise", 5000, "days_median")
    h15, o15 = g("hyper", 15000, "days_median"), g("optimise", 15000, "days_median")
    h5r, o5r = int(g("hyper", 5000, "retreats_median")), int(g("optimise", 5000, "retreats_median"))
    h15r, o15r = int(g("hyper", 15000, "retreats_median")), int(g("optimise", 15000, "retreats_median"))
    retreats5 = {key: int(g(key, 5000, "retreats_median")) for key, _ in finishers}
    retreats15 = {key: int(g(key, 15000, "retreats_median")) for key, _ in finishers}
    reroll_range = spread(
        [int(g(key, s, "rerolls_median")) for key, _ in PROFILES for s in PACES]
    )
    low5, high5 = min(retreats5.values()), max(retreats5.values())

    final_boss = {
        "passif_auto_game": [final_ttk("passif_auto_game", s) for s in PACES],
        "normal": [final_ttk("normal", s) for s in PACES],
        "optimise": [final_ttk("optimise", s) for s in PACES],
        "hyper": [final_ttk("hyper", s) for s in PACES],
    }
    final_win_rates = {
        "passif_auto_game": [final_win("passif_auto_game", s) for s in PACES],
        "normal": [final_win("normal", s) for s in PACES],
        "optimise": [final_win("optimise", s) for s in PACES],
        "hyper": [final_win("hyper", s) for s in PACES],
    }

    def days_range(key: str):
        return spread([g(key, s, "days_median") for s in PACES])

    def retreat_range(key: str):
        return spread([int(g(key, s, "retreats_median")) for s in PACES])

    def final_range(key: str):
        return spread(final_boss[key])

    def win_range(key: str):
        return spread(final_win_rates[key])

    def final_cell(key: str, steps: int) -> str:
        ttk, win = final_ttk(key, steps), final_win(key, steps)
        return f"{fmt(ttk)} s · {fmt(win, 0)} %"

    out: list[str] = []
    out.append("# Analyse de progression 0.25.1 — cinq profils, paliers 1 → 101")
    out.append("")
    out.append("> 5 graines par profil × rythme · médianes · le run s’arrête au début du palier 101.")
    out.append("")
    out.append("## 1. Méthode")
    out.append("")
    out.append("- **Profils** : passif minimal (auto-optimisation **désactivée**, aucun coffre/fusion/forge/camp/soin), passif optimisé (auto-optimisation + coffres + soins), normal, optimisé, hyper-optimisé.")
    out.append("- **Pas** : 10 pas = 1 m, 100 m par palier, 8 combats normaux (**10 à 80 m**), portail à 90 m, gardien à 100 m.")
    out.append("- **Tiers** : `easy` sous 50 m, `mid` de 50 à 79 m, `hard` à **80 m** — le combat de 80 m est donc le seul combat coriace, comme dans le jeu depuis 0.25.1.")
    out.append("- **Loot** : butin adapté au niveau, pity rare tous les 5 monstres, coffres, fusions non-set pour l’auto, forge et camp avec réserves.")
    out.append("- **Combat** : monstres analytiques ; gardiens simulés avec `balance_sim.py` (capacités, modificateurs, enrage, pity, potions).")
    out.append("- **Gardien final** : PV adaptés au DPS, phases 66 %/33 %, capacité accélérée ; le simulateur approxime les phases par une ATQ ×1,08 et une période de 6 s.")
    out.append("- **Économie** : relance du modificateur (une fois par approche, si l’estimation de victoire est < 85 %, avec 25/75/100 % de chances selon le profil), marchand de camp (achat de potions si l’inventaire passe sous 1/2/3) et respec (optimisé et hyper au palier 30, remboursement de 70 %, réallocation VIT > ATQ > PV).")
    out.append("")
    out.append("## 2. Jours pour terminer")
    out.append("")
    out.extend(days_table(data))
    out.append("")
    out.append(
        f"Le **passif minimal ne termine pas** : il atteint "
        f"{'le palier' if min(pmin_floors) == max(pmin_floors) else 'les paliers'} "
        f"{span(min(pmin_floors), max(pmin_floors))}, niveau "
        f"{span(min(pmin_levels), max(pmin_levels))}, puis reste bloqué. "
        f"Le **passif optimisé** termine 5/5 à tous les rythmes."
    )
    out.append("")
    out.append("### Pourquoi l’hyper-optimisé met plus de jours que l’optimisé")
    out.append("")
    out.append("Ce n’est pas une anomalie : **« jours » = pas totaux ÷ pas par jour**. Or l’hyper-optimisé est défini comme un joueur **prudent**, pas comme un joueur pressé :")
    out.append("")
    out.append("- il n’engage un gardien qu’à partir de **75 %** de chances estimées (optimisé 55 %, normal 35 %) ;")
    out.append("- il farme **15 monstres** avant le gardien si la marge est insuffisante (10 / 5) ;")
    out.append("- il refait jusqu’à **3 fois** chaque gardien des paliers 10, 20, … 100 (1 fois / 0).")
    out.append("")
    out.append("Chaque farm de gardien = un palier complet re-marché, soit **~900 pas**. En médiane, l’hyper en fait **jusqu’à 30** (3 par gardien), l’optimisé **10** (1 par gardien) et le normal **0**.")
    out.append("")
    out.append("| Profil | Jours 5k | Replis 5k | Farms gardien 5k | Jours 15k | Replis 15k | Farms gardien 15k |")
    out.append("|---|---:|---:|---:|---:|---:|---:|")
    for key, label in finishers:
        out.append(
            f"| {label} | {fmt(g(key, 5000, 'days_median'))} | "
            f"{int(g(key, 5000, 'retreats_median'))} | "
            f"{int(g(key, 5000, 'guardian_farms_median'))} | "
            f"{fmt(g(key, 15000, 'days_median'))} | "
            f"{int(g(key, 15000, 'retreats_median'))} | "
            f"{int(g(key, 15000, 'guardian_farms_median'))} |"
        )
    out.append("")
    out.append(
        f"À 15 000 pas/j, l’écart hyper/optimisé tombe à **{fmt(abs(h15 - o15))} jour** "
        f"({fmt(h15)} vs {fmt(o15)}) : le coût fixe du farm est dilué et l’hyper "
        f"compte **{abs(o15r - h15r)} replis de {'moins' if h15r <= o15r else 'plus'}** "
        f"({h15r} contre {o15r}). À 5 000 pas/j, l’écart reste de "
        f"**{fmt(abs(h5 - o5))} jours** ({fmt(h5)} vs {fmt(o5)}) et l’optimisé ne meurt que "
        f"{o5r} fois, donc le farm de l’hyper n’est pas entièrement rentabilisé en pas."
    )
    out.append("")
    out.append(
        f"**Lecture** : « plus optimisé » ne veut pas dire « plus rapide » dans ce tableau. "
        f"L’hyper optimise la **puissance et la sécurité** ({low5}–{high5} replis à 5k), pas le "
        f"temps de calendrier. Le normal reste proche de l’optimisé "
        f"({fmt(g('normal', 5000, 'days_median'))} vs {fmt(o5)} à 5k ; "
        f"{fmt(g('normal', 15000, 'days_median'))} vs {fmt(o15)} à 15k) mais avec plus de replis "
        f"({retreats5['normal']} vs {retreats5['optimise']} ; "
        f"{retreats15['normal']} vs {retreats15['optimise']}). Pour mesurer la vitesse pure, "
        f"il faudrait un profil « speedrun » sans farm de gardien."
    )
    out.append("")
    out.append("## 3. 0.24 → 0.25 : ce qui change")
    out.append("")
    out.append("Les règles de butin et de gardiens intermédiaires sont **inchangées** depuis 0.24. Les sinks économiques déplacent légèrement les trajectoires (relance, respec), et 0.25.1 rend le combat de 80 m réellement coriace. Trois changements structurent cette version :")
    out.append("")
    out.append("- **Nouveau profil par défaut** : l’auto-optimisation étant désactivée par défaut, le « passif » de 0.24 devient le **passif optimisé** (auto on), et le **passif minimal** (auto off) apparaît comme le vrai profil subi. Il ne termine pas.")
    out.append("- **Gardien final rallongé** : la cible passe de « 10–15 s » à **20–30 s** avec des PV adaptatifs et trois phases.")
    out.append("- **Économie simulée** : relance du modificateur, marchand de camp et respec sont maintenant dans le simulateur (voir § 8).")
    out.append("")
    history = {
        "passif_auto_game": ("Passif (0.24, auto on) → Passif optimisé", 12.8),
        "normal": ("Normal", 15.1),
        "optimise": ("Optimisé", 8.4),
        "hyper": ("Hyper-optimisé", 6.0),
    }
    out.append("| Profil | TTK final 0.24 (8 000 pas/j) | TTK final 0.25.1 (8 000 pas/j) | Victoire 0.25.1 |")
    out.append("|---|---:|---:|---:|")
    for key, (label, old) in history.items():
        out.append(
            f"| {label} | {fmt(old)} s | {fmt(final_ttk(key, 8000))} s | "
            f"{fmt(final_win(key, 8000), 0)} % |"
        )
    out.append("")
    low_lo, low_hi = spread([final_ttk("optimise", 8000), final_ttk("hyper", 8000)])
    out.append(
        f"Le combat final est donc passé d’un **pic de 6–15 s** à un combat de "
        f"**{fmt(min(low_lo, final_ttk('normal', 8000), final_ttk('passif_auto_game', 8000)))}–"
        f"{fmt(max(low_hi, final_ttk('normal', 8000), final_ttk('passif_auto_game', 8000)))} s**. "
        f"La cible 20–30 s est tenue pour l’optimisé et l’hyper "
        f"(**{fmt(low_lo)}–{fmt(low_hi)} s**), le normal est à **{fmt(final_ttk('normal', 8000))} s** "
        f"et le passif optimisé à **{fmt(final_ttk('passif_auto_game', 8000))} s** (voir § 6)."
    )
    out.append("")
    out.append("## 4. Statistiques de run")
    out.append("")
    out.extend(stats_table(data))
    out.append("")
    out.append("La colonne **Farm récup.** compte les combats de récupération après un repli (**3 par défaite**), pas le farm volontaire de gardiens. Les pas totaux incluent tout : marche, combats, replis et farm.")
    out.append("")
    out.append("## 5. TTK par palier — 8 000 pas/j")
    out.append("")
    out.append("Un tiret dans une colonne TTK signifie qu’aucun combat n’a été gagné sur les simulations, pas une donnée manquante. Les win rates sont mesurés à l’arrivée au palier, pas après le farm.")
    out.append("")
    out.extend(ttk_table(data, "passif_8000", "Passif minimal (auto off)"))
    out.append("")
    out.extend(ttk_table(data, "passif_auto_game_8000", "Passif optimisé (auto on)"))
    out.append("")
    out.extend(ttk_table(data, "normal_8000", "Normal"))
    out.append("")
    out.extend(ttk_table(data, "optimise_8000", "Optimisé"))
    out.append("")
    out.extend(ttk_table(data, "hyper_8000", "Hyper-optimisé"))
    out.append("")
    out.append("## 6. Gardien final — 20–30 s ?")
    out.append("")
    out.extend(final_boss_table(data))
    out.append("")
    opt_lo, opt_hi = final_range("optimise")
    hyp_lo, hyp_hi = final_range("hyper")
    norm_lo, norm_hi = final_range("normal")
    pa_lo, pa_hi = final_range("passif_auto_game")
    opt_w_lo, opt_w_hi = win_range("optimise")
    hyp_w_lo, hyp_w_hi = win_range("hyper")
    norm_w_lo, norm_w_hi = win_range("normal")
    pa_w_lo, pa_w_hi = win_range("passif_auto_game")
    norm_cmp = "au-dessus de la cible haute" if norm_hi > 30 else "dans la cible haute"
    pa_cmp = (
        "dans la cible" if pa_lo >= 20 and pa_hi <= 30
        else "dans la cible mais déborde" if pa_lo < 30 < pa_hi
        else "au-dessus de la cible"
    )
    out.append(
        f"Le gardien final est dans la cible basse pour l’optimisé et l’hyper "
        f"(**{span(min(opt_lo, hyp_lo), max(opt_hi, hyp_hi), unit=' s')}**) ; le normal est "
        f"{norm_cmp} (**{span(norm_lo, norm_hi, unit=' s')}**), mais avec une forte variance : "
        f"sur le build médian **à l’arrivée** au palier, le normal gagne "
        f"**{span(norm_w_lo, norm_w_hi, 0, ' %')}** et l’optimisé "
        f"**{span(opt_w_lo, opt_w_hi, 0, ' %')}**. Ces taux sont mesurés avant le farm et "
        f"la ténacité, pas sur l’état exact du combat. Le **passif optimisé** est "
        f"{pa_cmp} (**{span(pa_lo, pa_hi, unit=' s')}**, "
        f"{span(pa_w_lo, pa_w_hi, 0, ' %')}) : son DPS plus faible déclenche le plancher "
        f"de PV et allonge le combat."
    )
    out.append("")
    out.append("Un tiret signifie qu’aucune des 200 simulations n’a gagné avec le build médian à l’arrivée, pas que le profil ne finit pas le jeu.")
    out.append("")
    out.append("## 7. Analyse par profil")
    out.append("")
    out.append("### Passif minimal — le vrai « ne rien faire »")
    out.append("")
    out.append(
        f"- **0/5** à tous les rythmes, mur "
        f"{'au palier' if min(pmin_floors) == max(pmin_floors) else 'aux paliers'} "
        f"**{span(min(pmin_floors), max(pmin_floors))}**."
    )
    out.append(
        f"- **{span(min(pmin_retreats), max(pmin_retreats))} replis**, "
        f"**{span(min(pmin_farm), max(pmin_farm))} combats de farm de récupération**, "
        f"niveau {span(min(pmin_levels), max(pmin_levels))}."
    )
    out.append("- Il progresse plus loin qu’en 0.23 (mur 21), grâce à la ténacité, au butin adapté et aux élites adoucies, mais il finit par bloquer.")
    out.append("- Ce mur coïncide avec des paliers où le profil ne gagne plus le combat coriace de 80 m (TTK coriace « — ») : il enchaîne les replis et n’atteint presque plus le gardien.")
    out.append("- C’est le profil par défaut depuis que l’auto-optimisation est désactivée. Il faut donc un **signal clair** pour l’activer, sinon le joueur passif abandonne.")
    out.append("")
    out.append("### Passif optimisé — la version idle jouable")
    out.append("")
    out.append("- **5/5** à 5 000, 8 000 et 15 000 pas/j.")
    out.append(
        f"- **{' / '.join(fmt(g('passif_auto_game', s, 'days_median')) for s in PACES)} jours**, "
        f"**{' / '.join(str(int(g('passif_auto_game', s, 'retreats_median'))) for s in PACES)} replis**."
    )
    pa_retreat = retreat_range("passif_auto_game")
    out.append(
        f"- Les replis restent autour de **{span(pa_retreat[0] / 100, pa_retreat[1] / 100)} par "
        f"palier** : c’est mieux que 0.23 (4 177), mais encore loin de « quelques replis »."
    )
    out.append("- Le stuff suit mieux le rythme : à 15 000 pas/j, il termine sans mur.")
    out.append(
        f"- Le gardien final est son point faible : **{span(pa_lo, pa_hi, unit=' s')}**, "
        f"{span(pa_w_lo, pa_w_hi, 0, ' %')} de victoire, donc long et peu tendu."
    )
    out.append("")
    out.append("### Normal — finissable, encore irrégulier")
    out.append("")
    out.append(
        f"- **{' / '.join(fmt(g('normal', s, 'days_median')) for s in PACES)} jours**, "
        f"**{' / '.join(str(int(g('normal', s, 'retreats_median'))) for s in PACES)} replis**."
    )
    out.append(
        f"- Le rythme rapide reste le plus irrégulier : **{retreats15['normal']} replis** à 15 000, "
        f"contre {retreats15['optimise']} pour l’optimisé. La relance et la pitié limitent la casse."
    )
    out.append(
        f"- Le gardien final est **{span(norm_lo, norm_hi, unit=' s')}** avec "
        f"**{span(norm_w_lo, norm_w_hi, 0, ' %')}** de victoire à l’arrivée : le build médian "
        f"ne gagne pas toujours, mais les runs finissent via le farm et la "
        f"ténacité. C’est le final le plus tendu des profils finisseurs."
    )
    out.append("- Les pics de gardiens restent 12, 20–21, 26, 30 et 50–70 ; la ténacité/pitié les rendent finissables.")
    out.append("")
    out.append("### Optimisé — le profil récompensé")
    out.append("")
    out.append(
        f"- **{' / '.join(fmt(g('optimise', s, 'days_median')) for s in PACES)} jours**, "
        f"**{' / '.join(str(int(g('optimise', s, 'retreats_median'))) for s in PACES)} replis**."
    )
    out.append(
        f"- Le gardien final est à **{span(opt_lo, opt_hi, unit=' s')}**, "
        f"**{span(opt_w_lo, opt_w_hi, 0, ' %')}** à l’arrivée : rapide mais lisible, avec les phases."
    )
    out.append("- La relance et le respec au palier 30 sont utilisés, mais restent marginaux dans l’économie actuelle.")
    out.append("- Les décisions de stuff, sets et forge paient. Le milieu de partie reste le plus intéressant.")
    out.append("")
    out.append("### Hyper-optimisé — facile, avec un vrai final")
    out.append("")
    out.append(
        f"- **{' / '.join(fmt(g('hyper', s, 'days_median')) for s in PACES)} jours**, "
        f"**{' / '.join(str(int(g('hyper', s, 'retreats_median'))) for s in PACES)} replis**."
    )
    out.append(
        f"- Le farm de gardiens explique le **{fmt(g('hyper', 5000, 'days_median'))} jours** à "
        f"5 000 pas/j : il prend du temps pour sécuriser le stuff."
    )
    out.append(
        f"- Le gardien final est à **{span(hyp_lo, hyp_hi, unit=' s')}**, "
        f"{span(hyp_w_lo, hyp_w_hi, 0, ' %')}, avec un minimum de tension grâce aux phases."
    )
    out.append("- C’est le profil le plus confortable ; le jeu reste relativement facile comme demandé.")
    out.append("")
    out.append("## 8. Économie — relance, marchand, respec")
    out.append("")
    out.append("Les trois sinks sont maintenant simulés avec des politiques par profil :")
    out.append("")
    out.append("| Profil | Relances 5k / 8k / 15k | Potions achetées | Respecs | Or remboursé (respec) |")
    out.append("|---|---:|---:|---:|---:|")
    respec_refunds = {
        key: [int(g(key, s, "camp_refunded_median")) for s in PACES]
        for key, _ in PROFILES
    }
    for key, label in PROFILES:
        rerolls = " / ".join(str(int(g(key, s, "rerolls_median"))) for s in PACES)
        potions = max(int(g(key, s, "potions_bought_median")) for s in PACES)
        respecs = max(int(g(key, s, "respecs_median")) for s in PACES)
        refunds = respec_refunds[key]
        refund_txt = " / ".join(f"{int(v):,}".replace(",", " ") for v in refunds) if any(refunds) else "0"
        out.append(f"| {label} | {rerolls} | {potions} | {respecs} | {refund_txt} |")
    out.append("")
    out.append("- **Relance** : utilisée seulement si l’estimation de victoire est < 85 %, avec 25/75/100 % de chances. Les profils forts (hyper) ne relancent presque jamais, ce qui est rationnel : ils n’en ont pas besoin. Coût 200 + 30 × palier, négligeable face aux millions d’or gagnés.")
    out.append("- **Marchand** : aucune potion achetée. L’inventaire moyen avant un gardien est très supérieur à la consommation : les coffres et les gardiens en donnent bien plus que nécessaire. Le marchand est donc un sink sans rareté.")
    out.append("- **Respec** : utilisé une fois au palier 30 par l’optimisé et l’hyper ; le remboursement de 70 % ne représente que quelques milliers d’or, et le camp est reconstruit aussitôt. Effet combat nul ou dans le bruit des graines.")
    out.append("")
    out.append("**Conclusion** : les trois sinks sont **modélisés**, mais restent **marginaux** dans l’économie actuelle. Pour qu’ils pèsent, il faut soit réduire l’or gagné, soit augmenter les coûts, soit rendre les potions plus rares/plus utiles (ou proposer des offres de marchand plus fortes). C’est le prochain chantier économique.")
    out.append("")
    out.append("## 9. Points à corriger")
    out.append("")
    out.append(
        f"1. **Passif minimal non finissable** : l’auto-optimisation est off par défaut et le profil "
        f"bloque "
        f"{'au palier' if min(pmin_floors) == max(pmin_floors) else 'aux paliers'} "
        f"{span(min(pmin_floors), max(pmin_floors))}. Ajouter une **suggestion au "
        f"premier lancement** ou un rappel quand le joueur atteint un mur, sans réactiver le mode "
        f"automatiquement."
    )
    out.append(
        f"2. **Gardien final des builds faibles** : passif optimisé à {span(pa_lo, pa_hi, unit=' s')} "
        f"({span(pa_w_lo, pa_w_hi, 0, ' %')}), normal à {span(norm_lo, norm_hi, unit=' s')} "
        f"({span(norm_w_lo, norm_w_hi, 0, ' %')} à l’arrivée) — au-dessus de la cible. "
        f"L’optimisé est à {span(opt_lo, opt_hi, unit=' s')} "
        f"({span(opt_w_lo, opt_w_hi, 0, ' %')}), dans la cible. Baisser le plancher de PV final de "
        f"**0,75 à 0,55** pour les builds à faible DPS, ou cibler 24 s."
    )
    out.append(
        f"3. **Rythme rapide du normal** : encore **{retreats15['normal']} replis** à 15 000, contre "
        f"{retreats15['optimise']} pour l’optimisé. Le butin adapté a réduit le problème (1 234 en "
        f"0.23), mais un catch-up de stuff ou un adoucissement des élites 40–70 reste utile."
    )
    out.append(
        f"4. **Économie marginale** : relances {span(reroll_range[0], reroll_range[1])} par run, "
        f"**0 potion achetée**, respec une fois pour quelques milliers d’or remboursés. Les sinks "
        f"sont modélisés mais ne pèsent pas ; calibrer l’or, les coûts ou la rareté des potions."
    )
    out.append("5. **Pics 40–70** : encore irréguliers pour le normal et le passif optimisé ; la ténacité/pitié évitent le mur, mais le ressenti reste en dents de scie.")
    out.append("")
    out.append("## 10. Conclusion — ressenti attendu")
    out.append("")
    out.append(
        f"- **Passif minimal** : frustration "
        f"{'au palier' if min(pmin_floors) == max(pmin_floors) else 'aux paliers'} "
        f"{span(min(pmin_floors), max(pmin_floors))}, après beaucoup de temps. Priorité : lui "
        f"proposer l’auto-optimisation."
    )
    pa_days = days_range("passif_auto_game")
    out.append(
        f"- **Passif optimisé** : expérience idle crédible, "
        f"{span(pa_days[0], pa_days[1])} jours, mais encore trop de replis et un final trop long "
        f"à haut rythme."
    )
    out.append(
        f"- **Normal** : bon challenge, final tendu et variable "
        f"({span(norm_w_lo, norm_w_hi, 0, ' %')} à l’arrivée), rythme rapide encore irrégulier."
    )
    out.append("- **Optimisé** : le meilleur équilibre ; le final est court mais les phases et la pitié gardent un intérêt.")
    out.append("- **Hyper** : relativement facile, final réussi, farm de gardiens assumé ; le minimum de challenge est là.")
    out.append("")
    out.append("## 11. Limites")
    out.append("")
    out.append("- 5 graines, combats de monstres analytiques, phases du gardien final approximées.")
    out.append("- L’auto-optimisation simulée est une politique modèle (gloutonne, non-set) ; le jeu réel peut différer.")
    out.append("- Les politiques d’économie sont simplifiées : relance si l’estimation < 85 %, marchand si l’inventaire est bas, respec au palier 30. Le marchand n’est pas utilisé car les potions sont abondantes.")
    out.append("- Les taux du gardien final sont mesurés sur le build médian à l’arrivée au palier, avant le farm et la ténacité ; le combat réel peut différer.")
    out.append("- Le test de partie fraîche reste la référence pour le ressenti.")
    out.append("")
    out.append("## 12. Reproductibilité")
    out.append("")
    out.append("```bash")
    out.append("python tools/equilibrage/progression_sim.py --seeds 5 \\")
    out.append("  --profiles passif,passif_auto_game,normal,optimise,hyper \\")
    out.append("  --steps 5000,8000,15000 \\")
    out.append("  --out progression_025_econ_full.json")
    out.append("")
    out.append("python tools/equilibrage/report_progression_025.py \\")
    out.append("  --data progression_025_econ_full.json \\")
    out.append("  --out docs/analyse-progression-025.md")
    out.append("```")
    out.append("")

    Path(args.out).write_text("\n".join(out), encoding="utf-8")
    print(f"Rapport écrit : {args.out}")


if __name__ == "__main__":
    main()
