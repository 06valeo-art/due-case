package it.duecase.app

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.auth.providers.builtin.Email
import io.github.jan.supabase.auth.status.SessionStatus
import io.github.jan.supabase.postgrest.from
import io.github.jan.supabase.postgrest.postgrest
import io.github.jan.supabase.postgrest.query.Order
import io.github.jan.supabase.storage.storage
import io.ktor.http.ContentType
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import java.time.Instant
import java.time.LocalDate
import java.util.UUID
import kotlin.time.Duration.Companion.hours

sealed interface Stato {
    data object Caricamento : Stato
    data object NoConfig : Stato
    data object Ospite : Stato
    data object SenzaFamiglia : Stato
    data object Errore : Stato
    data object Pronto : Stato
}

class AppVm : ViewModel() {
    var stato by mutableStateOf<Stato>(Stato.Caricamento)
    var avviso by mutableStateOf<String?>(null)
    var errore by mutableStateOf<String?>(null)
    var occupato by mutableStateOf(false)
    var nuovoCodice by mutableStateOf<String?>(null)

    var fam by mutableStateOf<Famiglia?>(null)
    var me by mutableStateOf("A")
    var collegati by mutableStateOf(1)
    var figli by mutableStateOf<List<Figlio>>(emptyList())
    var giorni by mutableStateOf<Map<String, Giorno>>(emptyMap())
    var eventi by mutableStateOf<List<Evento>>(emptyList())
    var spese by mutableStateOf<List<Spesa>>(emptyList())
    var messaggi by mutableStateOf<List<Messaggio>>(emptyList())
    var letture by mutableStateOf<Map<String, String>>(emptyMap())
    var foto by mutableStateOf<List<Foto>>(emptyList())
    var documenti by mutableStateOf<List<Documento>>(emptyList())

    private var caricatoPer: String? = null
    private val urlCache = mutableMapOf<String, String>()
    val fid: String get() = fam?.id ?: ""
    val altro: String get() = if (me == "A") "B" else "A"

    init {
        if (!Supa.configurato) {
            stato = Stato.NoConfig
        } else {
            viewModelScope.launch {
                Supa.client.auth.sessionStatus.collect { s ->
                    when (s) {
                        is SessionStatus.Authenticated -> {
                            val uid = Supa.client.auth.currentUserOrNull()?.id
                            if (uid != null && uid != caricatoPer) {
                                caricatoPer = uid
                                caricaFamiglia()
                            }
                        }
                        is SessionStatus.NotAuthenticated -> {
                            caricatoPer = null
                            fam = null
                            stato = Stato.Ospite
                        }
                        else -> {}
                    }
                }
            }
        }
    }

    private fun spiega(e: Exception): String {
        val m = e.message ?: ""
        return when {
            m.contains("Invalid login credentials", true) -> "Email o password sbagliate."
            m.contains("already registered", true) -> "Questa email è già registrata: accedi."
            m.contains("Password should be", true) -> "La password deve avere almeno 6 caratteri."
            m.contains("Email not confirmed", true) -> "Conferma prima l'email che ti abbiamo mandato."
            m.contains("Codice non valido") -> "Codice non valido."
            m.contains("già completa") -> "Questa famiglia ha già due genitori."
            m.contains("già una famiglia") -> "Sei già in una famiglia."
            m.contains("Unable to resolve host", true) || m.contains("timeout", true) || e is java.io.IOException -> "Nessuna connessione. Riprova."
            else -> ""
        }
    }

    /** Rinnova l'accesso se è scaduto (per esempio dopo una notte con l'app chiusa). */
    private suspend fun sessioneFresca(forza: Boolean = false) {
        val s = Supa.client.auth.currentSessionOrNull() ?: return
        val scade = s.expiresAt.toEpochMilliseconds() - System.currentTimeMillis()
        if (forza || scade < 120_000) runCatching { Supa.client.auth.refreshCurrentSession() }
    }

