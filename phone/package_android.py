"""Minimal SDK-free packaging for the offline WebView test target (Android 8+).
No DEX inputs. The activity below only loads the bundled game. No native bridge.
"""
import io,struct,zlib,hashlib,datetime,zipfile,sys
from pathlib import Path
from cryptography import x509
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import rsa,padding

ROOT=Path(__file__).resolve().parent
PKG='za.quantumquest.fracture062'
def u(*a): return struct.pack('<'+'I'*len(a),*a)
def h(*a): return struct.pack('<'+'H'*len(a),*a)
def lp(data): return u(len(data))+data
def leb(n): return bytes([n]) if n<128 else bytes([128|(n&127)])+leb(n>>7)
def pad(data): return b'\0'*(-len(data)%4)
def chunk(kind,head,data): return h(kind,8+len(head))+u(8+len(head)+len(data))+head+data

def manifest():
    ids={'label':0x01010001,'name':0x01010003,'exported':0x01010010,
         'minSdkVersion':0x0101020c,'versionCode':0x0101021b,'versionName':0x0101021c,
         'targetSdkVersion':0x01010270,'allowBackup':0x01010280}
    strings=list(ids)
    def idx(s):
        if s not in strings: strings.append(s)
        return strings.index(s)
    null=0xffffffff
    ns=idx('http://schemas.android.com/apk/res/android')
    def node(kind,data):return chunk(kind,u(1,null),data)
    def tag(name,attrs,children=b''):
        data=b''
        for key,value in sorted(attrs.items(),key=lambda item:ids.get(item[0],0)):
            if isinstance(value,str): typ,val=3,idx(value)
            elif isinstance(value,bool):typ,val=18,null if value else 0
            else:typ,val=16,value
            data+=u(ns if key in ids else null,idx(key),val if typ==3 else null,8|(typ<<24),val)
        tagid=u(null,idx(name))
        return node(0x102,tagid+h(20,20,len(attrs),0,0,0)+data)+children+node(0x103,tagid)
    intent=tag('intent-filter',{},tag('action',{'name':'android.intent.action.MAIN'})+
               tag('category',{'name':'android.intent.category.LAUNCHER'}))
    launch=tag('activity',{'name':PKG+'.Game','exported':True},intent)
    app=tag('application',{'label':'Quest Echoes','allowBackup':False},launch)
    root=tag('manifest',{'package':PKG,'versionCode':9,'versionName':'0.6.2-test'},
             tag('uses-sdk',{'minSdkVersion':26,'targetSdkVersion':34})+app)
    namespace=u(idx('android'),ns)
    offsets=blob=b''
    for s in strings:
        offsets+=u(len(blob))
        blob+=h(len(s))+s.encode('utf-16le')+h(0)
    pool=chunk(1,u(len(strings),0,0,28+len(offsets),0),offsets+blob+pad(blob))
    return chunk(3,b'',pool+chunk(0x180,b'',u(*ids.values()))+node(0x100,namespace)+root+node(0x101,namespace))

