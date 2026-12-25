package de.entencenter.core.data.livetv.model

import java.util.concurrent.ConcurrentHashMap

/**
 * Zentrale Registrierung aller [ChannelProvider]-Implementierungen.
 *
 * Neue Live-TV-Anbieter werden hier registriert, ohne dass Oberfläche, Player
 * oder Datenbank geändert werden müssen. Die Registrierung ist threadsicher und
 * kann sowohl zur Laufzeit als auch über Dependency Injection erfolgen.
 */
class ProviderRegistry private constructor() {

    private val providers = ConcurrentHashMap<String, ChannelProvider>()

    /**
     * Registriert einen neuen Anbieter.
     *
     * @return der zuvor unter derselben ID registrierte Anbieter oder null, falls
     *         noch kein Anbieter mit dieser ID existierte.
     */
    fun register(provider: ChannelProvider): ChannelProvider? {
        return providers.put(provider.providerId, provider)
    }

    /**
     * Hebt die Registrierung des Anbieters mit der angegebenen ID auf.
     *
     * @return der entfernte Anbieter oder null, falls keine Registrierung existierte.
     */
    fun unregister(providerId: String): ChannelProvider? {
        return providers.remove(providerId)
    }

    /**
     * Gibt den registrierten Anbieter zur angegebenen ID zurück oder null.
     */
    fun getProvider(providerId: String): ChannelProvider? {
        return providers[providerId]
    }

    /**
     * Gibt an, ob ein Anbieter mit der angegebenen ID registriert ist.
     */
    fun isRegistered(providerId: String): Boolean {
        return providers.containsKey(providerId)
    }

    /**
     * Gibt alle aktuell registrierten Anbieter zurück.
     */
    fun getAllProviders(): List<ChannelProvider> {
        return providers.values.toList()
    }

    /**
     * Gibt alle registrierten Anbieter zurück, die keinen Login erfordern.
     */
    fun getProvidersWithoutLogin(): List<ChannelProvider> {
        return providers.values.filter { !it.requiresLogin }.toList()
    }

    /**
     * Gibt alle registrierten Anbieter zurück, die einen Login erfordern.
     */
    fun getProvidersRequiringLogin(): List<ChannelProvider> {
        return providers.values.filter { it.requiresLogin }.toList()
    }

    /**
     * Gibt die Anzahl der registrierten Anbieter zurück.
     */
    fun providerCount(): Int {
        return providers.size
    }

    companion object {

        @Volatile
        private var INSTANCE: ProviderRegistry? = null

        /**
         * Gibt die globale Singleton-Instanz des Registries zurück.
         */
        fun getInstance(): ProviderRegistry {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: ProviderRegistry().also { INSTANCE = it }
            }
        }

        /**
         * Setzt die Singleton-Instanz zurück (hauptsächlich für Tests).
         */
        fun resetInstance() {
            synchronized(this) {
                INSTANCE = null
            }
        }
    }
}
