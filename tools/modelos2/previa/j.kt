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
package org.json
import com.google.gson.*
fun un(e:JsonElement?):Any?=when{e==null->null;e.isJsonNull->JSONObject.NULL;e.isJsonObject->JSONObject(e.asJsonObject);e.isJsonArray->JSONArray(e.asJsonArray);e.asJsonPrimitive.isString->e.asString;e.asJsonPrimitive.isBoolean->e.asBoolean;else->e.asDouble}
class JSONObject(val o:JsonObject){constructor(s:String):this(JsonParser.parseString(s).asJsonObject);companion object{@JvmField val NULL=Any()}
 fun has(k:String)=o.has(k);fun isNull(k:String)=!o.has(k)||o.get(k).isJsonNull;fun opt(k:String)=un(o.get(k));fun optString(k:String,d:String="")=if(isNull(k))d else o.get(k).asString;fun getString(k:String)=o.get(k).asString;fun getInt(k:String)=o.get(k).asInt;fun optInt(k:String,d:Int=0)=if(isNull(k))d else o.get(k).asInt;fun optLong(k:String,d:Long)=if(isNull(k))d else o.get(k).asLong;fun optDouble(k:String,d:Double)=if(isNull(k))d else o.get(k).asDouble;fun optBoolean(k:String,d:Boolean)=if(isNull(k))d else o.get(k).asBoolean
 fun getJSONArray(k:String)=JSONArray(o.getAsJsonArray(k));fun optJSONArray(k:String)=if(isNull(k))null else getJSONArray(k);fun optJSONObject(k:String)=if(isNull(k))null else JSONObject(o.getAsJsonObject(k));fun getJSONObject(k:String)=JSONObject(o.getAsJsonObject(k));fun keys():Iterator<String> =o.keySet().iterator()}
class JSONArray(val a:JsonArray){fun length()=a.size();fun getString(i:Int)=a[i].asString;fun getJSONObject(i:Int)=JSONObject(a[i].asJsonObject)}
