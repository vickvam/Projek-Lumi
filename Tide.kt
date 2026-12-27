package io.github.aedev.flow.lumi

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.auth.api.identity.AuthorizationRequest
import com.google.android.gms.auth.api.identity.Identity
import com.google.android.gms.common.api.Scope
import io.github.aedev.flow.R
import io.github.aedev.flow.data.model.Video
import coil3.compose.AsyncImage
import kotlinx.coroutines.*
import java.text.DateFormat
import java.util.Date

private val ocean=Color(0xFF0531BA)
private val deep=Color(0xFF081958)
private val sky=Color(0xFF007DED)
private val foam=Color(0xFF11F3E4)
private val surface=Brush.linearGradient(listOf(deep,ocean,sky))
private val pill=RoundedCornerShape(50)

@Composable
private fun Currents(modifier:Modifier) {
    Canvas(modifier) {
        val w=size.width
        val h=size.height
        for(i in 0..3) {
            val y=h*(0.61f+0.063f*i)
            val p=Path().apply {
                moveTo(-w*.05f,y)
                cubicTo(w*.36f,y+h*.38f,w*.59f,y-h*.52f,w*1.05f,y-h*.22f)
                lineTo(w*1.05f,h);lineTo(-w*.05f,h);close()
            }
            drawPath(p,Brush.linearGradient(listOf(foam.copy(alpha=.22f),sky.copy(alpha=.12f),deep.copy(alpha=.23f))))
        }
        drawCircle(foam.copy(alpha=.42f),w*.009f,Offset(w*.18f,h*.31f))
        drawCircle(Color.White.copy(alpha=.26f),w*.015f,Offset(w*.76f,h*.22f))
    }
}

@Composable
fun TideWelcome(finish:()->Unit) {
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
        .verticalScroll(rememberScrollState()),horizontalAlignment=Alignment.CenterHorizontally) {
        Box(Modifier.fillMaxWidth().height(278.dp).clip(RoundedCornerShape(bottomStart=44.dp,bottomEnd=44.dp))
            .background(surface),contentAlignment=Alignment.Center) {
            Currents(Modifier.matchParentSize())
            Column(horizontalAlignment=Alignment.CenterHorizontally) {
                Image(painterResource(R.drawable.lumi_logo),null,Modifier.size(116.dp))
                Text("LumiTube",color=Color.White,fontSize=34.sp,fontWeight=FontWeight.Black,letterSpacing=(-1).sp)
                Text("Flow into your world.",color=Color.White.copy(alpha=.9f),fontSize=15.sp)
            }
        }
        Column(Modifier.widthIn(max=550.dp).fillMaxWidth().padding(24.dp)) {
            Text("Tontonanmu, di sini.",fontSize=27.sp,lineHeight=33.sp,fontWeight=FontWeight.Bold)
            Spacer(Modifier.height(10.dp))
            Text("Masuk dengan Google untuk menyalin langganan, playlist milikmu, dan video yang kamu sukai dari YouTube.",style=MaterialTheme.typography.bodyLarge)
            Spacer(Modifier.height(18.dp))
            AccountLink(true,finish)
        }
    }
}