    private fun accessoScaduto(e: Exception): Boolean {
        val m = e.message ?: ""
        return m.contains("permission denied", true) || m.contains("JWT", true) || m.contains("401")
    }

    private fun mostraErrore(cosa: String, e: Exception) {
        val semplice = spiega(e)
        if (semplice.isNotEmpty()) avviso = semplice
        else errore = "Non sono riuscito a $cosa.\n\n" + (e.message ?: e.toString()).take(700)
    }

    private fun lancia(dopo: (() -> Unit)? = null, cosa: String = "completare l'operazione", block: suspend () -> Unit) {
        viewModelScope.launch {
            occupato = true
            try {
                sessioneFresca()
                try {
                    block()
                } catch (e: Exception) {
                    if (!accessoScaduto(e)) throw e
                    sessioneFresca(forza = true)
                    block()
                }
                dopo?.invoke()
            } catch (e: Exception) {
                mostraErrore(cosa, e)
            } finally {
                occupato = false
            }
        }
    }

    // ---------- accesso ----------
    fun accedi(e: String, p: String) = lancia {
        Supa.client.auth.signInWith(Email) { email = e.trim(); password = p }
    }

    fun registrati(e: String, p: String) = lancia {
        Supa.client.auth.signUpWith(Email) { email = e.trim(); password = p }
        if (Supa.client.auth.currentSessionOrNull() == null) {
            avviso = "Ti abbiamo mandato un'email: conferma l'indirizzo, poi accedi."
        }
    }

    fun esci() = lancia { Supa.client.auth.signOut() }

    private suspend fun caricaFamiglia() {
        stato = Stato.Caricamento
        try {
            sessioneFresca()
            val uid = Supa.client.auth.currentUserOrNull()?.id ?: return
            val m = Supa.client.from("membri").select { filter { eq("user_id", uid) } }.decodeSingleOrNull<Membro>()
            if (m == null) {
                stato = Stato.SenzaFamiglia
                return
            }
            me = m.ruolo
            fam = Supa.client.from("famiglie").select { filter { eq("id", m.famigliaId) } }.decodeSingle<Famiglia>()
            aggiorna()
            stato = Stato.Pronto
        } catch (e: Exception) {
            mostraErrore("caricare i dati", e)
            stato = Stato.Errore
        }
    }

    fun riprova() {
        caricatoPer = Supa.client.auth.currentUserOrNull()?.id
        viewModelScope.launch { caricaFamiglia() }
    }

    fun creaFamiglia(nomeA: String, nomeB: String, nomiFigli: List<String>) = lancia {
        val f = Supa.client.postgrest.rpc(
            "crea_famiglia",
            buildJsonObject { put("p_nome_a", nomeA.trim()); put("p_nome_b", nomeB.trim()) }
        ).decodeAs<Famiglia>()
        fam = f
        me = "A"
        nomiFigli.map { it.trim() }.filter { it.isNotEmpty() }.forEach {
            Supa.client.from("figli").insert(Figlio(famigliaId = f.id, nome = it))
        }
        aggiorna()
        nuovoCodice = f.codice
        stato = Stato.Pronto
    }

    fun unisciti(codice: String) = lancia {
        val f = Supa.client.postgrest.rpc("unisciti", buildJsonObject { put("p_codice", codice.trim()) }).decodeAs<Famiglia>()
        fam = f
        me = "B"
        aggiorna()
        stato = Stato.Pronto
    }

    // ---------- caricamento ----------
    private suspend inline fun <reified T : Any> lista(tabella: String, ordine: String? = null, crescente: Boolean = true): List<T> {
        val f = fid
        return Supa.client.from(tabella).select {
            filter { eq("famiglia_id", f) }
            if (ordine != null) order(ordine, if (crescente) Order.ASCENDING else Order.DESCENDING)
        }.decodeList<T>()
    }

