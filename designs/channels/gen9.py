import json
IC=json.load(open('icons.json'))
def i(n,s=22):return f'<svg viewBox="0 0 24 24" style="width:{s}px;height:{s}px;fill:none;stroke:currentColor;stroke-width:1.8;stroke-linecap:round;stroke-linejoin:round">'+"".join(f'<path d="{p}"/>' for p in IC[n])+'</svg>'
def flip(n,s=22):return f'<span style="display:inline-flex;transform:scaleX(-1)">{i(n,s)}</span>'
def av(t,s,bg,c,sh='50%'):return f'<div style="width:{s}px;height:{s}px;border-radius:{sh};background:{bg};color:{c};display:flex;align-items:center;justify-content:center;font-weight:800;font-size:{s*.42}px;flex:none">{t}</div>'
# cfg keys: n,title,bg,pbg,fg,mut,inb,inf,outb,outf,rad,tail,hd,cp,lay,acc,bd(border),pat,fw,sh
D=[
dict(n='كلاسيكي أخضر',pbg='#E7DFD3',bg='#E7DFD3',fg='#1F2A24',mut='#7B857F',inb='#fff',inf='#1F2A24',outb='#D6F5C6',outf='#1F2A24',rad=12,hd=1,cp=1,lay='bubble',acc='#1FA855',hbg='#1F8F5A',hfg='#fff',pat=1),
dict(n='سماوي نظيف',pbg='#fff',bg='#fff',fg='#0F172A',mut='#8A94A6',inb='#F0F2F5',inf='#0F172A',outb='#2F8FE8',outf='#fff',rad=20,hd=2,cp=3,lay='bubble',acc='#2F8FE8',hbg='#fff',hfg='#0F172A'),
dict(n='دردشة سلاك',pbg='#fff',bg='#fff',fg='#1D1C1D',mut='#6B6A6B',inb='#fff',inf='#1D1C1D',outb='#fff',outf='#1D1C1D',rad=0,hd=4,cp=2,lay='flat',acc='#611F69',hbg='#4A154B',hfg='#fff'),
dict(n='داكن ليلي',pbg='#0B1220',bg='#0B1220',fg='#E6EDF7',mut='#7F8DA3',inb='#16203A',inf='#E6EDF7',outb='#3B6CF0',outf='#fff',rad=22,hd=3,cp=6,lay='bubble',acc='#5B8CFF',hbg='#0B1220',hfg='#E6EDF7'),
dict(n='ورقي أنيق',pbg='#F6F0E4',bg='#F6F0E4',fg='#2B2118',mut='#8C7B66',inb='#fff',inf='#2B2118',outb='#2B2118',outf='#F6F0E4',rad=4,hd=6,cp=4,lay='bubble',acc='#2B2118',hbg='#F6F0E4',hfg='#2B2118',bd='1px solid #D9CCB4'),
dict(n='زجاجي بنفسجي',pbg='linear-gradient(160deg,#4B2A8F,#C0489B 60%,#F08A5D)',bg='transparent',fg='#fff',mut='#ffffffaa',inb='#ffffff30',inf='#fff',outb='#ffffff',outf='#4B2A8F',rad=26,hd=5,cp=3,lay='bubble',acc='#fff',hbg='transparent',hfg='#fff',glass=1),
dict(n='أبيض وأسود',pbg='#fff',bg='#fff',fg='#000',mut='#777',inb='#fff',inf='#000',outb='#000',outf='#fff',rad=0,hd=6,cp=4,lay='bubble',acc='#000',hbg='#fff',hfg='#000',bd='2px solid #000'),
dict(n='غابة داكنة',pbg='#0E1A15',bg='#0E1A15',fg='#E3F1E8',mut='#7BA08A',inb='#18291F',inf='#E3F1E8',outb='#2FBF71',outf='#04210F',rad=16,hd=1,cp=6,lay='bubble',acc='#2FBF71',hbg='#13221A',hfg='#E3F1E8'),
dict(n='وردي ناعم',pbg='#FFF1F4',bg='#FFF1F4',fg='#4A1F2E',mut='#B4798B',inb='#fff',inf='#4A1F2E',outb='linear-gradient(135deg,#FF7AA8,#FF9E7A)',outf='#fff',rad=24,hd=2,cp=1,lay='bubble',acc='#FF6F9C',hbg='#FFF1F4',hfg='#4A1F2E'),
dict(n='بطاقات مؤسسية',pbg='#F3F5F9',bg='#F3F5F9',fg='#14213D',mut='#6B7790',inb='#fff',inf='#14213D',outb='#E8EEFF',outf='#14213D',rad=10,hd=4,cp=2,lay='card',acc='#1D4ED8',hbg='#14213D',hfg='#fff'),
dict(n='نيون سايبر',pbg='#05060A',bg='#05060A',fg='#D7F9FF',mut='#4C7A86',inb='#05060A',inf='#D7F9FF',outb='#05060A',outf='#00F0FF',rad=6,hd=6,cp=4,lay='bubble',acc='#00F0FF',hbg='#05060A',hfg='#00F0FF',bd='1px solid #00F0FF77'),
dict(n='غروب برتقالي',pbg='#FFF6EE',bg='#FFF6EE',fg='#3B1E0E',mut='#A57A5E',inb='#fff',inf='#3B1E0E',outb='linear-gradient(135deg,#FF8A3D,#F2543B)',outf='#fff',rad=18,hd=3,cp=5,lay='bubble',acc='#F2543B',hbg='linear-gradient(135deg,#FF8A3D,#F2543B)',hfg='#fff'),
dict(n='ديسكورد داكن',pbg='#313338',bg='#313338',fg='#DBDEE1',mut='#949BA4',inb='#313338',inf='#DBDEE1',outb='#313338',outf='#DBDEE1',rad=0,hd=4,cp=2,lay='flat',acc='#5865F2',hbg='#2B2D31',hfg='#fff'),
dict(n='محيط تركوازي',pbg='#E9F8F7',bg='#E9F8F7',fg='#073B3A',mut='#5E9B98',inb='#fff',inf='#073B3A',outb='#0E9F9A',outf='#fff',rad=30,hd=5,cp=1,lay='bubble',acc='#0E9F9A',hbg='#E9F8F7',hfg='#073B3A'),
dict(n='ناعم بارز',pbg='#E4E9F0',bg='#E4E9F0',fg='#3A4658',mut='#8794A8',inb='#E4E9F0',inf='#3A4658',outb='#E4E9F0',outf='#3A4658',rad=22,hd=2,cp=3,lay='bubble',acc='#5B7CFA',hbg='#E4E9F0',hfg='#3A4658',neu=1),
dict(n='بطاقة بخط جانبي',pbg='#FBF7F1',bg='#FBF7F1',fg='#2A2118',mut='#8F7F6B',inb='#fff',inf='#2A2118',outb='#fff',outf='#2A2118',rad=8,hd=3,cp=5,lay='card',acc='#C9633F',hbg='#C9633F',hfg='#fff',side=1),
dict(n='فاخر ذهبي',pbg='#121212',bg='#121212',fg='#F5ECD6',mut='#8E8165',inb='#1E1E1E',inf='#F5ECD6',outb='linear-gradient(135deg,#E8C26E,#B98B2E)',outf='#1A1405',rad=14,hd=1,cp=6,lay='bubble',acc='#E8C26E',hbg='#121212',hfg='#F5ECD6',bd='1px solid #2A2A2A'),
]
def shadow(c):return 'box-shadow:0 1px 0 rgba(0,0,0,.06)'
def msg_in(c,t,name,tm,col=None):
    return t