@Composable
fun AccountLink(welcome:Boolean=false,finish:()->Unit={}) {
    val context=LocalContext.current
    val app=context.applicationContext
    val prefs=remember { accountStore(app) }
    val scope=rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(false) }
    var details by remember { mutableStateOf(welcome) }
    val error="Google belum dapat menghubungkan LumiTube. Periksa Google Play Services dan pendaftaran aplikasi di Google Cloud."
    fun fail(text:String){busy=false;message=text}
    fun sync(token:String?) {
        if(token.isNullOrBlank()){fail("Akses YouTube belum diberikan.");return}
        busy=true
        message="Memeriksa channel YouTube…"
        scope.launch {
            try {
                val summary=withContext(Dispatchers.IO) {
                    YouTubeLibrary.pull(app,token){ text -> scope.launch { message=text } }
                }
                message=summary
                done=true
            } catch(e:CancellationException){throw e}
            catch(e:LibraryError){message=e.detail}
            catch(e:Exception){message="Sinkronisasi belum selesai. Periksa koneksi, lalu ulangi."}
            finally{busy=false}
        }
    }
    val launcher=rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        if(result.resultCode!=Activity.RESULT_OK) fail("Login dibatalkan.")
        else runCatching { Identity.getAuthorizationClient(context).getAuthorizationResultFromIntent(result.data).accessToken }
            .onSuccess { sync(it) }.onFailure { fail(error) }
    }
    fun signIn(){
        if(busy) return
        busy=true;done=false;message="Membuka akun Google…"
        runCatching {
            val request=AuthorizationRequest.builder().setRequestedScopes(listOf(Scope(READ_ONLY))).build()
            Identity.getAuthorizationClient(context).authorize(request)
                .addOnSuccessListener { result ->
                    if(!scope.isActive) return@addOnSuccessListener
                    val pending=result.pendingIntent
                    if(pending!=null) runCatching { launcher.launch(IntentSenderRequest.Builder(pending).build()) }.onFailure { fail(error) }
                    else sync(result.accessToken)
                }.addOnFailureListener { if(scope.isActive) fail(error) }
        }.onFailure { fail(error) }
    }
    Column(Modifier.fillMaxWidth().padding(bottom=10.dp)) {
        if(!welcome) {
            Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(22.dp)).background(surface)
                .clickable { details=!details }.padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
                Image(painterResource(R.drawable.lumi_logo),null,Modifier.size(42.dp))
                Column(Modifier.weight(1f).padding(horizontal=10.dp)) {
                    Text(prefs.getString("title",null)?:"Akun YouTube",color=Color.White,fontWeight=FontWeight.Bold,maxLines=1,overflow=TextOverflow.Ellipsis)
                    val time=prefs.getLong("last",0L)
                    Text(if(time==0L)"Hubungkan akun" else "Sinkron • "+DateFormat.getDateTimeInstance(DateFormat.SHORT,DateFormat.SHORT).format(Date(time)),
                        color=Color.White,fontSize=12.sp)
                }
                Text(if(details)"Tutup" else "Kelola",color=Color.White,fontWeight=FontWeight.Bold)
            }
        }
        if(details) {
            Spacer(Modifier.height(8.dp))
            if(!welcome) Text(prefs.getString("summary",null)?:"Sinkronkan langganan, playlist milikmu, dan video yang disukai.",style=MaterialTheme.typography.bodyMedium)
            Text("Akses hanya baca. Salinan tersimpan di profil perangkat ini. Riwayat dan Tonton Nanti tetap lokal.",style=MaterialTheme.typography.bodySmall,color=MaterialTheme.colorScheme.onSurfaceVariant,modifier=Modifier.padding(vertical=8.dp))
            if(busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            if(message.isNotEmpty()) Text(message,modifier=Modifier.padding(vertical=8.dp),style=MaterialTheme.typography.bodyMedium)
            if(!done || !welcome) {
                Button(onClick={signIn()},enabled=!busy,shape=RoundedCornerShape(18.dp),
                    colors=ButtonDefaults.buttonColors(containerColor=ocean,contentColor=Color.White),
                    modifier=Modifier.fillMaxWidth().heightIn(min=54.dp)) {
                    Text(if(busy)"Menghubungkan…" else if(prefs.contains("owner"))"Sinkronkan lagi" else "Masuk dengan Google",fontWeight=FontWeight.Bold)
                }
            }
            if(welcome) TextButton(onClick=finish,enabled=!busy,modifier=Modifier.fillMaxWidth()) {
                Text(if(done)"Buka beranda" else "Lanjut sebagai tamu")
            }
            if(!welcome && prefs.contains("owner")) TextButton(onClick={
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://myaccount.google.com/connections"))) }
            }) { Text("Kelola izin di Google") }
        }
    }
}

@Composable
fun TideSearch(search:()->Unit, history:()->Unit, shorts:()->Unit) {
    Row(Modifier.fillMaxWidth().padding(horizontal=14.dp,vertical=5.dp).height(48.dp),
        horizontalArrangement=Arrangement.spacedBy(8.dp),verticalAlignment=Alignment.CenterVertically) {
        Row(Modifier.weight(1f).fillMaxHeight().clip(pill).background(surface).clickable(onClick=search).padding(horizontal=15.dp),
            verticalAlignment=Alignment.CenterVertically) {
            Icon(Icons.Outlined.Search,null,tint=Color.White)
            Spacer(Modifier.width(8.dp))
            Text("Cari di LumiTube",color=Color.White,maxLines=1,overflow=TextOverflow.Ellipsis,fontSize=14.sp)
        }
        TextButton(onClick=history,contentPadding=PaddingValues(horizontal=5.dp)) { Text("Riwayat",fontSize=13.sp) }
        IconButton(onClick=shorts,modifier=Modifier.size(46.dp).background(MaterialTheme.colorScheme.secondaryContainer,CircleShape)){
            Icon(Icons.Filled.PlayArrow,"Buka Shorts",tint=MaterialTheme.colorScheme.onSecondaryContainer)
        }
    }
}

@Composable
fun Spotlight(video:Video,open:()->Unit) {
    Box(Modifier.padding(horizontal=14.dp,vertical=6.dp).fillMaxWidth().aspectRatio(1.6f)
        .clip(RoundedCornerShape(25.dp)).background(surface).clickable(onClick=open)) {
        AsyncImage(model=video.thumbnailUrl,contentDescription=null,contentScale=ContentScale.Crop,modifier=Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(listOf(Color.Transparent,deep.copy(alpha=.26f),Color(0xFA041238)))))
        Text(if(video.isLive)"LIVE" else "PILIHAN HARI INI",fontSize=10.sp,letterSpacing=1.sp,
            modifier=Modifier.padding(14.dp).clip(pill).background(foam).padding(horizontal=11.dp,vertical=4.dp),
            color=deep,fontWeight=FontWeight.Black)
        Row(Modifier.align(Alignment.BottomStart).padding(16.dp),verticalAlignment=Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end=10.dp)){
                Text(video.title,maxLines=2,overflow=TextOverflow.Ellipsis,fontSize=18.sp,lineHeight=22.sp,color=Color.White,fontWeight=FontWeight.Bold)
                Text(video.channelName,maxLines=1,overflow=TextOverflow.Ellipsis,color=Color.White.copy(alpha=.86f),fontSize=13.sp)
            }
            Icon(Icons.Filled.PlayArrow,null,tint=deep,modifier=Modifier.size(46.dp).background(Color.White,CircleShape).padding(10.dp))
        }
    }
}
