package com.iappyx.launcher.ravenos
enum class RavenHauntMode { CALM,LIVED_IN,HAUNTED,FERAL,APOCALYPSE }
object RavenMarkerBus { data class Marker(val id:String,val key:String,val detail:String,val at:Long,val salience:Int,val tags:Set<String>) }
object RavenComplexEventOS { data class Result(val occurrence:Int,val tags:Set<String>) }