    suspend fun aggiorna() = coroutineScope {
        if (fid.isEmpty()) return@coroutineScope
        val f = fid
        val a = async { Supa.client.from("famiglie").select { filter { eq("id", f) } }.decodeSingle<Famiglia>() }
        val mem = async { lista<Membro>("membri") }
        val fi = async { lista<Figlio>("figli", "created_at") }
        val gi = async { lista<Giorno>("giorni") }
        val ev = async { lista<Evento>("eventi", "data") }
        val sp = async { lista<Spesa>("spese", "data", false) }
        val ms = async { lista<Messaggio>("messaggi", "id") }
        val le = async { lista<Lettura>("letture") }
        val fo = async { lista<Foto>("foto", "data", false) }
        val dc = async { lista<Documento>("documenti", "scadenza") }
        fam = a.await()
        collegati = mem.await().size
        figli = fi.await()
        giorni = gi.await().associateBy { "${it.data}|${it.figlioId}" }
        eventi = ev.await()
        spese = sp.await()
        messaggi = ms.await()
        letture = le.await().associate { it.ruolo to it.lettoAt }
        foto = fo.await()
        documenti = dc.await()
    }

    fun ricarica() = lancia(cosa = "aggiornare i dati") { aggiorna() }

    fun ricaricaMessaggi() = viewModelScope.launch {
        try {
            messaggi = lista("messaggi", "id")
            letture = lista<Lettura>("letture").associate { it.ruolo to it.lettoAt }
        } catch (_: Exception) {}
    }

    // ---------- nomi e giornata ----------
    fun nome(x: String): String {
        val f = fam
        return when (x) {
            "A" -> f?.nomeA ?: "Papà"
            "B" -> f?.nomeB ?: "Mamma"
            "E" -> "${f?.nomeA ?: "Papà"} e ${f?.nomeB ?: "Mamma"}"
            "X" -> "Altro"
            else -> "Da decidere"
        }
    }

    fun casa(x: String): String {
        val f = fam
        return when (x) {
            "A" -> f?.casaA?.takeIf { it.isNotBlank() } ?: "Casa di ${nome("A")}"
            "B" -> f?.casaB?.takeIf { it.isNotBlank() } ?: "Casa di ${nome("B")}"
            "E" -> "Insieme"
            "X" -> "Altro luogo"
            else -> "Da decidere"
        }
    }

    fun persona(x: String, n: String): String = if (x == "X") n.ifBlank { "Altra persona" } else nome(x)

    fun giorno(d: LocalDate, figlioId: String): Giorno? = giorni["$d|$figlioId"]
    fun chi(d: LocalDate, figlioId: String): String = giorno(d, figlioId)?.chi ?: "U"
    fun nomeFiglio(id: String?): String = figli.find { it.id == id }?.nome ?: "Tutti"

    fun chiuso(d: LocalDate): Chiusura? = fam?.chiusure?.find {
        val dal = runCatching { LocalDate.parse(it.dal) }.getOrNull() ?: return@find false
        val al = runCatching { LocalDate.parse(it.al) }.getOrNull() ?: dal
        !d.isBefore(dal) && !d.isAfter(al)
    }

    fun scuola(d: LocalDate, f: Figlio): Triple<String, String, String>? {
        if (f.noSc || d.dayOfWeek.value !in f.gs || chiuso(d) != null || giorno(d, f.id ?: "")?.noSc == true) return null
        return Triple(f.entrata.takeIf(::isOra) ?: "08:20", f.uscita.takeIf(::isOra) ?: "16:20", f.scuola.ifBlank { "Scuola" })
    }

    fun notte(d: LocalDate, f: Figlio): Notte {
        val g = giorno(d, f.id ?: "")
        val w = g?.chi ?: "U"
        val dove = g?.dove?.takeIf { it.isNotBlank() } ?: casa(w)
        val con = g?.con?.takeIf { it.isNotBlank() } ?: if (w == "X" || w == "U") "" else nome(w)
        return Notte(w, dove, con)
    }

