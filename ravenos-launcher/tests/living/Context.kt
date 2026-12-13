package android.content
class Context {
    companion object { const val MODE_PRIVATE=0 }
    val applicationContext:Context get()=this
    private val stores=mutableMapOf<String,Prefs>()
    fun getSharedPreferences(name:String,mode:Int):Prefs = stores.getOrPut(name){Prefs()}
}
class Prefs {
    private val data=mutableMapOf<String,Any?>()
    fun getLong(key:String,fallback:Long):Long = data[key] as? Long ?: fallback
    fun getString(key:String,fallback:String?):String? = data[key] as? String ?: fallback
    fun edit()=Editor()
    inner class Editor {
        fun putLong(key:String,v:Long)=apply{data[key]=v}
        fun putString(key:String,v:String?)=apply{data[key]=v}
        fun clear()=apply{data.clear()}
        fun apply(){}
    }
}
