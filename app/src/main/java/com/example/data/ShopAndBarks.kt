package com.example.data

enum class RobynAnimationState {
    IDLE, LEAN_IN, PURR, SIGH, WINK, FAINT
}

enum class BarkContext {
    FIRST_VISIT, BROKE, RICH, WHALE,
    BUY_SINGLE, BUY_BULK, BUY_CRIT, BUY_LIFESTEAL,
    FIRST_REFUND, REFUND, TOKEN, AURA, LEAVING, BOSS_RETURN, WHISPER
}

class RobynBarkEngine {
    private val pools: Map<BarkContext, List<String>> = mapOf(
        BarkContext.FIRST_VISIT to listOf(
            "Welcome to Kinky Koin, sugar. I'm Robyn Ewe — yes, that's what I'll be doing to your wallet.",
            "House rules: stats by the rank, refunds at ninety, tokens forever."
        ),
        BarkContext.BROKE to listOf(
            "Your wallet's showing its ribs, darling. Feed it at the Gate, then feed it to me.",
            "Empty pockets? The Abyss is generous — go rattle a few skeletons and come back."
        ),
        BarkContext.RICH to listOf(
            "Forty thousand Koins just sitting there? Honey, that's not saving. That's neglect.",
            "I can hear that sack clinking from across the Antechamber. Don't make me wait."
        ),
        BarkContext.WHALE to listOf(
            "Careful, big spender. I develop attachments. Attachments have price tags.",
            "Look at all those Koins. Should I polish the abacus or clear the counter?"
        ),
        BarkContext.BUY_SINGLE to listOf(
            "One rank? Tease.",
            "Ch-ching. My favorite love song."
        ),
        BarkContext.BUY_BULK to listOf(
            "A bulk buy? Marry me. Platonically. Fiscally.",
            "Now THAT'S how you stamp a Frequent Sinner card, darling."
        ),
        BarkContext.BUY_CRIT to listOf(
            "Everything I do is a guaranteed crit.",
            "Stacking crit chance? Careful, you might break the overflow meter."
        ),
        BarkContext.BUY_LIFESTEAL to listOf(
            "I've been lifestealing your wallet since you walked in.",
            "Crimson vitality suits you. Keep swinging, keep drinking."
        ),
        BarkContext.FIRST_REFUND to listOf(
            "The sign says no refunds. The sign is a liar. I keep ten percent."
        ),
        BarkContext.REFUND to listOf(
            "Ninety back, ten kept. Call it alimony — we had something briefly.",
            "Changed your mind? Heartbreak fee applied. No hard feelings."
        ),
        BarkContext.TOKEN to listOf(
            "Five doors, one forever. I don't do refunds on destiny.",
            "A Warden's soul forged into permanent power. Spend it wisely, pet."
        ),
        BarkContext.AURA to listOf(
            "You were walking around completely undecorated. Scandalous.",
            "Dressed to slay. Now go blind a few imps with that aura."
        ),
        BarkContext.LEAVING to listOf(
            "Your gold and I were mid-conversation.",
            "Don't die out there — well, even if you do, bring the Koins back to me."
        ),
        BarkContext.BOSS_RETURN to listOf(
            "You smell like victory and disposable income.",
            "Another Warden fallen? Let's turn that trophy into real numbers."
        ),
        BarkContext.WHISPER to listOf(
            "Just between us, darling — I slipped a ten-percent discount on my favorite stat today.",
            "My Whisper is warm and ten percent cheaper until your next Warden falls."
        )
    )

    private val remainingByPool = mutableMapOf<BarkContext, MutableList<String>>()

    fun nextBark(context: BarkContext): Pair<String, RobynAnimationState> {
        val pool = remainingByPool.getOrPut(context) {
            pools.getValue(context).shuffled().toMutableList()
        }
        if (pool.isEmpty()) {
            pool.addAll(pools.getValue(context).shuffled())
        }
        val line = pool.removeAt(0)
        val anim = when (context) {
            BarkContext.FIRST_VISIT, BarkContext.WHISPER, BarkContext.BUY_CRIT -> RobynAnimationState.WINK
            BarkContext.BROKE, BarkContext.REFUND, BarkContext.FIRST_REFUND -> RobynAnimationState.SIGH
            BarkContext.WHALE, BarkContext.BUY_BULK -> RobynAnimationState.FAINT
            BarkContext.RICH, BarkContext.BUY_LIFESTEAL, BarkContext.AURA, BarkContext.BOSS_RETURN -> RobynAnimationState.PURR
            BarkContext.BUY_SINGLE, BarkContext.TOKEN, BarkContext.LEAVING -> RobynAnimationState.LEAN_IN
        }
        return line to anim
    }

    fun contextualGreeting(save: GameSaveState): Pair<String, RobynAnimationState> {
        return when {
            !save.hasVisitedShop -> nextBark(BarkContext.FIRST_VISIT)
            save.justBeatBossForShop -> nextBark(BarkContext.BOSS_RETURN)
            save.koins >= 120_000L -> nextBark(BarkContext.WHALE)
            save.koins >= 40_000L -> nextBark(BarkContext.RICH)
            save.koins < 45L -> nextBark(BarkContext.BROKE)
            else -> nextBark(BarkContext.WHISPER)
        }
    }

    fun doorTeaserLine(save: GameSaveState): String? {
        if (save.koins < 40_000L) return null
        return pools.getValue(BarkContext.RICH).first()
    }
}
