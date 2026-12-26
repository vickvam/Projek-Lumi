(() => {
  if (window.lumi) return;
  const active = () => [...document.querySelectorAll('video')].find(v => !v.paused)
    || [...document.querySelectorAll('video')].find(v => v.getBoundingClientRect().width > 1);
  const style = document.createElement('style');
  style.textContent = `
    ytm-pivot-bar-renderer, ytm-mobile-topbar-renderer {display:none!important}
    ytm-app {padding-top:0!important}
    ytm-rich-item-renderer img {border-radius:14px}
    body {--yt-spec-call-to-action:#0874ed}
    #lumi-tip {position:fixed;left:50%;top:18%;transform:translateX(-50%);
      z-index:2147483647;border-radius:24px;background:#002460df;color:white;
      padding:9px 18px;font:bold 15px sans-serif;pointer-events:none}
  `;
  document.head.append(style);
  let toast, timeout, last, press, point, speed, zoom, timer;
  function tip(text) {
    if (!toast) { toast = document.createElement('div'); toast.id='lumi-tip'; }
    (document.fullscreenElement || document.body).append(toast);
    toast.textContent=text;
    clearTimeout(timeout); timeout=setTimeout(()=>toast.remove(),950);
  }
  function jump(v,n) {
    if(!v || !Number.isFinite(v.duration)) return;
    v.currentTime=Math.min(v.duration,Math.max(0,v.currentTime+n));
    tip((n>0?'+':'')+n+' dtk');
  }
  function reset(){
    clearTimeout(press);
    if(speed) { speed.v.playbackRate=speed.rate; speed=null; }
    point=zoom=null;
  }
  const distance=t=>Math.hypot(t[0].clientX-t[1].clientX,t[0].clientY-t[1].clientY);
  const listen=(type,fn)=>document.addEventListener(type,fn,{capture:true,passive:false});
  listen('touchstart', e=>{
    const v=active(), t=e.touches[0];
    if(!v || e.target.closest('button,a,input,[role=button],[role=slider],textarea')) return;
    const b=v.getBoundingClientRect(), x=t.clientX, y=t.clientY;
    if(x<b.left || x>b.right || y<b.top+12 || y>b.bottom-28) return;
    reset();
    if(e.touches.length===2) {
      zoom={v,base:distance(e.touches)||1,initial:+v.dataset.lumiScale||1};
      e.preventDefault(); last=null;return;
    }
    if(e.touches.length!==1)return;
    point={v,x,y,b,time:Date.now()};
    press=setTimeout(()=>{
      speed={v,rate:v.playbackRate};v.playbackRate=2;tip('2×');last=null;
    },480);
  });
  listen('touchmove',e=>{
    if(zoom && e.touches.length===2) {
      e.preventDefault();
      const n=Math.min(3,Math.max(1,zoom.initial*distance(e.touches)/zoom.base));
      zoom.v.dataset.lumiScale=n;zoom.v.style.scale=n===1?'':String(n);tip(n.toFixed(1)+'×');return;
    }
    if(!point)return;
    const t=e.touches[0];
    if(Math.hypot(t.clientX-point.x,t.clientY-point.y)>14) {reset();last=null;}
  });
  listen('touchcancel',reset);
  listen('touchend',e=>{
    const p=point;
    if(speed || zoom)e.preventDefault();
    reset();
    if(!p || Date.now()-p.time>300)return;
    const pos=(p.x-p.b.left)/p.b.width;
    if(pos>0.36 && pos<0.64)return;
    if(last && p.v===last.v && p.time-last.time<330 && Math.hypot(p.x-last.x,p.y-last.y)<64) {
      e.preventDefault();e.stopImmediatePropagation();
      jump(p.v,(pos<0.5?-1:1)*window.lumi.step);last=null;
    } else last=p;
  });
  window.lumi={
    step:10,
    run(action,value){
      const v=active();
      if(action==='timer'){
        clearTimeout(timer);
        if(value)timer=setTimeout(()=>{const a=active();if(a)a.pause();},value*60000);
        tip(value?value+' menit':'Timer mati');return;
      }
      if(!v){tip('Putar video dulu');return;}
      if(action==='jump')jump(v,value);
      if(action==='speed'){v.playbackRate=value;tip(value+'×');}
      if(action==='loop'){v.loop=!v.loop;tip(v.loop?'Ulang aktif':'Ulang mati');}
      if(action==='zoom'){v.style.scale='';v.dataset.lumiScale=1;tip('Ukuran asli');}
      if(action==='pause')v.pause();
    }
  };
})();