def render(c):
    P=lambda k,d=None:c.get(k,d)
    acc=c['acc'];fg=c['fg'];mut=c['mut']
    bd=c.get('bd','none');r=c['rad']
    def bst(mine):
        b=c['outb'] if mine else c['inb'];f=c['outf'] if mine else c['inf']
        s=f'background:{b};color:{f};border:{bd};border-radius:{r}px;'
        if r>=12 and c['lay']=='bubble':
            s+=f'border-{"bottom-left" if mine else "bottom-right"}-radius:4px;'
        if c.get('neu'):s+='box-shadow:5px 5px 10px #C8CED8,-5px -5px 10px #fff;'
        if c.get('glass'):s+='backdrop-filter:blur(14px);'
        return s
    tick=lambda:f'<span style="margin-inline-start:4px">{i("check",12)}</span>'
    def row(mine,name,body,tm,av_t=None):
        if c['lay']=='bubble':
            nm=f'<div style="font-size:12px;font-weight:800;color:{acc};margin-bottom:2px">{name}</div>' if (name and not mine) else ''
            return f'<div style="display:flex;justify-content:{"flex-end" if mine else "flex-start"};padding:3px 14px"><div style="max-width:80%;{bst(mine)}padding:9px 13px;font-size:14.5px;line-height:1.6">{nm}{body}<div style="font-size:10.5px;opacity:.65;text-align:left;margin-top:2px">{tm}{tick() if mine else ""}</div></div></div>'
        if c['lay']=='flat':
            return f'<div style="display:flex;gap:10px;padding:7px 14px;align-items:flex-start">{av(av_t,36,acc if mine else c["inb"] if c["inb"]!=c["bg"] else "#4A4D55","#fff" ,"8px")}<div style="flex:1"><div><b style="font-size:14px;color:{fg}">{name}</b> <span style="font-size:11px;color:{mut}">{tm}</span></div><div style="font-size:14.5px;line-height:1.6;color:{fg}">{body}</div></div></div>'
        # card
        sd=f'border-right:4px solid {acc};' if c.get('side') and not mine else ''
        return f'<div style="margin:5px 12px;background:{"#fff" if not mine else c["outb"]};border-radius:{r}px;padding:10px 13px;border:1px solid {mut}33;{sd}"><div class="row" style="display:flex;justify-content:space-between;font-size:12px;margin-bottom:3px"><b style="color:{acc}">{name}</b><span style="color:{mut}">{tm}</span></div><div style="font-size:14.5px;line-height:1.6;color:{c["outf"] if mine else c["inf"]}">{body}</div></div>'
    quote=f'<div style="background:#00000014;border-right:3px solid {acc};border-radius:6px;padding:3px 8px;margin-bottom:5px;font-size:12px"><b>علي صادق</b><div style="opacity:.75">شنو الواجب؟</div></div>'
    img=f'<div style="width:{"100%" if c["lay"]!="bubble" else "220px"};height:130px;border-radius:{max(r-6,4)}px;background:linear-gradient(135deg,#7a8fa3,#c9a98a);margin-bottom:5px"></div>صورة السبورة'
    voice=f'<div style="display:flex;align-items:center;gap:9px;width:200px"><div style="width:34px;height:34px;border-radius:50%;background:{acc};color:{c["bg"] if c["bg"]!="transparent" else "#4B2A8F"};display:flex;align-items:center;justify-content:center">{i("speaker",16)}</div><div style="flex:1;height:18px;background:repeating-linear-gradient(90deg,currentColor 0 2px,transparent 2px 5px);opacity:.5"></div><span style="font-size:11px">0:24</span></div>'
    file=f'<div style="display:flex;align-items:center;gap:10px"><div style="width:38px;height:38px;border-radius:10px;background:#00000018;display:flex;align-items:center;justify-content:center">{i("file",19)}</div><div><b style="font-size:13.5px">أسئلة_الامتحان.pdf</b><div style="font-size:11px;opacity:.7">2.4 م.ب</div></div></div>'
    M=[(0,'علي صادق','يا أستاذ شنو الواجب بالرياضيات؟','٩:١٠','ع'),(1,'أنا',quote+'حل أسئلة التمرين 3 صفحة 42','٩:١٢','أ'),(0,'علي صادق',img,'٩:١٤','ع'),(0,'حسن كاظم',voice,'٩:١٥','ح'),(1,'أنا',file,'٩:١٦','أ'),(1,'أنا','الامتحان يوم الأحد القادم','٩:٢٠','أ')]
    body=''.join(row(m[0],m[1],m[2],m[3],m[4]) for m in M)
    # header
    hf=c['hfg'];hb=c['hbg'];h=c['hd']
    ic=lambda n:f'<span style="opacity:.9">{i(n,21)}</span>'
    A=av('ك',40,acc if h in(1,3,4) else c['inb'],c['outf'] if h in(1,3,4) else acc)
    if h==1:H=f'<div style="background:{hb};color:{hf};padding:10px 14px;display:flex;align-items:center;gap:10px">{flip("back",22)}{A}<div style="flex:1"><b style="font-size:16px">كروب الثالث متوسط</b><div style="font-size:12px;opacity:.8">22 عضو · 5 متصل</div></div>{ic("video")}{ic("phone")}</div>'
    elif h==2:H=f'<div style="background:{hb};color:{hf};padding:8px 14px 10px;text-align:center;border-bottom:1px solid {mut}33"><div style="display:flex;justify-content:space-between">{flip("back",22)}{ic("info")}</div><div style="display:flex;justify-content:center;margin-top:-6px">{av("ك",46,acc,"#fff")}</div><b style="font-size:14.5px">كروب الثالث متوسط</b><div style="font-size:11.5px;color:{mut}">22 عضو</div></div>'
    elif h==3:H=f'<div style="background:{hb};color:{hf};padding:12px 16px 16px"><div style="display:flex;justify-content:space-between">{flip("back",22)}<span style="display:flex;gap:14px">{ic("scan")}{ic("info")}</span></div><b style="font-size:22px;display:block;margin-top:8px">كروب الثالث متوسط</b><div style="display:flex;align-items:center;gap:8px;margin-top:6px"><div style="display:flex">{"".join(f"<div style=margin-inline-end:-8px>{av(t,24,x,c[chr(111)+chr(117)+chr(116)+chr(102)] if False else chr(35)+chr(102)+chr(102)+chr(102),chr(53)+chr(48)+chr(37))}</div>" for t,x in [("ع","#7A8FF0"),("ح","#E27A7A"),("م","#5BC59B")])}</div><span style="font-size:12px;opacity:.85;margin-inline-start:10px">22 عضو · 5 متصل</span></div></div>'
    elif h==4:H=f'<div style="background:{hb};color:{hf}"><div style="padding:10px 14px;display:flex;align-items:center;gap:10px">{flip("back",20)}<b style="font-size:15.5px;flex:1"># كروب-الثالث</b>{ic("scan")}{ic("users")}</div><div style="display:flex;gap:18px;padding:0 16px 8px;font-size:12.5px;opacity:.85"><b style="border-bottom:2px solid #fff;padding-bottom:4px">الرسائل</b><span>الوسائط</span><span>الملفات</span><span>المثبّت</span></div></div>'
    elif h==5:H=f'<div style="margin:10px 14px;background:{c["inb"] if c.get("glass") else "#fff"};color:{hf if c.get("glass") else "#073B3A"};border-radius:26px;padding:8px 14px;display:flex;align-items:center;gap:10px;{"backdrop-filter:blur(14px);" if c.get("glass") else "box-shadow:0 4px 14px #0E9F9A33;"}">{flip("back",20)}<div style="flex:1"><b style="font-size:14.5px">كروب الثالث متوسط</b><div style="font-size:11px;opacity:.7">22 عضو</div></div>{A}</div>'
    else:H=f'<div style="padding:12px 16px;color:{hf};background:{hb};border-bottom:{"2px solid #000" if bd.startswith("2px") else "1px solid "+mut+"44"};display:flex;align-items:center;gap:10px"><div style="flex:1"><div style="font-size:11.5px;letter-spacing:1px;color:{mut}">مجموعة</div><b style="font-size:19px">الثالث متوسط</b></div>{ic("scan")}{ic("info")}</div>'
    # composer
    k=c['cp'];inpb=c['inb'] if c['inb']!=c['bg'] else '#00000012'
    if c.get('glass'):inpb='#ffffff30'
    ph=f'<div style="flex:1;padding:10px 15px;color:{mut};font-size:14px;background:{inpb};border-radius:{ {1:22,2:4,3:14,4:0,5:20,6:24}[k] }px;{"border-bottom:2px solid "+acc+";background:transparent;padding-inline:2px" if k==4 else ""}{ "border:"+bd+";" if bd!="none" and k!=4 else ""}">اكتب رسالة</div>'
    sendb=lambda sh,ic_:f'<div style="width:42px;height:42px;border-radius:{sh};background:{acc};color:{c["outf"] if "gradient" not in c["outb"] else "#fff"};display:flex;align-items:center;justify-content:center;flex:none">{i(ic_,20)}</div>'
    cbg=c['bg'] if c['bg']!='transparent' else '#00000022'
    if k==1:C=f'<div style="display:flex;gap:8px;padding:8px 10px 18px;align-items:center;background:{c["pbg"] if "gradient" not in c["pbg"] else "transparent"}">{ph}{sendb("50%","mic")}</div>'
    elif k==2:C=f'<div style="border-top:1px solid {mut}44;padding:8px 12px 16px;background:{cbg}"><div style="padding:10px 12px;color:{mut};font-size:14px;border:1px solid {mut}66;border-radius:8px">اكتب رسالة</div><div style="display:flex;gap:16px;margin-top:8px;color:{mut};align-items:center">{i("image",20)}{i("clip",20)}{i("mic",20)}{i("smile",20)}<span style="flex:1"></span><b style="background:{acc};color:#fff;border-radius:6px;padding:5px 14px;font-size:13px">إرسال</b></div></div>'
    elif k==3:C=f'<div style="margin:6px 12px 18px;background:{inpb if c.get("glass") else "#fff"};border-radius:18px;padding:6px 8px;display:flex;align-items:center;gap:8px;box-shadow:0 6px 20px #0002">{sendb("12px","send")}<div style="flex:1;color:{mut};font-size:14px;padding:6px">اكتب رسالة</div>{i("clip",20)}{i("image",20)}</div>'
    elif k==4:C=f'<div style="padding:10px 16px 20px;display:flex;align-items:flex-end;gap:14px;color:{acc};border-top:{bd if bd!="none" else "1px solid "+mut+"44"}">{i("plus",24)}{ph}{i("send",22)}</div>'
    elif k==5:C=f'<div style="padding:6px 12px 18px"><div style="display:flex;gap:8px;margin-bottom:8px">'+"".join(f'<span style="background:{acc}22;color:{acc};border-radius:99px;padding:4px 12px;font-size:12px;font-weight:700;display:flex;gap:5px;align-items:center">{i(n,14)}{t}</span>' for n,t in [("image","صورة"),("video","فيديو"),("file","ملف"),("poll","استفتاء")])+f'</div><div style="display:flex;gap:8px">{ph}{sendb("50%","send")}</div></div>'
    else:C=f'<div style="padding:8px 12px 18px;display:flex;gap:8px;align-items:center;background:{cbg}">{i("plus",26)}{ph}{sendb("50%","mic")}</div>'
    patt='background-image:radial-gradient(#00000010 1.2px,transparent 1.4px);background-size:16px 16px;' if c.get('pat') else ''
    return H,body,C,patt
