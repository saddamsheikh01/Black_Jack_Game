Blackjack asset names

Place PNGs in app/src/main/res/drawable using one of these lowercase patterns:

- card_{rank}{suit} (e.g., card_ac, card_10h, card_qs, card_kd)
- {rank}_of_{suit} (e.g., ace_of_clubs, 10_of_hearts, queen_of_spades)
- {rank}_{suit} (e.g., ace_clubs)
- {rank}{suit} (e.g., aceclubs)

Rank tokens: a/ace, 2..10, j/jack, q/queen, k/king
Suit tokens: c/clubs, d/diamonds, h/hearts, s/spades

Optional fallback: card_back


