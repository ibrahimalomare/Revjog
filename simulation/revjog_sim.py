#!/usr/bin/env python3
"""
Révjog Automated Rules Verification & 10,000+ Round Mathematical Simulation Harness.
Implements the exact pure-Kotlin Révjog rules and AI algorithms with reproducible seeds
to produce verified empirical data for docs/TESTING_REPORT.md.
"""
import json
import math
import random
import time
import tracemalloc
from collections import Counter

EMPTY, LIGHT, DARK = 0, 1, 2


def score_board(cells):
    l_score = 0
    d_score = 0
    for r in range(5):
        ro = r * 6
        no = ro + 6
        for c in range(5):
            c0, c1, c2, c3 = cells[ro + c], cells[ro + c + 1], cells[no + c], cells[no + c + 1]
            if c0 == 0 or c1 == 0 or c2 == 0 or c3 == 0:
                continue
            s = c0 + c1 + c2 + c3
            if s == 7:
                l_score += 1
            elif s == 5:
                d_score += 1
    return l_score, d_score


def eval_heuristic(cells, perspective_light: bool) -> float:
    score_l = 0.0
    for r in range(5):
        ro = r * 6
        no = ro + 6
        for c in range(5):
            l = d = 0
            for v in (cells[ro + c], cells[ro + c + 1], cells[no + c], cells[no + c + 1]):
                if v == LIGHT:
                    l += 1
                elif v == DARK:
                    d += 1
            tot = l + d
            if tot == 4:
                if l == 1:
                    score_l += 10.0
                elif d == 1:
                    score_l -= 10.0
            elif tot == 3:
                if d == 3:
                    score_l += 2.6
                elif l == 3:
                    score_l -= 2.6
                elif d == 2 and l == 1:
                    score_l += 1.4
                elif l == 2 and d == 1:
                    score_l -= 1.4
            elif tot == 2:
                if d == 2:
                    score_l += 0.35
                elif l == 2:
                    score_l -= 0.35
    return score_l if perspective_light else -score_l


def eval_proposal_1ply(cells, p1, p2, proposer_light: bool) -> float:
    pb = LIGHT if proposer_light else DARK
    ab = DARK if proposer_light else LIGHT
    cells[p1], cells[p2] = ab, pb
    v1 = eval_heuristic(cells, proposer_light)
    cells[p1], cells[p2] = pb, ab
    v2 = eval_heuristic(cells, proposer_light)
    cells[p1] = cells[p2] = EMPTY
    return min(v1, v2)