CSS=open('fonts/fonts.css').read().replace('url(','url(fonts/')+'''
*{box-sizing:border-box;margin:0}body{background:#D9D2C7;font-family:Cairo,sans-serif;direction:rtl;padding:26px 30px;display:grid;grid-template-columns:repeat(3,380px);gap:26px 34px;justify-content:center}
.cap{text-align:center;font-weight:800;font-size:17px;margin-bottom:8px;color:#3a322a}
.ph{width:380px;height:720px;border-radius:44px;border:8px solid #1b1714;overflow:hidden;position:relative;display:flex;flex-direction:column}
.st{display:flex;justify-content:space-between;padding:10px 24px 4px;font-size:12px;font-weight:800}
'''
import glob,sys
FONTS=['Cairo', 'Tajawal', 'IBM Plex Sans Arabic', 'Almarai', 'Amiri', 'Vazirmatn', 'Reem Kufi', 'Mada', 'Changa', 'Noto Kufi Arabic', 'Tajawal', 'Almarai', 'IBM Plex Sans Arabic', 'El Messiri', 'Cairo', 'Noto Naskh Arabic', 'Changa']
def phone(k,c):
    H,B,C,patt=render(c)
    st=f'<div class="st" style="color:{c["hfg"] if c["hd"] in (1,3,4,6) and c["hbg"] not in ("#fff","#F6F0E4") else c["fg"]};background:{c["hbg"] if c["hd"] in (1,3,4) else "transparent"}"><span>٤:٤٩</span><span>٤١٪</span></div>'
    return f'<div><div class="cap">{k}. {c["n"]}</div><div class="ph" style="background:{c["pbg"]};color:{c["fg"]};font-family:{FONTS[k-1]!r},Cairo">{st}{H}<div style="flex:1;overflow:hidden;padding-top:8px;{ ""}{__import__("builtins").__dict__.get("x","")}">{B}</div>{C}</div></div>'
for a,b,name in [(0,6,'chat_pack_1'),(6,12,'chat_pack_2'),(12,17,'chat_pack_3')]:
    open(name+'.html','w').write(f'<html><head><meta charset=utf-8><style>{CSS}</style></head><body>'+''.join(phone(k+1,D[k]) for k in range(a,b))+'</body></html>')
