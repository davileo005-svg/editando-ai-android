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
@file:Suppress("unused")
package android.text
import android.graphics.*
class TextPaint(f:Int=0):Paint(f)
object TextUtils{enum class TruncateAt{END}}
open class Layout{enum class Alignment{ALIGN_CENTER,ALIGN_NORMAL}}
class StaticLayout(val ls:List<String>,val tp:TextPaint,val width:Int,val al:Layout.Alignment,val lh:Float,val asc:Float):Layout(){val paint get()=tp;val lineCount get()=ls.size;val height get()=(lh*ls.size).toInt()
 fun getLineWidth(i:Int)=tp.measureText(ls[i]);fun getLineLeft(i:Int)=if(al==Layout.Alignment.ALIGN_CENTER)(width-getLineWidth(i))/2 else 0f;fun getLineRight(i:Int)=getLineLeft(i)+getLineWidth(i);fun getLineTop(i:Int)=(lh*i).toInt();fun getLineBottom(i:Int)=(lh*(i+1)).toInt()
 fun draw(c:Canvas){ls.forEachIndexed{i,s->c.drawText(s,getLineLeft(i),lh*i+asc,tp)}}
 class Builder(val t:String,val tp:TextPaint,val w:Int){var a=Layout.Alignment.ALIGN_NORMAL;var m=1f;var mx=999;var el=false
  companion object{fun obtain(t:CharSequence,a:Int,b:Int,tp:TextPaint,w:Int)=Builder(t.toString(),tp,w)}
  fun setAlignment(x:Layout.Alignment)=apply{a=x};fun setLineSpacing(x:Float,y:Float)=apply{m=y};fun setIncludePad(b:Boolean)=apply{};fun setMaxLines(n:Int)=apply{mx=n};fun setEllipsize(e:TextUtils.TruncateAt)=apply{el=true}
  fun build():StaticLayout{val o=ArrayList<String>();for(par in t.split("\n")){var l="";for(p in par.split(" ")){val n=if(l.isEmpty())p else "$l $p";if(tp.measureText(n)>w&&l.isNotEmpty()){o+=l;l=p}else l=n};o+=l}
   var r:List<String> =o;if(o.size>mx)r=o.take(mx).let{it.dropLast(1)+(it.last()+"…")}
   val lm=tp.font().getLineMetrics("Ag",frc);return StaticLayout(r,tp,w,a,(lm.ascent+lm.descent)*m,lm.ascent)}}}
