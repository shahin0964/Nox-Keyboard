package com.nox.keyboard.languages

/**
 * Manages installed offline language packs, multiple active languages,
 * language switching, installation/removal, and semantic version upgrades.
 */
class LanguagePackManager(
    initialPacks: List<LanguagePack> = BuiltInLanguagePacks.all(),
    initialActiveIds: List<String> = listOf("en_US", "bn_BD_phonetic"),
) : LanguageRegistry {

    private val installedPacks = LinkedHashMap<String, LanguagePack>()
    private val activeIds = mutableListOf<String>()
    private var currentActiveIndex: Int = 0

    init {
        initialPacks.forEach { pack ->
            installedPacks[pack.metadata.id] = pack
        }
        initialActiveIds.forEach { id ->
            if (installedPacks.containsKey(id) && !activeIds.contains(id)) {
                activeIds.add(id)
            }
        }
        if (activeIds.isEmpty() && installedPacks.isNotEmpty()) {
            activeIds.add(installedPacks.keys.first())
        }
    }

    fun installedPacks(): List<LanguagePack> = installedPacks.values.toList()

    fun activePacks(): List<LanguagePack> =
        activeIds.mapNotNull { installedPacks[it] }

    fun activePack(): LanguagePack {
        val id = activeIds.getOrNull(currentActiveIndex)
            ?: activeIds.firstOrNull()
            ?: installedPacks.keys.first()
        return installedPacks.getValue(id)
    }

    fun getPackById(id: String): LanguagePack? = installedPacks[id]

    fun setActiveLanguage(id: String): Boolean {
        if (!installedPacks.containsKey(id)) return false
        val idx = activeIds.indexOf(id)
        if (idx >= 0) {
            currentActiveIndex = idx
            return true
        }
        activeIds.add(id)
        currentActiveIndex = activeIds.lastIndex
        return true
    }

    fun enableLanguage(id: String): Boolean {
        if (!installedPacks.containsKey(id)) return false
        if (!activeIds.contains(id)) {
            activeIds.add(id)
        }
        return true
    }

    fun disableLanguage(id: String): Boolean {
        if (activeIds.size <= 1) return false
        val removed = activeIds.remove(id)
        if (removed && currentActiveIndex >= activeIds.size) {
            currentActiveIndex = 0
        }
        return removed
    }

    fun switchToNextLanguage(): LanguagePack {
        if (activeIds.size > 1) {
            currentActiveIndex = (currentActiveIndex + 1) % activeIds.size
        }
        return activePack()
    }

    fun installOrUpgradePack(pack: LanguagePack): Boolean {
        val existing = installedPacks[pack.metadata.id]
        if (existing != null && pack.metadata.version <= existing.metadata.version) {
            return false
        }
        installedPacks[pack.metadata.id] = pack
        return true
    }

    fun isUpdateAvailable(id: String, candidateVersion: LanguageVersion): Boolean {
        val existing = installedPacks[id] ?: return true
        return candidateVersion > existing.metadata.version
    }

    fun removePack(id: String): Boolean {
        if (installedPacks.size <= 1) return false
        if (activeIds.contains(id) && activeIds.size <= 1) return false
        activeIds.remove(id)
        if (currentActiveIndex >= activeIds.size) {
            currentActiveIndex = 0
        }
        return installedPacks.remove(id) != null
    }

    override fun supportedLanguages(): List<LanguageDescriptor> =
        installedPacks.values.map { pack ->
            LanguageDescriptor(
                localeTag = pack.metadata.localeTag,
                displayName = pack.metadata.displayName,
                nativeName = pack.metadata.nativeName,
                isRightToLeft = pack.metadata.direction == ScriptDirection.RTL,
            )
        }

    override fun findByLocaleTag(localeTag: String): LanguageDescriptor? =
        supportedLanguages().firstOrNull { it.localeTag.equals(localeTag, ignoreCase = true) }
}
