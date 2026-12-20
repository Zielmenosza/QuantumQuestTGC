"""Read back the APK and validate the single RSA v2 signature, ZIP entries and launcher structures."""
import hashlib,io,struct,sys,zipfile,zlib
from cryptography import x509
from cryptography.hazmat.primitives import hashes,serialization
from cryptography.hazmat.primitives.asymmetric import padding

def num(b,i=0):return int.from_bytes(b[i:i+4],'little')
def parts(b):
    result=[]
    while b:
        n=num(b)
        assert len(b)>=4+n
        result.append(b[4:4+n])
        b=b[4+n:]
    return result

raw=open(sys.argv[1],'rb').read()
assert raw[-22:-18]==b'PK\x05\x06'
central=num(raw,len(raw)-6)
assert raw[central:central+4]==b'PK\x01\x02'
assert raw[central-16:central]==b'APK Sig Block 42'
length=int.from_bytes(raw[central-24:central-16],'little')
start=central-8-length
assert raw[start:start+8]==raw[central-24:central-16]
block=raw[start+8:central-24]
assert int.from_bytes(block[:8],'little')==len(block)-8 and num(block,8)==0x7109871a
sequence,=parts(block[12:])
signer,=parts(sequence)
payload,sigs,public=parts(signer)
signature,=parts(sigs)
ds,certs,attrs=parts(payload)
digest,=parts(ds)
assert num(digest)==num(signature)==259
cert=x509.load_der_x509_certificate(parts(certs)[0])
key=cert.public_key()
assert key.public_bytes(serialization.Encoding.DER,serialization.PublicFormat.SubjectPublicKeyInfo)==public
key.verify(parts(signature[4:])[0],payload,padding.PKCS1v15(),hashes.SHA256())
eocd=raw[-22:-6]+struct.pack('<I',start)+raw[-2:]
chunks=[]
for region in [raw[:start],raw[central:-22],eocd]:
    for pos in range(0,len(region),2**20):
        chunk=region[pos:pos+2**20]
        chunks.append(hashlib.sha256(struct.pack('<BI',165,len(chunk))+chunk).digest())
assert hashlib.sha256(struct.pack('<BI',90,len(chunks))+b''.join(chunks)).digest()==parts(digest[4:])[0]
z=zipfile.ZipFile(io.BytesIO(raw))
assert not z.testzip()
dex=z.read('classes.dex')
assert dex[:8]==b'dex\n035\0' and num(dex,32)==len(dex)
assert hashlib.sha1(dex[32:]).digest()==dex[12:32] and zlib.adler32(dex[12:])==num(dex,8)
assert b'Lza/quantumquest/fracture062/Game;' in dex and b'file:///android_asset/index.html' in dex
xml=z.read('AndroidManifest.xml')
assert num(xml,4)==len(xml)
p=8
stack=[]
while p<len(xml):
    kind,header,n=struct.unpack_from('<HHI',xml,p)
    assert 8<=header<=n and n%4==0
    if kind==1:
        def read(i):
            off=p+num(xml,p+20)+num(xml,p+header+4*i)
            return xml[off+2:off+2+2*int.from_bytes(xml[off:off+2],'little')].decode('utf-16le')
        strings=[read(i) for i in range(num(xml,p+8))]
    if kind==0x102: stack.append(strings[num(xml,p+20)])
    if kind==0x103: assert stack.pop()==strings[num(xml,p+20)]
    p+=n
assert p==len(xml) and not stack and 'za.quantumquest.fracture062.Game' in strings and 'uses-permission' not in strings
print('RSA signature, v2 content digest, ZIP, DEX checksums and XML structure passed')
print('SHA-256',hashlib.sha256(raw).hexdigest())
