package de.entencenter.core.data.model

/**
 * FSK-Altersfreigaben (0/6/12/16/18) für Benutzerprofile und die Inhaltsfilterung.
 *
 * Ein Profil mit einer bestimmten FSK-Grenze darf Inhalte sehen, deren eigene FSK-Grenze
 * kleiner oder gleich der Profil-Grenze ist.
 */
enum class FskRating(val ageLimit: Int, val label: String) {

    FSK_0(0, "Freigabe ab 0 Jahren"),
    FSK_6(6, "Freigabe ab 6 Jahren"),
    FSK_12(12, "Freigabe ab 12 Jahren"),
    FSK_16(16, "Freigabe ab 16 Jahren"),
    FSK_18(18, "Freigabe ab 18 Jahren");

    /**
     * Gibt zurück, ob ein Inhalt mit der angegebenen [contentRating] für ein Profil mit dieser
     * [FskRating] freigegeben ist.
     */
    fun isPermittedFor(contentRating: FskRating): Boolean = this.ageLimit >= contentRating.ageLimit

    /**
     * Gibt zurück, ob diese Altersfreigabe eine Erwachsenenfreigabe (ab 18) darstellt.
     */
    val isAdultOnly: Boolean get() = ageLimit >= 18

    override fun toString(): String = label

    companion object {
        private val byAgeLimit: Map<Int, FskRating> = entries.associateBy { it.ageLimit }

        /**
         * Ermittelt die [FskRating] für ein gegebenes [ageLimit].
         * Wirft [IllegalArgumentException], wenn das Limit kein gültiger FSK-Wert ist.
         */
        fun fromAgeLimit(ageLimit: Int): FskRating = byAgeLimit[ageLimit]
            ?: throw IllegalArgumentException("Ungültige FSK-Altersfreigabe: $ageLimit")

        /**
         * Ermittelt die [FskRating] für ein gegebenes [ageLimit] oder null, falls unbekannt.
         */
        fun fromAgeLimitOrNull(ageLimit: Int): FskRating? = byAgeLimit[ageLimit]

        /**
         * Gibt alle FSK-Altersfreigaben aufsteigend sortiert zurück.
         */
        fun allSorted(): List<FskRating> = entries.sorted()
    }
}
