package it.duecase.app

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class Chiusura(val dal: String, val al: String, val nome: String = "")

@Serializable
data class Famiglia(
    val id: String,
    val codice: String,
    @SerialName("nome_a") val nomeA: String = "Papà",
    @SerialName("nome_b") val nomeB: String = "Mamma",
    @SerialName("quota_a") val quotaA: Int = 50,
    @SerialName("ora_cambio") val oraCambio: String = "18:00",
    @SerialName("casa_a") val casaA: String = "",
    @SerialName("casa_b") val casaB: String = "",
    val chiusure: List<Chiusura> = emptyList(),
    @SerialName("colore_a") val coloreA: String = "#EE6A4C",
    @SerialName("colore_b") val coloreB: String = "#4877DD",
)

@Serializable
data class Membro(
    @SerialName("famiglia_id") val famigliaId: String,
    @SerialName("user_id") val userId: String,
    val ruolo: String,
)

@Serializable
data class Figlio(
    val id: String? = null,
    @SerialName("famiglia_id") val famigliaId: String,
    val nome: String,
    val nascita: String? = null,
    val scuola: String = "",
    val classe: String = "",
    val entrata: String = "08:20",
    val uscita: String = "16:20",
    val gs: List<Int> = listOf(1, 2, 3, 4, 5),
    @SerialName("no_sc") val noSc: Boolean = false,
    val pediatra: String = "",
    @SerialName("tel_ped") val telPed: String = "",
    val salute: String = "",
    val taglie: String = "",
    val scarpe: String = "",
    val contatti: String = "",
    val note: String = "",
)

/** Un impegno della giornata. Con tipo "pom" è il pomeriggio: chi = A, B, E o X (con = nome). */
@Serializable
data class Impegno(val dalle: String, val alle: String = "", val dove: String = "", val con: String = "", val tipo: String = "", val chi: String = "")

@Serializable
data class Giorno(
    @SerialName("famiglia_id") val famigliaId: String,
    val data: String,
    @SerialName("figlio_id") val figlioId: String,
    val chi: String = "U",
    val dove: String = "",
    val con: String = "",
    val acc: String = "",
    @SerialName("acc_n") val accN: String = "",
    val rit: String = "",
    @SerialName("rit_n") val ritN: String = "",
    @SerialName("no_sc") val noSc: Boolean = false,
    val extra: List<Impegno> = emptyList(),
    val autore: String = "",
    @SerialName("updated_at") val updatedAt: String? = null,
) {
    val modificata: Boolean
        get() = acc.isNotEmpty() || rit.isNotEmpty() || noSc || dove.isNotBlank() || con.isNotBlank() || extra.isNotEmpty()
    val pom: Impegno? get() = extra.firstOrNull { it.tipo == "pom" && it.chi.isNotEmpty() }
    val impegni: List<Impegno> get() = extra.filter { it.tipo != "pom" }
}

@Serializable
data class Evento(
    val id: String? = null,
    @SerialName("famiglia_id") val famigliaId: String,
    val data: String,
    val ora: String = "",
    val titolo: String,
    @SerialName("figlio_id") val figlioId: String? = null,
    val nota: String = "",
    val autore: String = "",
)

@Serializable
data class Spesa(
    val id: String? = null,
    @SerialName("famiglia_id") val famigliaId: String,
    val tipo: String = "spesa",
    val data: String,
    val descr: String = "",
    val cent: Int,
    val cat: String = "Altro",
    @SerialName("figlio_id") val figlioId: String? = null,
    val pagato: String,
    @SerialName("quota_a") val quotaA: Int = 50,
    val straord: Boolean = false,
    val nota: String = "",
    @SerialName("file_path") val filePath: String? = null,
    val stato: String = "attesa",
    @SerialName("risp_nota") val rispNota: String = "",
    val autore: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Messaggio(
    val id: Long? = null,
    @SerialName("famiglia_id") val famigliaId: String,
    val autore: String,
    val testo: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Lettura(
    @SerialName("famiglia_id") val famigliaId: String,
    val ruolo: String,
    @SerialName("letto_at") val lettoAt: String,
)

@Serializable
data class Foto(
    val id: String? = null,
    @SerialName("famiglia_id") val famigliaId: String,
    val path: String,
    val didascalia: String = "",
    @SerialName("figlio_id") val figlioId: String? = null,
    val data: String,
    val autore: String,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class Documento(
    val id: String? = null,
    @SerialName("famiglia_id") val famigliaId: String,
    val titolo: String,
    val cat: String = "Altro",
    @SerialName("figlio_id") val figlioId: String? = null,
    val scadenza: String? = null,
    val nota: String = "",
    val path: String? = null,
    val autore: String,
)
