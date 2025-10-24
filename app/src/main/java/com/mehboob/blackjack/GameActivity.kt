package com.mehboob.blackjack

import android.os.Bundle
import androidx.activity.enableEdgeToEdge
import androidx.appcompat.app.AppCompatActivity
import android.widget.ImageView
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.random.Random

class GameActivity : AppCompatActivity() {

    private lateinit var tvPoints: TextView
    private lateinit var tvBet: TextView
    private lateinit var tvStatus: TextView
    private lateinit var llPlayerCards: LinearLayout
    private lateinit var llDealerCards: LinearLayout
    private lateinit var btnHit: ImageView
    private lateinit var btnStand: ImageView
    private lateinit var btnNewRound: Button
    private lateinit var btnSplit: Button
    private lateinit var btnDouble: Button

    private var playerPoints: Int = 1
    private var currentBet: Int = 1
    private var canDouble: Boolean = false
    private var canSplit: Boolean = false
    private var hasDoubled: Boolean = false

    data class Card(val rank: Int, val suit: Suit)
    enum class Suit { CLUBS, DIAMONDS, HEARTS, SPADES }

    private val deck: MutableList<Card> = mutableListOf()
    private var deckIndex: Int = 0

    private val playerHand: MutableList<Card> = mutableListOf()
    private val dealerHand: MutableList<Card> = mutableListOf()
    private val splitHand: MutableList<Card> = mutableListOf()
    private var playingSplitHand: Boolean = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        
        // Hide system bars for fullscreen
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        
        setContentView(R.layout.activity_game)

        tvPoints = findViewById(R.id.tvPoints)
        tvBet = findViewById(R.id.tvBet)
        tvStatus = findViewById(R.id.tvStatus)
        llPlayerCards = findViewById(R.id.llPlayerCards)
        llDealerCards = findViewById(R.id.llDealerCards)
        btnHit = findViewById(R.id.btnHit)
        btnStand = findViewById(R.id.btnStand)
        btnNewRound = findViewById(R.id.btnNewRound)
        btnSplit = findViewById(R.id.btnSplit)
        btnDouble = findViewById(R.id.btnDouble)

        playerPoints = intent.getIntExtra(EXTRA_START_POINTS, 1)

