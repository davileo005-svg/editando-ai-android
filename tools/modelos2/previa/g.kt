@file:Suppress("UNUSED_PARAMETER","unused")
package android.graphics
import java.awt.*
import java.awt.geom.*
import java.awt.image.*
import java.awt.RenderingHints as RH
object Color{const val BLACK= -0x1000000;const val WHITE= -1
 fun red(c:Int)=(c shr 16)and 255;fun green(c:Int)=(c shr 8)and 255;fun blue(c:Int)=c and 255;fun alpha(c:Int)=c ushr 24
 fun rgb(r:Int,g:Int,b:Int)=(255 shl 24)or(r shl 16)or(g shl 8)or b
 fun parseColor(s:String):Int{val h=s.removePrefix("#");return if(h.length==6)(0xFF000000 or h.toLong(16)).toInt() else if(h.length==8) h.toLong(16).toInt() else throw IllegalArgumentException(s)}}
class RectF(@JvmField var left:Float,@JvmField var top:Float,@JvmField var right:Float,@JvmField var bottom:Float){fun width()=right-left;fun height()=bottom-top;fun centerX()=(left+right)/2;fun centerY()=(top+bottom)/2;fun contains(x:Float,y:Float)=x>=left&&x<right&&y>=top&&y<bottom;fun r()=Rectangle2D.Float(left,top,width(),height())}
class Rect(@JvmField var left:Int,@JvmField var top:Int,@JvmField var right:Int,@JvmField var bottom:Int){fun width()=right-left;fun height()=bottom-top}
class Matrix{var a=AffineTransform();fun p(t:AffineTransform){a.preConcatenate(t)}
 fun postTranslate(x:Float,y:Float){p(AffineTransform.getTranslateInstance(x.toDouble(),y.toDouble()))};fun postScale(x:Float,y:Float){p(AffineTransform.getScaleInstance(x.toDouble(),y.toDouble()))}
 fun postRotate(d:Float){p(AffineTransform.getRotateInstance(Math.toRadians(d.toDouble())))};fun postConcat(m:Matrix){p(m.a)}}
class Path{enum class Direction{CW,CCW};enum class Op{DIFFERENCE};enum class FillType{EVEN_ODD};var s:Shape=Path2D.Float();val q get()=s as Path2D.Float
 var fillType:FillType?=null;set(v){field=v;q.windingRule=Path2D.WIND_EVEN_ODD}
 fun moveTo(x:Float,y:Float){q.moveTo(x,y)};fun lineTo(x:Float,y:Float){q.lineTo(x,y)};fun quadTo(a:Float,b:Float,x:Float,y:Float){q.quadTo(a,b,x,y)};fun cubicTo(a:Float,b:Float,c:Float,d:Float,x:Float,y:Float){q.curveTo(a,b,c,d,x,y)};fun close(){q.closePath()}
 fun addRect(r:RectF,d:Direction){q.append(r.r(),false)};fun addRoundRect(r:RectF,a:Float,b:Float,d:Direction){q.append(RoundRectangle2D.Float(r.left,r.top,r.width(),r.height(),a*2,b*2),false)}
 fun transform(m:Matrix){s=Path2D.Float(s,m.a)};fun op(o:Path,x:Op){val z=Area(s);z.subtract(Area(o.s));s=Path2D.Float(z)}}
class Typeface(val f:Font){companion object{const val BOLD=1;const val NORMAL=0;const val BOLD_ITALIC=3;val DEFAULT_BOLD=Typeface(Font("SansSerif",1,10));val SERIF=Typeface(Font("Serif",0,10));val MONOSPACE=Typeface(Font("Monospaced",0,10));fun create(t:Typeface,s:Int)=Typeface(t.f.deriveFont(s));fun create(t:String,s:Int)=Typeface(Font("SansSerif",s,10));fun createFromFile(f:java.io.File)=Typeface(Font.createFont(0,f))}}
open class Shader{enum class TileMode{CLAMP};var p:java.awt.Paint?=null}
class LinearGradient(x0:Float,y0:Float,x1:Float,y1:Float,cs:IntArray,pos:FloatArray?,t:TileMode):Shader(){constructor(a:Float,b:Float,c:Float,d:Float,e:Int,f:Int,t:TileMode):this(a,b,c,d,intArrayOf(e,f),null,t);init{p=LinearGradientPaint(x0,y0,x1,y1,pos?:FloatArray(cs.size){it/(cs.size-1f)},Array(cs.size){Color(cs[it],true)})}}
class RadialGradient(x:Float,y:Float,r:Float,cs:IntArray,pos:FloatArray,t:TileMode):Shader(){init{p=RadialGradientPaint(x,y,r,pos,Array(cs.size){java.awt.Color(cs[it],true)})}}
private fun Color(c:Int,a:Boolean)=java.awt.Color(c,a)
class BlurMaskFilter(val r:Float,b:Blur){enum class Blur{NORMAL,SOLID}}
class ColorMatrix(val m:FloatArray);class ColorMatrixColorFilter(val m:ColorMatrix)
open class Paint(f:Int=0){companion object{const val ANTI_ALIAS_FLAG=1;const val FILTER_BITMAP_FLAG=2};enum class Style{FILL,STROKE};enum class Cap{ROUND};enum class Join{ROUND}
 var color=Color.BLACK;var alpha:Int get()=color ushr 24;set(v){color=(color and 0xFFFFFF)or(v.coerceIn(0,255) shl 24)};var style=Style.FILL;var strokeWidth=0f;var strokeCap:Cap?=null;var strokeJoin:Join?=null;var shader:Shader?=null;var maskFilter:BlurMaskFilter?=null;var colorFilter:ColorMatrixColorFilter?=null
 var typeface:Typeface?=null;var textSize=12f;var letterSpacing=0f;var sh:FloatArray?=null;var shc=0
 fun setShadowLayer(r:Float,x:Float,y:Float,c:Int){sh=if(r>0)floatArrayOf(r,x,y) else null;shc=c}
 fun font():Font{val f=(typeface?:Typeface.DEFAULT_BOLD).f.deriveFont(textSize);return if(letterSpacing!=0f)f.deriveFont(mapOf(java.awt.font.TextAttribute.TRACKING to letterSpacing))else f}