    fun giornata(d: LocalDate, f: Figlio): List<Tappa> {
        val g = giorno(d, f.id ?: "")
        val p = notte(d.minusDays(1), f)
        val n = notte(d, f)
        val sc = scuola(d, f)
        val con = { s: String -> if (s.isBlank()) "" else "con $s" }
        val t = mutableListOf<Tappa>()
        val pom = g?.pom
        val pomNome = pom?.let { persona(it.chi, it.con) } ?: ""
        val pomFine = pom?.alle?.takeIf(::isOra) ?: "20:00"
        val perNotte = n.con.ifBlank { nome(n.chi) }
        if (sc != null) {
            val acc = g?.acc?.takeIf { it.isNotEmpty() } ?: p.chi
            val rit = g?.rit?.takeIf { it.isNotEmpty() } ?: pom?.chi ?: n.chi
            val accNome = if (g?.acc.isNullOrEmpty()) p.con.ifBlank { nome(acc) } else persona(acc, g?.accN ?: "")
            val ritNome = when {
                !g?.rit.isNullOrEmpty() -> persona(rit, g?.ritN ?: "")
                pom != null -> pomNome
                else -> n.con.ifBlank { nome(rit) }
            }
            t += Tappa("Mattina", p.dove, con(p.con), p.chi, 0.0)
            t += Tappa(sc.first, "Porta a scuola: $accNome", "", acc, minuti(sc.first).toDouble())
            t += Tappa("${sc.first}–${sc.second}", sc.third, f.classe, "S", minuti(sc.first) + 0.1)
            t += Tappa(sc.second, "Ritira: $ritNome", "", rit, minuti(sc.second).toDouble())
            if (pom != null) {
                t += Tappa("${sc.second}–$pomFine", "Pomeriggio con $pomNome", pom.dove, pom.chi, minuti(sc.second) + 0.3)
                t += Tappa(pomFine, "Passaggio a $perNotte per la notte", "", n.chi, minuti(pomFine).toDouble())
            }
        } else if (pom != null) {
            val c = chiuso(d)
            if (c != null) t += Tappa("", "Niente scuola: ${c.nome.ifBlank { "chiusura" }}", "", "S", -1.0)
            else if (g?.noSc == true) t += Tappa("", "Niente scuola oggi", "", "S", -1.0)
            if (p.chi != pom.chi) t += Tappa("Mattina", p.dove, con(p.con), p.chi, 0.0)
            t += Tappa("Fino alle $pomFine", "Con $pomNome", pom.dove, pom.chi, 1.0)
            t += Tappa(pomFine, "Passaggio a $perNotte per la notte", "", n.chi, minuti(pomFine).toDouble())
        } else {
            val c = chiuso(d)
            if (c != null) t += Tappa("", "Niente scuola: ${c.nome.ifBlank { "chiusura" }}", "", "S", -1.0)
            else if (g?.noSc == true) t += Tappa("", "Niente scuola oggi", "", "S", -1.0)
            val oc = fam?.oraCambio?.takeIf(::isOra) ?: "18:00"
            if (p.chi != n.chi || p.dove != n.dove) {
                t += Tappa("Fino alle $oc", p.dove, con(p.con), p.chi, 0.0)
                t += Tappa(oc, "Passaggio a ${n.con.ifBlank { nome(n.chi) }}", "", n.chi, minuti(oc).toDouble())
            } else {
                t += Tappa("Di giorno", n.dove, con(n.con), n.chi, 0.0)
            }
        }
        g?.impegni?.filter { isOra(it.dalle) }?.forEach {
            t += Tappa(if (isOra(it.alle)) "${it.dalle}–${it.alle}" else it.dalle, it.dove.ifBlank { "Impegno" }, con(it.con), "I", minuti(it.dalle) + 0.2)
        }
        t += Tappa("Sera e notte", n.dove, con(n.con), n.chi, 1e5)
        return t.sortedBy { it.ordine }
    }