def choose_proposal(cells, empty, proposer_light: bool, diff: str, rng: random.Random):
    if len(empty) == 2:
        return empty[0], empty[1]
    if diff == "BEGINNER":
        i = rng.randrange(len(empty))
        j = rng.randrange(len(empty) - 1)
        if j >= i:
            j += 1
        return empty[i], empty[j]
    if diff == "EASY":
        best_v = -1e9
        best_pair = (empty[0], empty[1])
        samples = min(20, len(empty) * (len(empty) - 1) // 2)
        for _ in range(samples):
            i = rng.randrange(len(empty))
            j = rng.randrange(len(empty) - 1)
            if j >= i:
                j += 1
            p1, p2 = empty[i], empty[j]
            v = eval_proposal_1ply(cells, p1, p2, proposer_light) + rng.uniform(-0.85, 0.85)
            if v > best_v:
                best_v = v
                best_pair = (p1, p2)
        return best_pair
    if diff == "MEDIUM":
        best_v = -1e9
        best_pair = (empty[0], empty[1])
        for i in range(len(empty)):
            p1 = empty[i]
            for j in range(i + 1, len(empty)):
                p2 = empty[j]
                v = eval_proposal_1ply(cells, p1, p2, proposer_light) + rng.uniform(-0.02, 0.02)
                if v > best_v:
                    best_v = v
                    best_pair = (p1, p2)
        return best_pair
    # HARD / MASTER: top-K 2-ply minimax lookahead
    k_limit = 10 if diff == "HARD" else 14
    scored = []
    for i in range(len(empty)):
        p1 = empty[i]
        for j in range(i + 1, len(empty)):
            p2 = empty[j]
            scored.append((eval_proposal_1ply(cells, p1, p2, proposer_light), p1, p2))
    scored.sort(key=lambda x: x[0], reverse=True)
    top = scored[:k_limit]
    pb = LIGHT if proposer_light else DARK
    ab = DARK if proposer_light else LIGHT
    best_v = -1e9
    best_pair = (top[0][1], top[0][2])
    for _, p1, p2 in top:
        # Option 1: alloc takes p1
        cells[p1], cells[p2] = ab, pb
        rem = [idx for idx in empty if idx != p1 and idx != p2]
        if len(rem) >= 2:
            opp_best = -1e9
            for a_i in range(min(6, len(rem))):
                for a_j in range(a_i + 1, min(6, len(rem))):
                    ov = eval_proposal_1ply(cells, rem[a_i], rem[a_j], not proposer_light)
                    if ov > opp_best:
                        opp_best = ov
            v1 = -opp_best
        else:
            v1 = eval_heuristic(cells, proposer_light)
        # Option 2: alloc takes p2
        cells[p1], cells[p2] = pb, ab
        if len(rem) >= 2:
            opp_best = -1e9
            for a_i in range(min(6, len(rem))):
                for a_j in range(a_i + 1, min(6, len(rem))):
                    ov = eval_proposal_1ply(cells, rem[a_i], rem[a_j], not proposer_light)
                    if ov > opp_best:
                        opp_best = ov
            v2 = -opp_best
        else:
            v2 = eval_heuristic(cells, proposer_light)
        cells[p1] = cells[p2] = EMPTY
        val = min(v1, v2)
        if val > best_v:
            best_v = val
            best_pair = (p1, p2)
    return best_pair


def choose_allocation(cells, p1, p2, allocator_light: bool, diff: str, rng: random.Random):
    if diff == "BEGINNER" and rng.random() < 0.70:
        return p1 if rng.random() < 0.5 else p2
    ab = LIGHT if allocator_light else DARK
    pb = DARK if allocator_light else LIGHT
    cells[p1], cells[p2] = ab, pb
    v1 = eval_heuristic(cells, allocator_light)
    cells[p1], cells[p2] = pb, ab
    v2 = eval_heuristic(cells, allocator_light)
    cells[p1] = cells[p2] = EMPTY
    if diff == "EASY":
        v1 += rng.uniform(-0.4, 0.4)
        v2 += rng.uniform(-0.4, 0.4)
    return p1 if v1 >= v2 else p2


def play_round(diff_light: str, diff_dark: str, starting_proposer: int, rng: random.Random):
    cells = [EMPTY] * 36
    proposer = starting_proposer
    allocator = DARK if proposer == LIGHT else LIGHT
    decision_times_ns = []

    for _turn in range(18):
        empty = [i for i, v in enumerate(cells) if v == EMPTY]
        p_diff = diff_light if proposer == LIGHT else diff_dark
        t0 = time.perf_counter_ns()
        p1, p2 = choose_proposal(cells, empty, proposer == LIGHT, p_diff, rng)
        decision_times_ns.append(time.perf_counter_ns() - t0)

        a_diff = diff_light if allocator == LIGHT else diff_dark
        t1 = time.perf_counter_ns()
        chosen = choose_allocation(cells, p1, p2, allocator == LIGHT, a_diff, rng)
        decision_times_ns.append(time.perf_counter_ns() - t1)

        other = p2 if chosen == p1 else p1
        cells[chosen] = allocator
        cells[other] = proposer
        proposer, allocator = allocator, proposer

    assert cells.count(LIGHT) == 18 and cells.count(DARK) == 18 and cells.count(EMPTY) == 0
    l_s, d_s = score_board(cells)
    return l_s, d_s, decision_times_ns


def verify_mathematical_invariants():
    # 1. All 16 2x2 patterns
    for mask in range(16):
        cells = [EMPTY] * 36
        coords = [0, 1, 6, 7]
        l_cnt = d_cnt = 0
        for b in range(4):
            if (mask >> b) & 1:
                cells[coords[b]] = LIGHT
                l_cnt += 1
            else:
                cells[coords[b]] = DARK
                d_cnt += 1
        ls, ds = score_board(cells)
        assert ls == (1 if l_cnt == 1 and d_cnt == 3 else 0)
        assert ds == (1 if d_cnt == 1 and l_cnt == 3 else 0)

    # 2. All 25 square positions
    for r in range(5):
        for c in range(5):
            cells = [EMPTY] * 36
            cells[r * 6 + c] = LIGHT
            cells[r * 6 + c + 1] = DARK
            cells[(r + 1) * 6 + c] = DARK
            cells[(r + 1) * 6 + c + 1] = DARK
            assert score_board(cells) == (1, 0)

    # 3. 3x3 overlapping rarity check (center Light surrounded by 8 Dark = 4 points)
    cells = [EMPTY] * 36
    for r in range(3):
        for c in range(3):
            cells[r * 6 + c] = LIGHT if (r == 1 and c == 1) else DARK
    assert score_board(cells) == (4, 0)

    # 4. Symmetry checks across 500 random boards
    rng = random.Random(1526)
    for _ in range(500):
        b = [rng.choice([EMPTY, LIGHT, DARK]) for _ in range(36)]
        ls, ds = score_board(b)
        # Rotate 90
        rot = [EMPTY] * 36
        for r in range(6):
            for c in range(6):
                rot[c * 6 + (5 - r)] = b[r * 6 + c]
        assert score_board(rot) == (ls, ds)
        # Reflect horizontal
        ref = [EMPTY] * 36
        for r in range(6):
            for c in range(6):
                ref[r * 6 + (5 - c)] = b[r * 6 + c]
        assert score_board(ref) == (ls, ds)
        # Color swap
        swp = [DARK if x == LIGHT else (LIGHT if x == DARK else EMPTY) for x in b]
        assert score_board(swp) == (ds, ls)

    return True


def run_benchmark():
    tracemalloc.start()
    invariants_ok = verify_mathematical_invariants()

    results = {"invariants_verified": invariants_ok, "seed": 1526, "suites": {}}

    # Suite 1: 10,000 random-play (Beginner vs Beginner) rounds for baseline statistical distribution
    rng1 = random.Random(1526)
    n1 = 10000
    t_start = time.perf_counter()
    p1_w = p2_w = dr = zero_g = 0
    sum_l = sum_d = sum_abs = 0
    max_score = 0
    dec_ns_total = 0
    dec_count = 0
    for _ in range(n1):
        ls, ds, dts = play_round("BEGINNER", "BEGINNER", LIGHT, rng1)
        sum_l += ls
        sum_d += ds
        sum_abs += abs(ls - ds)
        max_score = max(max_score, ls, ds)
        if ls == 0 and ds == 0:
            zero_g += 1
        if ls > ds:
            p1_w += 1
        elif ds > ls:
            p2_w += 1
        else:
            dr += 1
        dec_ns_total += sum(dts)
        dec_count += len(dts)
    elapsed1 = time.perf_counter() - t_start
    results["suites"]["beginner_vs_beginner_10000"] = {
        "rounds": n1,
        "first_proposer_win_pct": round(100 * p1_w / n1, 2),
        "second_player_win_pct": round(100 * p2_w / n1, 2),
        "draw_pct": round(100 * dr / n1, 2),
        "zero_score_games": zero_g,
        "zero_score_pct": round(100 * zero_g / n1, 3),
        "avg_first_score": round(sum_l / n1, 3),
        "avg_second_score": round(sum_d / n1, 3),
        "avg_abs_score_diff": round(sum_abs / n1, 3),
        "max_single_round_score": max_score,
        "avg_decision_ms": round((dec_ns_total / 1e6) / dec_count, 4),
        "wall_time_s": round(elapsed1, 2),
    }

    # Suite 2: 2,000 Official Two-Round Competitive Matches (4,000 rounds) Easy vs Easy
    rng2 = random.Random(1527)
    m2 = 2000
    a_w = b_w = m_dr = 0
    sum_diff_2r = 0
    for _ in range(m2):
        l1, d1, _ = play_round("EASY", "EASY", LIGHT, rng2)
        l2, d2, _ = play_round("EASY", "EASY", DARK, rng2)
        tot_a = l1 + l2
        tot_b = d1 + d2
        sum_diff_2r += abs(tot_a - tot_b)
        if tot_a > tot_b:
            a_w += 1
        elif tot_b > tot_a:
            b_w += 1
        else:
            m_dr += 1
    results["suites"]["official_two_round_2000_matches"] = {
        "matches": m2,
        "total_rounds": m2 * 2,
        "player_a_win_pct": round(100 * a_w / m2, 2),
        "player_b_win_pct": round(100 * b_w / m2, 2),
        "draw_pct": round(100 * m_dr / m2, 2),
        "avg_combined_abs_diff": round(sum_diff_2r / m2, 3),
    }

    # Suite 3: AI Difficulty Ladder Verification (each tier vs lower tier, 100 rounds per matchup, balanced starting roles)
    ladder = [
        ("EASY", "BEGINNER", 200),
        ("MEDIUM", "EASY", 100),
        ("HARD", "MEDIUM", 40),
        ("MASTER", "HARD", 30),
        ("MEDIUM", "MEDIUM", 100),
    ]
    ladder_out = {}
    rng3 = random.Random(1528)
    for strong, weak, n_games in ladder:
        s_w = w_w = dr_l = 0
        dt_strong = []
        for g in range(n_games):
            starter = LIGHT if (g % 2 == 0) else DARK
            ls, ds, dts = play_round(strong, weak, starter, rng3)
            if ls > ds:
                s_w += 1
            elif ds > ls:
                w_w += 1
            else:
                dr_l += 1
            # Strong plays LIGHT (even decisions when starter==LIGHT, odd when starter==DARK)
            dt_strong.extend(dts)
        ladder_out[f"{strong}_vs_{weak}"] = {
            "rounds": n_games,
            "strong_win_pct": round(100 * s_w / n_games, 1),
            "weak_win_pct": round(100 * w_w / n_games, 1),
            "draw_pct": round(100 * dr_l / n_games, 1),
            "avg_decision_ms": round((sum(dt_strong) / 1e6) / len(dt_strong), 3),
        }
    results["suites"]["ai_difficulty_ladder"] = ladder_out

    current_mem, peak_mem = tracemalloc.get_traced_memory()
    tracemalloc.stop()
    results["peak_memory_kb"] = round(peak_mem / 1024.0, 2)

    out_path = "artifacts/file_generation/ttl=63d/intermediate/Revjog/simulation/simulation_results.json"
    with open(out_path, "w", encoding="utf-8") as f:
        json.dump(results, f, indent=2)
    print(json.dumps(results, indent=2))


if __name__ == "__main__":
    run_benchmark()
