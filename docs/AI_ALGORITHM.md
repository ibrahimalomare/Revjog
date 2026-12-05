# Révjog — AI Algorithm Documentation

## Game-Theoretic Structure
Révjog is a finite, deterministic, zero-chance, perfect-information two-player game combining an **I-cut-you-choose** mechanism with overlapping 2×2 **Law of Rarity** scoring:
- On turn $t \in \{1, \dots, 18\}$ with $k = 38 - 2t$ empty cells:
  - **Phase A (Proposal)** has $\binom{k}{2}$ unordered legal pairs (maximum $\binom{36}{2} = 630$ on Turn 1, shrinking to $190$ at Turn 9 and $45$ at Turn 14).
  - **Phase B (Allocation)** always has exactly **2** choices.
- Because the allocator immediately selects whichever of the two allocations minimizes the proposer's value, the value of proposing pair $\{p_1, p_2\}$ is:
  $$V_{\text{propose}}(p_1, p_2) = \min\Big(V_{\text{after}}(p_1 \leftarrow \text{Alloc}, p_2 \leftarrow \text{Prop}),\; V_{\text{after}}(p_2 \leftarrow \text{Alloc}, p_1 \leftarrow \text{Prop})\Big)$$
- After placement, roles swap: the current allocator becomes the next turn's proposer (negamax sign flip).

## Heuristic Evaluation Function
Evaluates all 25 overlapping 2×2 squares in $O(25)$ operations on a flat 36-byte array:
- **Completed rarity square** (1 of color $A$, 3 of color $B$): $\pm 10.0$ (exact terminal objective).
- **3-occupied square (3 of same color + 1 empty)**: $\pm 2.6$ in favor of the opposite color (immediate 1-disc rarity threat).
- **3-occupied square (2 of $B$ + 1 of $A$ + 1 empty)**: $\pm 1.4$ in favor of $A$ (if $B$ is forced into the 4th cell, $A$ scores).
- **2-occupied square (2 of same color + 2 empty)**: $\pm 0.35$ latent rarity pressure for the opposite color.

## Five Difficulty Tiers
1. **Beginner**: Random legal proposals; 70% random / 30% immediate-score allocation.
2. **Easy**: Samples up to 24 candidate pairs with 1-ply minimax + uniform noise ($\pm 0.85$); heuristic allocation with light noise ($\pm 0.40$).
3. **Medium**: Exhaustive 1-ply minimax over all $\binom{k}{2}$ legal pairs with tiny tie-breaking jitter ($\pm 0.02$); exact heuristic allocation.
4. **Hard**: 2-ply alpha-beta minimax over the top-18 ranked candidate pairs, switching to an exact endgame solver when $k \le 6$ empty cells remain.
5. **Master**: Up to 3-ply alpha-beta minimax over the top-24 ranked candidate pairs, switching to an exact endgame solver when $k \le 8$ empty cells remain.

All AI calculations execute off the UI thread on `Dispatchers.Default`.