    // ---------- calendario ----------
    fun segna(date: Collection<LocalDate>, figliIds: List<String>, chi: String) = lancia(cosa = "segnare i giorni") {
        val now = Instant.now().toString()
        val righe = date.flatMap { d ->
            figliIds.map { id -> (giorno(d, id) ?: Giorno(fid, d.toString(), id)).copy(chi = chi, autore = me, updatedAt = now) }
        }
        if (righe.isEmpty()) return@lancia
        Supa.client.from("giorni").upsert(righe) { onConflict = "famiglia_id,data,figlio_id" }
        giorni = giorni + righe.associateBy { "${it.data}|${it.figlioId}" }
    }

    fun salvaGiorno(g: Giorno, dopo: () -> Unit) = lancia(dopo, "salvare la giornata") {
        val r = g.copy(famigliaId = fid, autore = me, updatedAt = Instant.now().toString())
        Supa.client.from("giorni").upsert(r) { onConflict = "famiglia_id,data,figlio_id" }
        giorni = giorni + ("${r.data}|${r.figlioId}" to r)
    }

    fun aggiungiEvento(e: Evento, dopo: () -> Unit) = lancia(dopo) {
        Supa.client.from("eventi").insert(e.copy(famigliaId = fid, autore = me))
        eventi = lista("eventi", "data")
    }

    fun eliminaEvento(id: String) = lancia {
        Supa.client.from("eventi").delete { filter { eq("id", id) } }
        eventi = eventi.filter { it.id != id }
    }

    // ---------- spese ----------
    /** Positivo: B deve ad A. */
    fun saldo(): Int {
        var o = 0
        for (s in spese) {
            if (s.stato != "ok") continue
            if (s.tipo == "rimborso") o += if (s.pagato == "A") s.cent else -s.cent
            else {
                val q = s.quotaA.coerceIn(0, 100) / 100.0
                o += if (s.pagato == "A") Math.round(s.cent * (1 - q)).toInt() else -Math.round(s.cent * q).toInt()
            }
        }
        return o
    }

    fun aggiungiSpesa(ctx: Context, s: Spesa, file: Uri?, dopo: () -> Unit) = lancia(dopo, "salvare la spesa") {
        val path = file?.let { carica(ctx, it, "scontrini") }
        Supa.client.from("spese").insert(s.copy(famigliaId = fid, autore = me, filePath = path, stato = "attesa"))
        spese = lista("spese", "data", false)
    }

    fun rispondiSpesa(id: String, ok: Boolean, nota: String = "") = lancia {
        Supa.client.from("spese").update({
            set("stato", if (ok) "ok" else "no")
            set("risp_nota", nota)
        }) { filter { eq("id", id) } }
        spese = lista("spese", "data", false)
    }

    fun eliminaSpesa(s: Spesa) = lancia {
        s.filePath?.let { runCatching { Supa.client.storage.from("file").delete(it) } }
        Supa.client.from("spese").delete { filter { eq("id", s.id ?: "") } }
        spese = spese.filter { it.id != s.id }
    }

    // ---------- messaggi ----------
    fun invia(testo: String) = lancia(cosa = "inviare il messaggio") {
        Supa.client.from("messaggi").insert(Messaggio(famigliaId = fid, autore = me, testo = testo.trim()))
        messaggi = lista("messaggi", "id")
    }

    fun nonLetti(): Int {
        val l = letture[me]?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: Instant.EPOCH
        return messaggi.count { m -> m.autore != me && (m.createdAt?.let { runCatching { Instant.parse(it) }.getOrNull() } ?: Instant.EPOCH).isAfter(l) }
    }

    fun segnaLetti() {
        if (nonLetti() == 0) return
        viewModelScope.launch {
            try {
                val now = Instant.now().toString()
                Supa.client.from("letture").upsert(Lettura(fid, me, now)) { onConflict = "famiglia_id,ruolo" }
                letture = letture + (me to now)
            } catch (_: Exception) {}
        }
    }

