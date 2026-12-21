package com.shimul.key

import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.abs

object Lexicon {
    private val common=setOf("about","after","again","also","always","and","any","are","because","been","before","being","best","but","can","come","could","day","did","different","do","does","done","each","even","every","first","for","from","get","give","go","good","great","had","has","have","he","her","here","him","his","how","i","if","in","into","is","it","its","just","know","like","little","long","look","make","many","may","me","more","most","much","my","new","no","not","now","of","on","one","only","or","other","our","out","over","people","please","say","see","she","should","so","some","still","such","take","than","that","the","their","them","then","there","these","they","thing","think","this","those","time","to","too","two","up","use","very","want","was","way","we","well","were","what","when","where","which","who","why","will","with","would","yes","you","your","hello","thanks","thank","today","tomorrow","yesterday","keyboard","typing","message","phone","work","home","friend","love","good morning","good night","bangladesh","shimul")
    fun suggest(prefix:String,prefs:SharedPreferences):List<String>{
        val p=prefix.lowercase(Locale.ROOT)
        if(p.isBlank())return emptyList()
        val custom=prefs.getString("dictionary","").orEmpty().split(",", "\n").map{it.trim()}.filter{it.isNotBlank()}
        return (custom+common).distinct().filter{it.startsWith(p)}.sortedWith(compareBy<String>{if(it==p)0 else 1}.thenBy{it.length}).take(3).ifEmpty{listOf(prefix)}
    }
    fun correct(word:String,prefs:SharedPreferences):String{
        val raw=word.trim();if(raw.length<3)return raw
        val lower=raw.lowercase(Locale.ROOT)
        val typo=mapOf("teh" to "the","adn" to "and","taht" to "that","thier" to "their","becuase" to "because","recieve" to "receive","seperate" to "separate","definately" to "definitely","woudl" to "would","yuo" to "you","dont" to "don't","doesnt" to "doesn't","isnt" to "isn't","cant" to "can't","wont" to "won't")
        typo[lower]?.let{return if(raw.first().isUpperCase())it.replaceFirstChar{c->c.uppercase()}else it}
        val custom=prefs.getString("dictionary","").orEmpty().split(",", "\n").map{it.trim().lowercase(Locale.ROOT)}
        if(lower in common||lower in custom)return raw
        val candidates=(common+custom).filter{abs(it.length-lower.length)<=1}
        val best=candidates.minByOrNull{distance(lower,it)}?:return raw
        return if(distance(lower,best)<=1)best else raw
    }
    private fun distance(a:String,b:String):Int{
        if(abs(a.length-b.length)>1)return 3
        var prev=IntArray(b.length+1){it}
        for(i in a.indices){val cur=IntArray(b.length+1);cur[0]=i+1;for(j in b.indices)cur[j+1]=minOf(cur[j]+1,prev[j+1]+1,prev[j]+if(a[i]==b[j])0 else 1);prev=cur}
        return prev[b.length]
    }
}
