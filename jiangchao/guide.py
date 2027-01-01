from pathlib import Path
import json,numpy as np,struct,zlib,base64
R=Path(__file__).parent
a=np.load(R/'site.npy',mmap_mode='r')
names=json.loads((R/'blocks.json').read_text())
hexes='000000 636870 576366 657e59 164259 475565 a2aeb5 d9dbd0 243443 2b3946 384855 889491 e6cca3 535d41 4269c6 e56051 5ec0e1 406572 388d9c 285756 efbd58 f59548 ab6445 ccd2cf d2fcf1 89b6c0 434c5b 967959 946751 778589 1c2b35 a0acaf 8f9289 e9ece2 fff3b2'.split()
palette=np.array([list(bytes.fromhex(h)) for h in hexes]+[[70,107,76]]*(len(names)-len(hexes)),np.float32)
h=115-(a[::-1]!=0).argmax(axis=0)
k=a[h,*np.indices(h.shape)]
dz,dx=np.gradient(h.astype(float)); shade=np.clip(1+.065*(dx+dz),.55,1.28)
for j in range(1,13):shade[np.roll(h,(j,j),axis=(0,1))>h+j]*=.949
shade[k==4]=1+np.sin(np.indices(h.shape)[0][k==4]*.12)*.026
rgb=np.clip(palette[k]*shade[:,:,None],0,255).astype('uint8')
def chunk(t,p):return struct.pack('>I',len(p))+t+p+struct.pack('>I',zlib.crc32(t+p))
png=b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',1024,1024,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(b''.join(b'\0'+r.tobytes() for r in rgb),9))+chunk(b'IEND',b'')
(R/'island-map.png').write_bytes(png)
html="""<!doctype html><html lang="zh-CN"><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>江潮 · 演习岛导览</title>
<style>
*{box-sizing:border-box}body{margin:0;color:#ecf6ef;background:#0e191e;font:15px/1.55 system-ui,'Microsoft YaHei',sans-serif}main{max-width:1370px;margin:auto;padding:3vw;display:grid;grid-template-columns:minmax(300px,1fr) 345px;gap:3vw}h1{font-size:34px;letter-spacing:.05em;margin:12px 0 0}p{color:#b7c9cf;margin:6px 0 19px}header{display:flex;justify-content:space-between;align-items:center;margin-bottom:12px}small{font:600 12px/1.5 Consolas,monospace;color:#8ed8c4;letter-spacing:.09em}canvas{display:block;width:100%;aspect-ratio:1;touch-action:none;cursor:grab;border:1px solid #42646a}button{background:#1a2b32;color:#e4efed;border:1px solid #38505a;padding:9px 12px;cursor:pointer;border-radius:5px;font:inherit}button:hover,button.sel{border-color:#86e4c0;background:#23473f}nav{display:grid;grid-template-columns:1fr 1fr;gap:7px}aside{padding-top:15px}h2{margin:22px 0 5px;font-size:22px}section{border-top:1px solid #395058;padding-top:15px;margin-top:19px}code{font:15px Consolas,monospace}#cmd{display:grid;gap:8px}#cmd button{display:flex;justify-content:space-between}#copy{font-size:13px;color:#85dcbe;min-height:20px;margin:5px 0}footer{display:flex;justify-content:space-between;color:#9bb4be;font-size:13px;margin-top:11px}b{color:#fdce7b}#coords{font:12px Consolas} @media(max-width:850px){main{grid-template-columns:1fr;padding:5vw}aside{padding-top:0}}
</style><main><div><header><small>SHANGHAI  /  JC — 01</small><span><button id="minus">−</button> <button id="plus">＋</button> <button id="reset">全岛</button></span></header><canvas width="1500" height="1500" id="c"></canvas><footer><span>滚轮缩放 · 拖动平移 · 上北下南</span><span id="coords">1024 × 1024</span></footer></div>
<aside><small>JAVA 1.20.1   /   双队对抗</small><h1>江潮演习岛</h1><p>从岛屿方块模型生成的俯视图</p><nav id="tabs"></nav><h2 id="ttl"></h2><p id="desc"></p><div id="cmd"></div><div id="copy">点击指令复制到游戏聊天栏</div><section><b>上岛前</b><p>下车，留出一个空快捷栏格。全岛互通，任选出生点和不同队伍。按 T 点聊天菜单中的红队或蓝队。</p><b>开火与换枪</b><p>选中演习枪。左键开火，按住右键开镜，R 换弹，潜行加左键切枪。打空自动装填。赤电 1.5 倍、蓝脉 2.5 倍、白隼 5 倍。</p><b>比赛规则</b><p>每人 100 HP，队友免伤。被标记后 2 秒返回出生点，队伍先拿 10 分获胜。参观时不能开火。</p></section></aside></main>
<script>
const $=s=>document.getElementById(s),c=$('c'),g=c.getContext('2d'),img=new Image(),data=[
['全岛总览',0,0,1,'三处出生区全岛互通，共用比分。北侧跑道，中央指挥区，西侧直升机坪和南部军港。先输入 /trigger jc 查看选队菜单。'],
['A  指挥堡',0,-57,2.98,'穿过双层指挥堡，在高架廊道、瞭望塔和两条下穿通道间移动。'],
['B  集装箱港',87,316,3.71,'推荐双人首局。场地紧凑，集装箱间有许多转角和高低差，中央是橙色吊架。'],
['C  航空机库',0,-268,2.43,'机场停机坪、两翼机库和掩体。两队可从停放的飞机之间接近。']];
let x=0,z=0,m=1,drag,idx=0; const zones=[[0,-57,142,94,-122,-57,122,-57],[87,316,112,72,-4,316,178,316],[0,-268,189,36,-171,-276,171,-276]]
function draw(){let f=m*1500/1024,X=u=>750+(u-x)*f,Z=v=>750+(v-z)*f;g.fillStyle='#122b36';g.fillRect(0,0,1500,1500);g.imageSmoothingEnabled=m<2;g.drawImage(img,X(-512),Z(-512),1024*f,1024*f);
function label(u,v,t,bg='#0b202adf'){g.font='bold 25px sans-serif';g.textAlign='center';let w=g.measureText(t).width;g.fillStyle=bg;g.fillRect(X(u)-w/2-14,Z(v)-22,w+28,43);g.fillStyle='white';g.fillText(t,X(u),Z(v)+9)}
zones.forEach(([u,v,w,h,r,s,a,b],i)=>{g.strokeStyle='#ffd78b';g.lineWidth=3;g.setLineDash([14,8]);g.strokeRect(X(u-w),Z(v-h),2*w*f,2*h*f);g.setLineDash([]);label(u,v-h-27/f,data[i+1][0]);label(r,s,'红','#bd4037');label(a,b,'蓝','#285fba')})
for(let [u,v,t] of [[0,142,'参观入口'],[-200,350,'军港'],[-355,-12,'停机坪'],[350,-112,'雷达站'],[0,-364,'09   跑道   27']])label(u,v,t);
g.fillStyle='#fff';g.fillRect(40,1440,100*f,5);g.font='22px monospace';g.textAlign='left';g.fillText('100 格',40,1426)}
async function cp(t){try{await navigator.clipboard.writeText(t);$('copy').textContent='已复制 '+t}catch{$('copy').textContent='请手动复制 '+t}}
function select(i){idx=i;let d=data[i];[,x,z,m]=d;$('ttl').textContent=d[0];$('desc').textContent=d[4];$('cmd').replaceChildren();for(let [n,k] of (i?[['红队',i*10+1],['蓝队',i*10+2],['回上海站',9]]:[['选队菜单',0],['自由参观',8],['回上海站',9]])){let b=document.createElement('button'),t='/trigger jc'+(k?' set '+k:'');b.innerHTML=n+'<code>'+t+'</code>';b.onclick=()=>cp(t);$('cmd').append(b)}Array.from($('tabs').children).forEach((b,j)=>b.classList.toggle('sel',j===i));draw()}
data.forEach((a,i)=>{let b=document.createElement('button');b.textContent=a[0];b.onclick=()=>select(i);$('tabs').append(b)})
function zoom(by){m=Math.min(9,Math.max(1,m*by));if(m===1)x=z=0;draw()}
$('reset').onclick=()=>select(0);$('plus').onclick=()=>zoom(1.3);$('minus').onclick=()=>zoom(1/1.3);c.onwheel=e=>{e.preventDefault();zoom(e.deltaY<0?1.2:1/1.2)};c.onpointerdown=e=>{c.setPointerCapture(e.pointerId);drag=[e.clientX,e.clientY,x,z]};c.onpointerup=c.onpointercancel=()=>drag=null;
c.onpointermove=e=>{let f=1024/m/c.clientWidth;if(drag){x=Math.max(-512,Math.min(512,drag[2]-(e.clientX-drag[0])*f));z=Math.max(-512,Math.min(512,drag[3]-(e.clientY-drag[1])*f));draw()}$('coords').textContent='X '+Math.round(12800+x+(e.offsetX-c.clientWidth/2)*f)+' · Z '+Math.round(-2560+z+(e.offsetY-c.clientHeight/2)*f)}
img.onload=()=>select(0);img.src='data:image/png;base64,MAP_DATA';
</script></html>"""
(R/'guide.html').write_text(html.replace('MAP_DATA',base64.b64encode(png).decode()),encoding='utf8')