    // ---------- file ----------
    private suspend fun carica(ctx: Context, uri: Uri, cartella: String): String {
        val tipo = ctx.contentResolver.getType(uri) ?: ""
        val pdf = tipo == "application/pdf"
        val bytes = if (pdf) leggiFile(ctx, uri) else comprimiFoto(ctx, uri)
        val path = "$fid/$cartella/${UUID.randomUUID()}.${if (pdf) "pdf" else "jpg"}"
        Supa.client.storage.from("file").upload(path, bytes) {
            upsert = false
            contentType = if (pdf) ContentType.Application.Pdf else ContentType.Image.JPEG
        }
        return path
    }

    suspend fun url(path: String): String? {
        urlCache[path]?.let { return it }
        return try {
            val u = Supa.client.storage.from("file").createSignedUrl(path, 12.hours)
            urlCache[path] = u
            u
        } catch (_: Exception) {
            null
        }
    }

    suspend fun scarica(path: String): ByteArray? = try {
        Supa.client.storage.from("file").downloadAuthenticated(path)
    } catch (e: Exception) {
        avviso = "Non riesco a scaricare la foto."
        null
    }

    fun caricaFoto(ctx: Context, uris: List<Uri>, didascalia: String, figlioId: String?, data: LocalDate, dopo: () -> Unit) = lancia(dopo) {
        uris.forEach { u ->
            val p = carica(ctx, u, "foto")
            Supa.client.from("foto").insert(Foto(famigliaId = fid, path = p, didascalia = didascalia, figlioId = figlioId, data = data.toString(), autore = me))
        }
        foto = lista("foto", "data", false)
    }

    fun eliminaFoto(f: Foto) = lancia {
        runCatching { Supa.client.storage.from("file").delete(f.path) }
        Supa.client.from("foto").delete { filter { eq("id", f.id ?: "") } }
        foto = foto.filter { it.id != f.id }
    }

    fun aggiungiDocumento(ctx: Context, d: Documento, file: Uri?, dopo: () -> Unit) = lancia(dopo) {
        val p = file?.let { carica(ctx, it, "documenti") }
        Supa.client.from("documenti").insert(d.copy(famigliaId = fid, autore = me, path = p))
        documenti = lista("documenti", "scadenza")
    }

    fun eliminaDocumento(d: Documento) = lancia {
        d.path?.let { runCatching { Supa.client.storage.from("file").delete(it) } }
        Supa.client.from("documenti").delete { filter { eq("id", d.id ?: "") } }
        documenti = documenti.filter { it.id != d.id }
    }

    // ---------- figli e famiglia ----------
    fun salvaFiglio(f: Figlio, dopo: () -> Unit) = lancia(dopo) {
        val r = f.copy(famigliaId = fid)
        if (r.id == null) Supa.client.from("figli").insert(r)
        else Supa.client.from("figli").update(r) { filter { eq("id", r.id) } }
        figli = lista("figli", "created_at")
    }

    fun eliminaFiglio(id: String, dopo: () -> Unit) = lancia(dopo) {
        Supa.client.from("figli").delete { filter { eq("id", id) } }
        aggiorna()
    }

    /** Cancella l'account. Se nella famiglia non resta nessuno, cancella anche tutti i dati e i file. */
    fun eliminaAccount(dopo: () -> Unit) = lancia(dopo, "eliminare l'account") {
        if (collegati <= 1 && fid.isNotEmpty()) {
            for (c in listOf("foto", "scontrini", "documenti")) {
                runCatching {
                    val l = Supa.client.storage.from("file").list("$fid/$c")
                    if (l.isNotEmpty()) Supa.client.storage.from("file").delete(l.map { "$fid/$c/${it.name}" })
                }
            }
        }
        Supa.client.postgrest.rpc("elimina_account", buildJsonObject {})
        runCatching { Supa.client.auth.signOut() }
        fam = null
        stato = Stato.Ospite
    }

    fun salvaFamiglia(f: Famiglia, dopo: () -> Unit) = lancia(dopo, "salvare le impostazioni") {
        Supa.client.from("famiglie").update(f) { filter { eq("id", f.id) } }
        fam = f
    }
}
