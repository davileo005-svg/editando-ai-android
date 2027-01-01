package ai.editando.app.ui

import ai.editando.app.tr
import android.graphics.Matrix
import androidx.media3.effect.MatrixTransformation
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** Os jeitos de a câmera se mexer sozinha. */
object TiposZoom {
    val TODOS = listOf(
        Escolha("fala", tr("Na fala"), tr("Aproxima no começo de algumas frases, segura e volta. O mais usado.")),
        Escolha("editor", tr("Duas câmeras"), tr("Troca entre plano aberto e fechado nos cortes, e a imagem nunca fica parada. É o que os editores profissionais fazem.")),
        Escolha("corte", tr("A cada corte"), tr("Um pedaço de longe, o outro de perto. Parece que você gravou com duas câmeras.")),
        Escolha("palavra", tr("Na palavra forte"), tr("Dá um pulo de zoom rápido quando sai uma palavra importante.")),
        Escolha("lento", tr("Aproximando"), tr("Chega perto bem devagar o tempo todo, como em filme.")),
        Escolha("afasta", tr("Afastando"), tr("Começa a frase de perto e vai abrindo.")),
        Escolha("vaivem", tr("Vai e vem"), tr("Aproxima e afasta sem parar. Com música, acompanha a batida.")),
        Escolha("balanco", tr("Câmera na mão"), tr("Balança de leve, como se alguém estivesse segurando a câmera.")),
    )
}

/**
 * Câmera do vídeo: junta o zoom, o rosto e as transições dos cortes. [em] devolve zoom, x, y (metade da
 * tela = 1, y para cima) e giro em graus. A prévia usa [em]; a exportação usa a matriz.
 */
class CameraVideo(private val aspecto: Float, val em: (Double) -> FloatArray) : MatrixTransformation {
    override fun getMatrix(presentationTimeUs: Long): Matrix {
        val v = em(presentationTimeUs / 1_000_000.0)
        val m = Matrix()
        if (v[3] != 0f) {
            // gira na proporção certa da tela, senão a imagem entorta
            m.postScale(aspecto, 1f)
            m.postRotate(v[3])
            m.postScale(1f / aspecto, 1f)
        }
        m.postScale(v[0], v[0])
        m.postTranslate(v[1], v[2])
        return m
    }
}

/** Faz a câmera usar o relógio do trecho. */
fun comRelogio(m: MatrixTransformation, r: RelogioTrecho): MatrixTransformation =
    MatrixTransformation { ts -> m.getMatrix(r.us(ts)) }

private fun suave(e: Double): Float = e.coerceIn(0.0, 1.0).let { it * it * (3 - 2 * it) }.toFloat()

/** A câmera do vídeo, com a aproximação do final quando a pessoa liga. */
fun criarZoom(
    pr: Projeto, plano: Plano, frases: List<Frase>, destaques: List<Destaque>, aspecto: Float, rosto: TrilhaRosto? = null, fx: Float = 1f, fy: Float = 1f,
    visivel: ((Double) -> Pair<Float, Float>)? = null,
): CameraVideo? = Fechamentos.camera(pr, plano, aspecto, cameraDoVideo(pr, plano, frases, destaques, aspecto, rosto, fx, fy, visivel))

