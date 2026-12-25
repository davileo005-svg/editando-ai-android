/*
 * Peça da prévia dos modelos no computador (veja ver.py). Não entra no app.
 *
 * O motor do app (Motor.kt, Elementos.kt e Modelo.kt) usa classes que só existem no Android. Para rodar o mesmo
 * código aqui, os arquivos desta pasta imitam o mínimo dessas classes com o Java comum:
 *   g.kt    desenho (Canvas, Paint, Path, Bitmap, filtros, sombras) em cima do Java2D
 *   t.kt    texto em várias linhas (StaticLayout)
 *   j.kt    leitura de JSON (org.json) em cima do Gson
 *   main.kt lê os modelos, põe as fotos de exemplo e salva uma tira de 6 instantes por modelo
 *
 * O resultado é muito parecido com o do celular, mas não idêntico: emojis e sombras podem mudar um pouco.
 * Se Motor.kt passar a usar algo novo do Android e a compilação reclamar, acrescente aqui só o que faltou.
 */
import ai.editando.app.modelos.*
import android.graphics.*
import java.io.File
import javax.imageio.ImageIO
object Batida0
fun tam(f:String,b:Int)=when(f){"1:1"->b to b;"4:5"->b to b*5/4;"16:9"->b*16/9 to b;else->b to b*16/9}
fun main(a:Array<String>){val (js,capas,fd,out)=a;val so=a.getOrNull(4)?.split(",");val F=HashMap<String,Typeface>();File(fd).listFiles()!!.forEach{F[it.nameWithoutExtension]=Typeface.createFromFile(it)}
 val ms=File(js).listFiles()!!.filter{it.name.startsWith("modelos2_")}.sortedBy{it.name}.flatMap{LeitorModelos.catalogo(it.readText()).modelos}
 println("${ms.size} modelos lidos");val C=HashMap<String,Bitmap?>()
 fun f(n:String)=C.getOrPut(n){val z=File(capas,"$n.png");if(z.exists())Bitmap(ImageIO.read(z)) else {println("SEM FOTO $n");null}}
 for(m in ms){if(so!=null&&m.id !in so)continue;val(w,h)=tam(m.formato,300);val ft=m.grupos.mapIndexed{i,g->g to(if(m.capas.isEmpty())null else f(m.capas[i%m.capas.size]))}.toMap();if(m.capas.size!=m.grupos.size)println("${m.id}: ${m.grupos.size} midias, ${m.capas.size} capas")
  val mt=Motor(m,emptyMap(),"pt",w,h,{F[it]?:Typeface.DEFAULT_BOLD});val n=6;val im=java.awt.image.BufferedImage(w*n+5*n,h,1);val t0=if(m.capaT>=0)m.capaT else 0.8
  for(k in 0 until n){val t=if(k==0)t0 else m.duracao*(k-0.5)/(n-1);val b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888);mt.desenharQuadro(Canvas(b),t){g,_,_->ft[g]};im.createGraphics().drawImage(b.i,k*(w+5),0,null)}
  ImageIO.write(im,"png",File(out,"${m.id}.png"))}}