def dex():
    act='Landroid/app/Activity;'
    own='L'+PKG.replace('.','/')+'/Game;'
    web='Landroid/webkit/WebView;'
    settings='Landroid/webkit/WebSettings;'
    bundle='Landroid/os/Bundle;'
    url='file:///android_asset/index.html'
    methods=[]
    def method(owner,name,ret='V',*params):
        m=(owner,name,(ret,params))
        methods.append(m)
        return m
    ctor=method(own,'<init>')
    parent=method(act,'<init>')
    create=method(own,'onCreate','V',bundle)
    base=method(act,'onCreate','V',bundle)
    feature=method(act,'requestWindowFeature','Z','I')
    init=method(web,'<init>','V','Landroid/content/Context;')
    get=method(web,'getSettings',settings)
    js=method(settings,'setJavaScriptEnabled','V','Z')
    storage=method(settings,'setDomStorageEnabled','V','Z')
    files=method(settings,'setAllowFileAccess','V','Z')
    content=method(settings,'setAllowContentAccess','V','Z')
    view=method(act,'setContentView','V','Landroid/view/View;')
    load=method(web,'loadUrl','V','Ljava/lang/String;')
    types=sorted({t for owner,name,(ret,args) in methods for t in (owner,ret,*args)})
    ti=types.index
    protos=sorted({m[2] for m in methods},key=lambda p:(ti(p[0]),list(map(ti,p[1]))))
    def short(p):return ''.join(x[0] for x in (p[0],*p[1]))
    strings=sorted(set(types+[url]+[m[1] for m in methods]+list(map(short,protos))))
    si=strings.index
    methods.sort(key=lambda m:(ti(m[0]),si(m[1]),protos.index(m[2])))
    mi=methods.index
    def invoke(op,m,*regs):
        return h(op|(len(regs)<<12),mi(m),sum(r<<(4*i) for i,r in enumerate(regs)))
    # onCreate: v0 WebView, v1 settings, v2 constant, v3 this, v4 saved state
    constructor=invoke(0x70,parent,0)+h(0x0e)
    body=(invoke(0x6f,base,3,4)+h(0x1212)+invoke(0x6e,feature,3,2)
          +h(0x0022,ti(web))+invoke(0x70,init,0,3)+invoke(0x6e,get,0)+h(0x010c)
          +invoke(0x6e,js,1,2)+invoke(0x6e,storage,1,2)+h(0x0212)
          +invoke(0x6e,files,1,2)+invoke(0x6e,content,1,2)+invoke(0x6e,view,3,0)
          +h(0x021a,si(url))+invoke(0x6e,load,0,2)+h(0x000e))
    buf=bytearray(112)
    sections=[(0,1,0)]
    def section(t,n,align=True):
        if align:buf.extend(pad(buf))
        sections.append((t,n,len(buf)))
        return len(buf)
    def reserve(t,n,width):
        off=section(t,n)
        buf.extend(bytes(n*width))
        return off
    so=reserve(1,len(strings),4)
    to=reserve(2,len(types),4)
    po=reserve(3,len(protos),12)
    mo=reserve(5,len(methods),8)
    co=reserve(6,1,32)
    data=section(0x2002,len(strings))
    for i,s in enumerate(strings):
        buf[so+i*4:so+i*4+4]=u(len(buf))
        buf.extend(leb(len(s))+s.encode('ascii')+b'\0')
    buf[to:po]=u(*map(si,types))
    lists={():0}
    section(0x1001,len({p[1] for p in protos if p[1]}))
    for i,p in enumerate(protos):
        args=p[1]
        if args not in lists:
            buf.extend(pad(buf))
            lists[args]=len(buf)
            buf.extend(u(len(args))+h(*map(ti,args)))
        buf[po+12*i:po+12*i+12]=u(si(short(p)),ti(p[0]),lists[args])
    for i,(owner,name,proto) in enumerate(methods):
        buf[mo+8*i:mo+8*i+8]=h(ti(owner),protos.index(proto))+u(si(name))
    ctoroff=section(0x2001,2)
    buf.extend(h(1,1,1,0)+u(0,len(constructor)//2)+constructor)
    buf.extend(pad(buf))
    createoff=len(buf)
    buf.extend(h(5,2,2,0)+u(0,len(body)//2)+body)
    classdata=section(0x2000,1,False)
    buf.extend(b''.join(map(leb,[0,0,1,1,mi(ctor),0x10001,ctoroff,mi(create),4,createoff])))
    buf[co:co+32]=u(ti(own),1,ti(act),0,0xffffffff,0,classdata,0)
    mapoff=section(0x1000,1)
    buf.extend(u(len(sections))+b''.join(h(t,0)+u(n,off) for t,n,off in sections))
    buf[:8]=b'dex\n035\0'
    buf[32:112]=u(len(buf),112,0x12345678,0,0,mapoff,len(strings),so,len(types),to,
                  len(protos),po,0,0,len(methods),mo,1,co,len(buf)-data,data)
    buf[12:32]=hashlib.sha1(buf[32:]).digest()
    buf[8:12]=u(zlib.adler32(buf[12:]))
    return bytes(buf)

def digest(*regions):
    leaves=[]
    for data in regions:
        for pos in range(0,len(data),1048576):
            leaves.append(hashlib.sha256(b'\xa5'+lp(data[pos:pos+1048576])).digest())
    return hashlib.sha256(b'\x5a'+u(len(leaves))+b''.join(leaves)).digest()

def sign(apk):
    # Fresh ephemeral test key, never written to the source tree.
    key=rsa.generate_private_key(public_exponent=65537,key_size=2048)
    name=x509.Name([x509.NameAttribute(x509.NameOID.COMMON_NAME,'Quantum Quest Local Test')])
    cert=(x509.CertificateBuilder().issuer_name(name).subject_name(name)
          .public_key(key.public_key()).serial_number(x509.random_serial_number())
          .not_valid_before(datetime.datetime(2024,1,1)).not_valid_after(datetime.datetime(2050,1,1))
          .sign(key,hashes.SHA256()))
    der=serialization.Encoding.DER
    public=key.public_key().public_bytes(der,serialization.PublicFormat.SubjectPublicKeyInfo)
    eocd=apk[-22:]
    off=struct.unpack_from('<I',eocd,16)[0]
    alg=u(0x103)
    payload=lp(lp(alg+lp(digest(apk[:off],apk[off:-22],eocd))))+lp(lp(cert.public_bytes(der)))+lp(b'')
    sig=key.sign(payload,padding.PKCS1v15(),hashes.SHA256())
    signer=lp(payload)+lp(lp(alg+lp(sig)))+lp(public)
    item=u(0x7109871a)+lp(lp(signer))
    pair=struct.pack('<Q',len(item))+item
    size=struct.pack('<Q',len(pair)+24)
    block=size+pair+size+b'APK Sig Block 42'
    return apk[:off]+block+apk[off:-22]+eocd[:16]+u(off+len(block))+eocd[20:]

if __name__=='__main__':
    import json,re
    source=ROOT.parent/'app/src/main'
    java=(source/'java/com/example/quantumquest/duel/Duel.java').read_text()
    entries=re.findall(r'\(Element\.(\w+), "([^"]+)", (\d+), (\d+), (\d+), (\d+)\)',java)
    assert len(entries)==34
    cards=[[e,n,*map(int,stats)] for e,n,*stats in entries]
    out=io.BytesIO()
    with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
        z.writestr('AndroidManifest.xml',manifest())
        z.writestr('classes.dex',dex())
        z.writestr('assets/cards.js','const cards='+json.dumps(cards)+';')
        for path in ('index.html','game.js','fracture.js','style.css'):z.write(ROOT/path,'assets/'+path)
        z.write(source/'res/drawable-nodpi/quest_atlas.webp','assets/art.webp')
    Path(sys.argv[1]).write_bytes(sign(out.getvalue()))