 fun measureText(s:String)=if(s.isEmpty())0f else java.awt.font.TextLayout(s,font(),frc).advance}
val frc=java.awt.font.FontRenderContext(null,true,true)
class Bitmap(val i:BufferedImage){enum class Config{ARGB_8888};val width get()=i.width;val height get()=i.height
 companion object{fun createBitmap(w:Int,h:Int,c:Config)=Bitmap(BufferedImage(w,h,2));fun createBitmap(b:Bitmap,x:Int,y:Int,w:Int,h:Int):Bitmap{val r=BufferedImage(w,h,2);r.createGraphics().drawImage(b.i,-x,-y,null);return Bitmap(r)}
  fun createScaledBitmap(b:Bitmap,w:Int,h:Int,f:Boolean):Bitmap{val r=BufferedImage(w,h,2);val g=r.createGraphics();g.setRenderingHint(RH.KEY_INTERPOLATION,RH.VALUE_INTERPOLATION_BILINEAR);if(w>b.width)g.drawImage(b.i,0,0,w,h,null) else g.drawImage(b.i.getScaledInstance(w,h,Image.SCALE_AREA_AVERAGING),0,0,null);return Bitmap(r)}}}
class Canvas(val bm:Bitmap){class L(val t:AffineTransform,val c:Shape?,val img:BufferedImage?,val al:Int);var im=bm.i;var g=mk(im);val st=ArrayList<L>()
 fun mk(i:BufferedImage)=i.createGraphics().also{it.setRenderingHint(RH.KEY_ANTIALIASING,RH.VALUE_ANTIALIAS_ON);it.setRenderingHint(RH.KEY_INTERPOLATION,RH.VALUE_INTERPOLATION_BILINEAR);it.setRenderingHint(RH.KEY_STROKE_CONTROL,RH.VALUE_STROKE_PURE)}
 fun save():Int{st+=L(g.transform,g.clip,null,0);return st.size-1}
 fun saveLayerAlpha(r:RectF,a:Int):Int{st+=L(g.transform,g.clip,im,a);val n=BufferedImage(im.width,im.height,2);val h=mk(n);h.transform=g.transform;h.clip=g.clip;im=n;g=h;return st.size-1}
 fun restore(){val l=st.removeAt(st.size-1);if(l.img!=null){val n=im;im=l.img;g=mk(im);g.composite=AlphaComposite.getInstance(3,l.al/255f);g.drawImage(n,0,0,null);g.composite=AlphaComposite.SrcOver};g.transform=l.t;g.clip=l.c}
 fun restoreToCount(n:Int){while(st.size>n)restore()}
 fun translate(x:Float,y:Float){g.translate(x.toDouble(),y.toDouble())};fun rotate(d:Float){g.rotate(Math.toRadians(d.toDouble()))};fun rotate(d:Float,x:Float,y:Float){g.rotate(Math.toRadians(d.toDouble()),x.toDouble(),y.toDouble())};fun scale(x:Float,y:Float){g.scale(x.toDouble(),y.toDouble())};fun concat(m:Matrix){g.transform(m.a)}
 fun clipPath(p:Path){g.clip(p.s)};fun clipRect(a:Float,b:Float,c:Float,d:Float){g.clip(RectF(a,b,c,d).r())}
 fun fillS(s:Shape,p:Paint){val m=p.maskFilter;val z=if(p.style==Paint.Style.STROKE)BasicStroke(p.strokeWidth,if(p.strokeCap!=null)1 else 0,1).createStrokedShape(s) else s
  if(m!=null){val n=BufferedImage(im.width,im.height,2);val h=mk(n);h.transform=g.transform;h.color=java.awt.Color(p.color,true);h.fill(z);val k=(m.r*g.transform.scaleX.let{Math.abs(it)}).toInt().coerceAtLeast(1);val o=g.transform;g.transform=AffineTransform();g.drawImage(blur(n,k),0,0,null);g.transform=o;return}
  g.paint=p.shader?.p?:java.awt.Color(p.color,true);if(p.shader!=null&&p.alpha<255)g.composite=AlphaComposite.getInstance(3,p.alpha/255f);g.fill(z);g.composite=AlphaComposite.SrcOver}
 fun blur(b:BufferedImage,k:Int):BufferedImage{val f=4;val w=b.width/f;val h=b.height/f;var s=BufferedImage(w,h,3);var x=mk(s);x.drawImage(b,0,0,w,h,null);val r=(k/f).coerceAtLeast(1);val n=2*r+1;val ke=FloatArray(n){1f/n};repeat(2){for(kk in listOf(Kernel(n,1,ke),Kernel(1,n,ke))){val d=BufferedImage(w,h,3);ConvolveOp(kk,ConvolveOp.EDGE_NO_OP,null).filter(s,d);s=d}};val o=BufferedImage(b.width,b.height,2);mk(o).drawImage(s,0,0,b.width,b.height,null);return o}
 fun drawColor(c:Int){val o=g.transform;g.transform=AffineTransform();g.color=java.awt.Color(c,true);g.fillRect(0,0,im.width,im.height);g.transform=o}
 fun drawRect(a:Float,b:Float,c:Float,d:Float,p:Paint)=fillS(RectF(a,b,c,d).r(),p);fun drawRect(r:RectF,p:Paint)=fillS(r.r(),p)
 fun drawRoundRect(r:RectF,a:Float,b:Float,p:Paint)=fillS(RoundRectangle2D.Float(r.left,r.top,r.width(),r.height(),a*2,b*2),p)
 fun drawCircle(x:Float,y:Float,r:Float,p:Paint)=fillS(Ellipse2D.Float(x-r,y-r,2*r,2*r),p);fun drawPath(x:Path,p:Paint)=fillS(x.s,p)
 fun drawLine(a:Float,b:Float,c:Float,d:Float,p:Paint){g.paint=java.awt.Color(p.color,true);g.stroke=BasicStroke(p.strokeWidth.coerceAtLeast(0.5f));g.draw(Line2D.Float(a,b,c,d))}
 fun drawPoint(x:Float,y:Float,p:Paint)=fillS(Rectangle2D.Float(x,y,p.strokeWidth,p.strokeWidth),p.also{it.shader=null})
 fun drawText(s:String,x:Float,y:Float,p:Paint){if(s.isEmpty())return;val t=java.awt.font.TextLayout(s,p.font(),frc).getOutline(AffineTransform.getTranslateInstance(x.toDouble(),y.toDouble()))
  p.sh?.let{q->val z=Paint();z.color=p.shc;z.alpha=Color.alpha(p.shc)*p.alpha/255;z.maskFilter=BlurMaskFilter(q[0],BlurMaskFilter.Blur.NORMAL);save();translate(q[1],q[2]);fillS(t,z);restore()};fillS(t,p)}
 fun drawBitmap(b:Bitmap,s:Rect?,d:RectF,p:Paint){var i=b.i;val cm=p.colorFilter?.m?.m;if(cm!=null)i=filt(i,cm);if(p.alpha<255)g.composite=AlphaComposite.getInstance(3,p.alpha/255f);val r=s?:Rect(0,0,i.width,i.height)
  val o=g.transform;g.translate(d.left.toDouble(),d.top.toDouble());g.scale(d.width().toDouble()/r.width(),d.height().toDouble()/r.height());g.drawImage(i.getSubimage(r.left,r.top,r.width().coerceAtMost(i.width-r.left),r.height().coerceAtMost(i.height-r.top)),0,0,null);g.transform=o;g.composite=AlphaComposite.SrcOver}
 fun filt(i:BufferedImage,m:FloatArray):BufferedImage{
  val o=BufferedImage(i.width,i.height,2)
  for(y in 0 until i.height) for(x in 0 until i.width){
   val c=i.getRGB(x,y)
   val r=((c shr 16) and 255).toFloat(); val gg=((c shr 8) and 255).toFloat(); val b=(c and 255).toFloat(); val a=(c ushr 24).toFloat()
   val q=IntArray(3){l->(m[l*5]*r+m[l*5+1]*gg+m[l*5+2]*b+m[l*5+3]*a+m[l*5+4]).toInt().coerceIn(0,255)}
   val z:Int=(c and -0x1000000) or (q[0] shl 16) or (q[1] shl 8) or q[2]
   o.setRGB(x,y,z)
  }
  return o
 }
}