        setupClicks()
        startRound()
    }

    private fun setupClicks() {
        btnHit.setOnClickListener {
            val currentHand = if (playingSplitHand) splitHand else playerHand
            currentHand.add(drawCard())
            canDouble = false
            canSplit = false
            updateUi()
            if (handValue(currentHand) > 21) {
                if (playingSplitHand) {
                    // Split hand busted, move to dealer
                    dealerPlay()
                    settleRound()
                } else if (splitHand.isNotEmpty()) {
                    // Main hand busted, switch to split hand
                    playingSplitHand = true
                    updateUi()
                } else {
                    endRound(result = Result.LOSE)
                }
            }
        }
        btnStand.setOnClickListener {
            if (!playingSplitHand && splitHand.isNotEmpty()) {
                // Switch to split hand
                playingSplitHand = true
                updateUi()
            } else {
                dealerPlay()
                settleRound()
            }
        }
        btnNewRound.setOnClickListener {
            startRound()
        }
        btnSplit.setOnClickListener {
            if (canSplit && playerPoints >= currentBet * 2) {
                // Split the pair
                splitHand.add(playerHand.removeAt(1))
                playerHand.add(drawCard())
                splitHand.add(drawCard())
                canSplit = false
                canDouble = false
                updateUi()
            }
        }
        btnDouble.setOnClickListener {
            if (canDouble && playerPoints >= currentBet * 2) {
                hasDoubled = true
                currentBet *= 2
                val currentHand = if (playingSplitHand) splitHand else playerHand
                currentHand.add(drawCard())
                updateUi()
                if (handValue(currentHand) > 21) {
                    if (playingSplitHand || splitHand.isEmpty()) {
                        endRound(result = Result.LOSE)
                    } else {
                        playingSplitHand = true
                        updateUi()
                    }
                } else {
                    // Auto-stand after double
                    if (!playingSplitHand && splitHand.isNotEmpty()) {
                        playingSplitHand = true
                        canDouble = true
                        updateUi()
                    } else {
                        dealerPlay()
                        settleRound()
                    }
                }
            }
        }
    }

    private fun startRound() {
        currentBet = 1
        tvStatus.text = ""
        playerHand.clear()
        dealerHand.clear()
        splitHand.clear()
        playingSplitHand = false
        hasDoubled = false
        canDouble = true
        canSplit = false
        
        buildAndShuffleDeck()
        playerHand.add(drawCard())
        playerHand.add(drawCard())
        dealerHand.add(drawCard())
        dealerHand.add(drawCard())
        
        // Check for pair (can split)
        if (playerHand[0].rank == playerHand[1].rank) {
            canSplit = true
        }
        
        // Check for Blackjack
        if (isBlackjack(playerHand)) {
            if (isBlackjack(dealerHand)) {
                tvStatus.text = "Push - Both Blackjack!"
                btnHit.isEnabled = false
                btnStand.isEnabled = false
            } else {
                // Player Blackjack wins 1.5x bet
                playerPoints += (currentBet * 1.5).toInt()
                tvStatus.text = "Blackjack! You won ${(currentBet * 1.5).toInt()} points"
                btnHit.isEnabled = false
                btnStand.isEnabled = false
            }
        } else if (isBlackjack(dealerHand)) {
            playerPoints -= currentBet
            tvStatus.text = "Dealer Blackjack! You lost"
            btnHit.isEnabled = false
            btnStand.isEnabled = false
        }
        
        updateUi()
    }
    
    private fun isBlackjack(hand: List<Card>): Boolean {
        if (hand.size != 2) return false
        val hasAce = hand.any { it.rank == 1 }
        val hasTen = hand.any { it.rank >= 10 }
        return hasAce && hasTen
    }

    private fun dealerPlay() {
        while (handValue(dealerHand) < 17) {
            dealerHand.add(drawCard())
        }
        updateUi()
    }

    private fun settleRound() {
        val dealer = handValue(dealerHand)
        
        // Settle main hand
        val mainResult = if (splitHand.isEmpty()) {
            val player = handValue(playerHand)
            when {
                player > 21 -> Result.LOSE
                dealer > 21 -> Result.WIN
                player > dealer -> Result.WIN
                player < dealer -> Result.LOSE
                else -> Result.PUSH
            }
        } else {
            // Calculate both hands
            val player1 = handValue(playerHand)
            val player2 = handValue(splitHand)
            
            val result1 = when {
                player1 > 21 -> Result.LOSE
                dealer > 21 -> Result.WIN
                player1 > dealer -> Result.WIN
                player1 < dealer -> Result.LOSE
                else -> Result.PUSH
            }
            
            val result2 = when {
                player2 > 21 -> Result.LOSE
                dealer > 21 -> Result.WIN
                player2 > dealer -> Result.WIN
                player2 < dealer -> Result.LOSE
                else -> Result.PUSH
            }
            
            // Net result from both hands
            var netWin = 0
            when (result1) {
                Result.WIN -> netWin += currentBet
                Result.LOSE -> netWin -= currentBet
                Result.PUSH -> {}
            }
            when (result2) {
                Result.WIN -> netWin += currentBet
                Result.LOSE -> netWin -= currentBet
                Result.PUSH -> {}
            }
            
            playerPoints += netWin
            tvStatus.text = when {
                netWin > 0 -> "Won $netWin points"
                netWin < 0 -> "Lost ${-netWin} points"
                else -> "Push"
            }
            updateUi()
            
            val gameOver = playerPoints <= 0 || playerPoints >= 10
            btnNewRound.isEnabled = !gameOver
            btnHit.isEnabled = false
            btnStand.isEnabled = false
            btnSplit.isEnabled = false
            btnDouble.isEnabled = false
            
            if (gameOver) {
                tvStatus.text = if (playerPoints >= 10) "You reached 10 points!" else "Game over"
            }
            return
        }
        
        endRound(mainResult)
    }

    private fun endRound(result: Result) {
        when (result) {
            Result.WIN -> {
                playerPoints += currentBet
                tvStatus.text = "You won"
            }
            Result.LOSE -> {
                playerPoints -= currentBet
                tvStatus.text = "You lost"
            }
            Result.PUSH -> {
                tvStatus.text = "Push"
            }
        }
        updateUi()

        val gameOver = playerPoints <= 0 || playerPoints >= 10
        btnNewRound.isEnabled = !gameOver
        btnHit.isEnabled = false
        btnStand.isEnabled = false
        btnSplit.isEnabled = false
        btnDouble.isEnabled = false

        if (gameOver) {
            tvStatus.text = if (playerPoints >= 10) "You reached 10 points!" else "Game over"
        }
    }

    private fun updateUi() {
        tvPoints.text = "Point ${playerPoints}"
        tvBet.text = "Bet ${currentBet}"

        renderHand(llPlayerCards, if (playingSplitHand) splitHand else playerHand)
        renderHand(llDealerCards, dealerHand)
        
        // Update button states
        btnSplit.visibility = if (canSplit && playerPoints >= currentBet * 2) Button.VISIBLE else Button.GONE
        btnDouble.visibility = if (canDouble && !hasDoubled && playerPoints >= currentBet * 2) Button.VISIBLE else Button.GONE
    }

    private fun buildAndShuffleDeck() {
        deck.clear()
        for (s in Suit.values()) {
            for (r in 1..13) {
                deck.add(Card(r, s))
            }
        }
        // Simple shuffle
        deck.shuffle(Random(System.currentTimeMillis()))
        deckIndex = 0
    }

    private fun drawCard(): Card {
        if (deckIndex >= deck.size) buildAndShuffleDeck()
        return deck[deckIndex++]
    }

    private fun handValue(cards: List<Card>): Int {
        var total = 0
        var aceCount = 0
        for (c in cards) {
            when (c.rank) {
                1 -> {
                    aceCount += 1
                    total += 11
                }
                in 11..13 -> total += 10
                else -> total += c.rank
            }
        }
        // Downgrade Aces from 11 to 1 while busting
        while (total > 21 && aceCount > 0) {
            total -= 10
            aceCount -= 1
        }
        return total
    }

    private fun cardResId(card: Card): Int {
        val rankShort = when (card.rank) {
            1 -> "a"
            11 -> "j"
            12 -> "q"
            13 -> "k"
            else -> card.rank.toString()
        }
        val suitShort = when (card.suit) {
            Suit.CLUBS -> "c"
            Suit.DIAMONDS -> "d"
            Suit.HEARTS -> "h"
            Suit.SPADES -> "s"
        }
        val rankName = when (card.rank) {
            1 -> "ace"
            2 -> "two"
            3 -> "three"
            4 -> "four"
            5 -> "five"
            6 -> "six"
            7 -> "seven"
            8 -> "eight"
            9 -> "nine"
            10 -> "ten"
            11 -> "jack"
            12 -> "queen"
            13 -> "king"
            else -> card.rank.toString()
        }
        val suitName = when (card.suit) {
            Suit.CLUBS -> "clubs"
            Suit.DIAMONDS -> "diamonds"
            Suit.HEARTS -> "hearts"
            Suit.SPADES -> "spades"
        }

        // Try multiple common filename patterns (all lowercase underscores)
        val candidates = listOf(
            // Our default
            "card_${rankShort}${suitShort}",
            // Descriptive names
            "${rankName}_of_${suitName}",
            "${rankShort}_of_${suitName}",
            "${rankName}_${suitName}",
            // Without separators
            "${rankName}${suitName}",
            // Prefixed variants
            "card_${rankName}_of_${suitName}",
            "card_${rankName}_${suitName}"
        )

        for (name in candidates) {
            val id = resources.getIdentifier(name, "drawable", packageName)
            if (id != 0) return id
        }

        // Fallback to a generic card back if provided
        val backId = resources.getIdentifier("card_back", "drawable", packageName)
        return backId
    }

    private fun renderHand(container: ViewGroup, cards: List<Card>) {
        container.removeAllViews()
        val density = resources.displayMetrics.density
        val screenWidth = resources.displayMetrics.widthPixels
        val horizontalMargin = (40 * density).toInt() // Total horizontal margins from layout
        val availableWidth = screenWidth - horizontalMargin
        
        // Calculate card width to fill the screen
        val cardCount = cards.size
        val spacing = (8 * density).toInt()
        val totalSpacing = spacing * (cardCount - 1).coerceAtLeast(0)
        val cardWidth = ((availableWidth - totalSpacing) / cardCount.coerceAtLeast(1)).coerceAtMost((100 * density).toInt())
        val cardHeight = (cardWidth * 1.4f).toInt() // Maintain card aspect ratio
        
        for ((index, card) in cards.withIndex()) {
            val iv = ImageView(this)
            iv.layoutParams = ViewGroup.MarginLayoutParams(cardWidth, cardHeight).apply {
                if (index < cards.size - 1) rightMargin = spacing
            }
            iv.scaleType = ImageView.ScaleType.FIT_XY
            
            // Hide dealer's first card until round ends
            val res = if (container === llDealerCards && index == 0 && tvStatus.text.isEmpty()) {
                resources.getIdentifier("card_back", "drawable", packageName)
            } else {
                cardResId(card)
            }
            if (res != 0) iv.setImageResource(res)
            container.addView(iv)
        }
    }

    enum class Result { WIN, LOSE, PUSH }

    companion object {
        const val EXTRA_START_POINTS = "extra_start_points"
    }
}