private fun cameraDoVideo(
    pr: Projeto,
    plano: Plano,
    frases: List<Frase>,
    destaques: List<Destaque>,
    aspecto: Float,
    rosto: TrilhaRosto? = null,
    fx: Float = 1f,
    fy: Float = 1f,
    /** Com várias mídias, a parte visível de cada uma muda com o tempo. */
    visivel: ((Double) -> Pair<Float, Float>)? = null,
): CameraVideo? {
    val trocas = Transicoes.doProjeto(pr, plano)
    // cada vídeo pode ter o seu zoom
    val ajustes = (if (plano.cenas.isEmpty()) emptyList() else plano.cenas.filter { !it.midia.foto }.map { pr.zoomDe(it.midia) }).ifEmpty { listOf(pr.zoomGeral()) }.distinct()
    if (ajustes.none { it.zoom } && rosto == null && trocas.isEmpty() && plano.cenas.none { it.midia.foto }) return null
    // Seguindo o rosto, o vídeo fica sempre um pouco mais perto: sobra espaço para a câmera andar.
    // seguir uma pessoa: aproxima para ter espaço de acompanhar; "mostrar todos" não aproxima
    val seguir = rosto != null && pr.quemSeguir != "todos"
    // Quanto a câmera aproxima para ter espaço de seguir: Suave pouco, Forte bastante (rosto grande na tela).
    val base = if (!seguir) 1f else when (pr.nivelRosto) { "suave" -> 1.15f; "forte" -> 1.45f; else -> 1.28f }
    // Onde o rosto fica na tela (como nos vídeos de referência: centralizado e na parte de cima).
    // Em coordenadas da GPU (y para cima): 0,22 ≈ olhos a 39% da altura, a partir do topo.
    val alvoY = if (seguir) 0.22f else 0f
    // "Na fala": aproxima em alguns momentos, segura uns 2,5 s e espera pelo menos 4 s até o próximo.
    val inicios = mutableListOf<Double>()
    val fins = mutableListOf<Double>()
    var livreEm = 1.5
    for (f in frases) {
        if (f.inicio >= livreEm) {
            inicios += f.inicio
            fins += f.inicio + 2.6
            livreEm = f.inicio + 2.6 + 4.0
        }
    }
    val fortes = ArrayList<Double>().apply {
        for (f in frases) for (p in f.palavras) if (p.forte && p.inicio - (lastOrNull() ?: -9.0) >= 2.0) add(p.inicio)
        // fala sem palavra forte: usa o começo de uma frase a cada tanto
        if (isEmpty()) for (f in frases) if (f.inicio - (lastOrNull() ?: -9.0) >= 5.0) add(f.inicio)
    }
    // tremer demais cansa: no máximo uma vez a cada 5 segundos
    val tremer = if (ajustes.any { it.tremida }) ArrayList<Double>().apply { for (t in destaques.map { it.inicio }.ifEmpty { fortes }) if (t - (lastOrNull() ?: -9.0) >= 5.0) add(t) }.toDoubleArray() else DoubleArray(0)

    // "Vai e vem": com música, uma volta a cada 4 batidas, chegando perto bem em cima da batida
    val volta = if (pr.musica && pr.bpmMusica > 40f) 240.0 / pr.bpmMusica else 5.0
    val noRitmo = volta != 5.0

    fun movimento(a: AjusteZoom, estilo: String): (Double) -> Float {
        val nivel = when (a.intensidadeZoom) { "suave" -> 1.06f; "forte" -> 1.18f; "maximo" -> 1.32f; else -> 1.11f }
        val cinema = estilo == "cinematografico" && a.tipoZoom == "fala"

        // "A cada corte": em que segundo começa cada pedaço (os muito curtos ficam junto com o anterior)
        val pedacos = ArrayList<Double>().apply {
            add(0.0)
            for (i in plano.trechos.indices) {
                val t = plano.comeco(i)
                if (t - last() >= (if (a.tipoZoom == "editor") 2.2 else 0.9)) add(t)
            }
            // vídeo sem cortes: troca a cada 2 frases, para o efeito existir
            if (size < 3 || a.tipoZoom == "editor") {
                // plano que duraria muito também troca, sempre no começo de uma frase
                val junto = (this + frases.map { it.inicio }).sorted()
                clear()
                for (t in junto) if (isEmpty() || t - last() >= (if (a.tipoZoom == "editor") 3.4 else 2.4)) add(t)
            }
        }
        fun zoomEm(t: Double): Float {
            if (!a.zoom) return 1f
            if (cinema) return 1f + (nivel - 1f) * suave(1.0 - kotlin.math.abs((t % 16.0) / 8.0 - 1.0))
            return when (a.tipoZoom) {
                "editor" -> {
                    val i = pedacos.indexOfLast { t >= it - 0.001 }.coerceAtLeast(0)
                    val fim = pedacos.getOrNull(i + 1) ?: (pedacos[i] + 6.0)
                    // desliza bem devagar enquanto o plano dura: um para dentro, o outro para fora
                    val anda = ((t - pedacos[i]) / maxOf(2.5, fim - pedacos[i])).coerceIn(0.0, 1.0).toFloat()
                    val perto = 1f + (nivel - 1f) * 1.35f
                    if (i % 2 == 0) 1f + (nivel - 1f) * 0.42f * anda else perto + (nivel - 1f) * 0.30f * (1f - anda)
                }
                "corte" -> if (pedacos.indexOfLast { t >= it - 0.001 } % 2 == 1) nivel + 0.03f else 1f
                "palavra" -> {
                    val i = fortes.indexOfLast { t >= it - 0.05 }
                    if (i < 0) 1f else {
                        val d = t - fortes[i] + 0.05
                        1f + (nivel + 0.04f - 1f) * (if (d < 0.12) suave(d / 0.12) else if (d < 0.75) 1f else 1f - suave((d - 0.75) / 0.35))
                    }
                }
                "lento" -> {
                    // sobe por 9 s e volta em 1 s, para nunca dar um tranco
                    val c = t % 10.0
                    1f + (nivel - 1f) * 1.25f * (if (c < 9.0) (c / 9.0).toFloat() else 1f - suave(c - 9.0))
                }
                "afasta" -> {
                    val i = inicios.indexOfLast { t >= it }
                    val d = if (i < 0) t else t - inicios[i]
                    val sobe = if (i < 0) 1f else suave(d / 0.25)
                    1f + (nivel - 1f) * 1.2f * sobe * (1f - suave((d - 0.25) / 3.6))
                }
                "vaivem" -> if (noRitmo) 1f + (nivel - 1f) * 0.75f * (0.5f + 0.5f * cos((t - pr.faseMusica) * 2 * PI / volta).toFloat()) else 1f + (nivel - 1f) * (0.5f - 0.5f * cos(t * 2 * PI / volta).toFloat())
                "balanco" -> 1f + (nivel - 1f) * 0.9f
                else -> {
                    var v = 1f
                    for (i in inicios.indices) {
                        if (t < inicios[i]) break
                        if (t <= fins[i] + 0.35) {
                            val e = when {
                                t < inicios[i] + 0.35 -> (t - inicios[i]) / 0.35
                                t > fins[i] -> 1.0 - (t - fins[i]) / 0.35
                                else -> 1.0
                            }
                            v = 1f + (nivel - 1f) * suave(e)
                        }
                    }
                    v
                }
            }
        }
        return ::zoomEm
    }
    val doVideo = plano.cenas.associate { it.midia.id to (pr.zoomDe(it.midia) to pr.estiloDe(it.midia)) }
    val geral = ajustes[0] to pr.estilo
    val movimentos = (doVideo.values + geral).distinct().associateWith { movimento(it.first, it.second) }

    // onde a pessoa pediu sem zoom, a imagem volta macia para o tamanho normal
    val semZoom = Partes.naSaida(plano, pr.partes, Parte.SEM_ZOOM)

    return CameraVideo(aspecto) { t ->
        val cena = plano.cenaEm(t)
        val foto = cena?.midia?.foto == true
        val par = cena?.let { doVideo[it.midia.id] } ?: geral
        val ajuste = par.first
        // a foto inteira se mexe por dentro da tela (MovimentoFoto.dentro): a câmera fica parada
        val passeio = if (foto && cena != null && !Encaixe.encher(pr, cena.midia, cena.midia.proporcao, aspecto)) floatArrayOf(1f, 0f, 0f)
        else if (foto && cena != null) MovimentoFoto.em(MovimentoFoto.tipo(cena.midia, cena.indice, pr.versaoAutomatica), (t - cena.inicio) / (cena.fim - cena.inicio).coerceAtLeast(0.1), t - cena.inicio) else null
        val livre = if (semZoom.isEmpty()) 1f else Partes.fora(semZoom, t)
        var z = passeio?.get(0) ?: movimentos[par]?.invoke(t)?.let { 1f + (it - 1f) * livre } ?: 1f
        var x = 0f
        var y = 0f
        var giro = 0f
        var tremor = -1.0
        if (!foto && ajuste.tremida) for (d in tremer) if (t >= d && t < d + 0.3) tremor = d
        if (livre < 0.5f) tremor = -1.0
        if (tremor >= 0) z = maxOf(z, 1.05f)
        val r = if (foto || rosto?.existe(t) != true) null else rosto.em(t)
        val (vx, vy) = visivel?.invoke(t) ?: (fx to fy)
        var zb = if (r == null) 1f else base
        // Forte: o rosto fica sempre do mesmo tamanho (aproxima quando a pessoa se afasta e vice-versa)
        if (seguir && r != null && pr.nivelRosto == "forte") zb = (0.34f / (r[2] / vy).coerceAtLeast(0.05f)).coerceIn(1.3f, 1.9f)
        z *= zb
        // Câmera que segue o rosto: arrasta a imagem para o rosto ficar no ponto certo da tela,
        // até o limite do zoom (nunca mostra borda preta).
        if (passeio != null) {
            x = passeio[1]
            y = passeio[2]
        } else if (r != null) {
            val p = Rosto.pontoSaida(r, vx, vy)
            val lim = z - 1f
            x = (-z * p[0]).coerceIn(-lim, lim)
            y = (alvoY - z * p[1]).coerceIn(-lim, lim)
        } else if (z > 1f && aspecto < 1.2f) {
            // sem seguir o rosto, aproxima para a parte de cima do meio, onde o rosto costuma estar (e não para o peito)
            y = -(z - 1f) * 0.30f
        }
        if (!foto && ajuste.zoom && ajuste.tipoZoom == "balanco") {
            // soma de ondas lentas: parece mão, não máquina; sempre dentro da sobra do zoom
            val f = (z - 1f) * 0.42f
            x += f * (sin(t * 1.3) + 0.6 * sin(t * 2.9 + 1)).toFloat() * 0.6f
            y += f * (sin(t * 1.7 + 2) + 0.5 * sin(t * 3.7)).toFloat() * 0.6f
        }
        if (tremor >= 0) {
            val dt = t - tremor
            val amp = 0.012 * (1.0 - dt / 0.3)
            x += (sin(dt * 90) * amp).toFloat()
            y += (cos(dt * 70) * amp).toFloat()
        }
        Transicoes.atual(trocas, t)?.let { Transicoes.mover(it, t) }?.let {
            z *= it[0]
            x = x * it[0] + it[1]
            y = y * it[0] + it[2]
            giro = it[3]
        }
        floatArrayOf(z, x, y, giro)
    }
}
