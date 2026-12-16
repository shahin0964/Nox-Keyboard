package com.nox.keyboard.engine

/**
 * Lightweight, ultra-fast in-memory Trie dictionary for offline English & Bengali
 * suggestions plus next-word bigrams. Zero network access required.
 */
object OfflineDictionary {

    private class TrieNode {
        val children = HashMap<Char, TrieNode>()
        var word: String? = null
        var weight: Int = 0
    }

    private val enRoot = TrieNode()
    private val bnRoot = TrieNode()

    private val englishWords = listOf(
        "the", "be", "to", "of", "and", "a", "in", "that", "have", "i",
        "it", "for", "not", "on", "with", "he", "as", "you", "do", "at",
        "this", "but", "his", "by", "from", "they", "we", "say", "her", "she",
        "or", "an", "will", "my", "one", "all", "would", "there", "their", "what",
        "so", "up", "out", "if", "about", "who", "get", "which", "go", "me",
        "when", "make", "can", "like", "time", "no", "just", "him", "know", "take",
        "people", "into", "year", "your", "good", "some", "could", "them", "see", "other",
        "than", "then", "now", "look", "only", "come", "its", "over", "think", "also",
        "back", "after", "use", "two", "how", "our", "work", "first", "well", "way",
        "even", "new", "want", "because", "any", "these", "give", "day", "most", "us",
        "hello", "thanks", "thank", "please", "sorry", "okay", "great", "awesome", "nice", "happy",
        "morning", "afternoon", "evening", "night", "today", "tomorrow", "yesterday", "tonight",
        "friend", "family", "home", "office", "school", "college", "phone", "message", "call", "email",
        "keyboard", "android", "update", "version", "release", "build", "design", "theme", "settings",
        "language", "bengali", "english", "typing", "fast", "clean", "ready", "working", "perfect",
        "please", "welcome", "congratulations", "birthday", "meeting", "project", "question", "answer",
        "understand", "remember", "important", "beautiful", "wonderful", "everything", "something",
        "nothing", "everyone", "someone", "always", "never", "sometimes", "maybe", "actually", "really"
    )

    private val bengaliWords = listOf(
        "আমি", "আমার", "আমাকে", "আমরা", "আমাদের", "তুমি", "তোমার", "তোমাকে", "তোমরা",
        "আপনি", "আপনার", "আপনাকে", "আপনারা", "সে", "তার", "তাকে", "তারা", "তাদের",
        "এটা", "ওটা", "কি", "কী", "কে", "কেন", "কখন", "কোথায়", "কীভাবে", "কেমন",
        "আছি", "আছো", "আছেন", "আছে", "ছিল", "ছিলো", "হবে", "হয়", "হয়েছে", "করছি",
        "করবো", "করো", "করেন", "করা", "করে", "ভালো", "ভাল", "খারাপ", "সুন্দর", "অনেক",
        "খুব", "একটু", "সব", "সবাই", "কিছু", "না", "হ্যাঁ", "জি", "আচ্ছা", "ঠিক",
        "ধন্যবাদ", "স্বাগতম", "শুভ", "সকাল", "দুপুর", "বিকাল", "সন্ধ্যা", "রাত", "দিন",
        "আজ", "আজকে", "কাল", "কালকে", "এখন", "তখন", "পরে", "আগে", "সময়", "কাজ",
        "কথা", "ভাই", "ভাইয়া", "আপু", "বন্ধু", "মা", "বাবা", "বাড়ি", "বাসা", "অফিস",
        "বাংলা", "বাংলাদেশ", "ঢাকা", "ভাষা", "দেশ", "মানুষ", "জীবন", "মন", "ভালোবাসা", "ভালোবাসি",
        "শিক্ষা", "পরীক্ষা", "মোবাইল", "ফোন", "কিবোর্ড", "ইনশাআল্লাহ", "আলহামদুলিল্লাহ",
        "আসসালামু", "আলাইকুম", "ঈদ", "মোবারক", "দরকার", "প্রয়োজন", "যাবো", "আসবো", "বলো", "দেখো"
    )

    private val bigrams: Map<String, List<String>> = mapOf(
        "how" to listOf("are", "is", "much", "to"),
        "thank" to listOf("you", "so"),
        "good" to listOf("morning", "night", "evening", "job"),
        "i" to listOf("am", "have", "will", "want"),
        "see" to listOf("you", "the"),
        "কেমন" to listOf("আছেন", "আছো", "লাগছে"),
        "আমি" to listOf("ভালো", "এখন", "তোমাকে"),
        "ভালো" to listOf("আছি", "আছেন", "লাগে"),
        "শুভ" to listOf("সকাল", "রাত্রি", "জন্মদিন"),
        "আসসালামু" to listOf("আলাইকুম"),
        "ঈদ" to listOf("মোবারক"),
        "কি" to listOf("করছো", "খবর", "অবস্থা"),
        "কী" to listOf("করছেন", "খবর", "হয়েছে"),
        "ধন্যবাদ" to listOf("ভাই", "আপনাকে", "অনেক"),
        "তোমার" to listOf("নাম", "খবর", "সাথে"),
        "আপনার" to listOf("নাম", "খবর", "জন্য")
    )

    init {
        englishWords.forEachIndexed { idx, w -> insert(enRoot, w.lowercase(), w, 1000 - idx) }
        bengaliWords.forEachIndexed { idx, w -> insert(bnRoot, w, w, 1000 - idx) }
    }

    private fun insert(root: TrieNode, key: String, word: String, weight: Int) {
        var cur = root
        for (ch in key) {
            cur = cur.children.getOrPut(ch) { TrieNode() }
        }
        cur.word = word
        cur.weight = maxOf(cur.weight, weight)
    }

    fun allEnglishWords(): List<String> = englishWords

    fun searchEnglish(prefix: String, limit: Int = 4): List<String> {
        val clean = prefix.trim().lowercase()
        if (clean.isEmpty()) return emptyList()
        return searchTrie(enRoot, clean, limit)
    }

    fun searchBengali(prefix: String, limit: Int = 4): List<String> {
        val clean = prefix.trim()
        if (clean.isEmpty()) return emptyList()
        return searchTrie(bnRoot, clean, limit)
    }

    fun predictNextWord(previousWord: String, isBengali: Boolean): List<String> {
        val clean = previousWord.trim().lowercase()
        if (clean.isEmpty()) return emptyList()
        return bigrams[clean] ?: bigrams[previousWord.trim()] ?: if (isBengali) {
            listOf("আমি", "হ্যাঁ", "না")
        } else {
            emptyList()
        }
    }

    private fun searchTrie(root: TrieNode, prefix: String, limit: Int): List<String> {
        var cur = root
        for (ch in prefix) {
            cur = cur.children[ch] ?: return emptyList()
        }
        val matches = mutableListOf<Pair<String, Int>>()
        collect(cur, matches, 24)
        return matches.sortedByDescending { it.second }.map { it.first }.take(limit)
    }

    private fun collect(node: TrieNode, out: MutableList<Pair<String, Int>>, maxNodes: Int) {
        if (out.size >= maxNodes) return
        node.word?.let { out.add(it to node.weight) }
        for (child in node.children.values) {
            collect(child, out, maxNodes)
            if (out.size >= maxNodes) return
        }
    }
}
